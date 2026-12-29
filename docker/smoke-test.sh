#!/usr/bin/env bash
# Vérifie une image avant sa publication, tout dans un conteneur puis un conteneur par serveur : les deux serveurs
# répondent, la connexion survit au jeu, l'arrêt est propre, un second serveur de jeu ouvre sans arrêter le premier.
# Usage : docker/smoke-test.sh <image>
set -euo pipefail

image=$1
run="emu129-smoke-$$"
containers=()
cleanup() {
    [ ${#containers[@]} -eq 0 ] || docker rm -f "${containers[@]}" >/dev/null
    docker network rm "$run" >/dev/null 2>&1 || true
    docker volume rm "$run" >/dev/null 2>&1 || true
}
trap cleanup EXIT

port() { docker port "$1" "$2" | head -1 | cut -d: -f2; }

fail() {
    echo "FAILED: $1"
    for container in "${containers[@]}"; do
        echo "--- $container"
        docker logs "$container" 2>&1 | tail -80
    done
    exit 1
}

# Premiers caractères que le serveur envoie à une nouvelle connexion ; rien s'il est éteint.
greeting() { timeout 3 bash -c "exec 3<>/dev/tcp/127.0.0.1/$1 && head -c 2 <&3" 2>/dev/null || true; }
status() { curl -s -m 5 -o /dev/null -w '%{http_code}' "http://127.0.0.1:$web$1" || true; }

wait_for_game() {
    for _ in $(seq 90); do
        [ "$(greeting "$game")" = HG ] && [ "$(status /api/encyclopedia/filters)" = 200 ] && return
        sleep 1
    done
    fail "the game server did not start"
}

# Le site répond un peu avant que le port de connexion soit ouvert.
wait_for_login() {
    for _ in $(seq 30); do
        [ "$(greeting "$login")" = HC ] && return
        sleep 1
    done
    fail "$1"
}

stop_cleanly() {
    docker stop -t 30 "$1" >/dev/null
    if docker logs "$1" 2>&1 | grep -q "did not stop in time"; then fail "a server had to be killed"; fi
}

all_in_one() {
    local container game_process
    container=$(docker run -d -p 127.0.0.1::450 -p 127.0.0.1::5555 -p 127.0.0.1::8080 "$image")
    containers+=("$container")
    login=$(port "$container" 450)
    game=$(port "$container" 5555)
    web=$(port "$container" 8080)

    wait_for_game
    wait_for_login "the login server does not answer"

    game_process=$(docker top "$container" -eo pid,args | awk '/--emu.role=game/ {print $1}')
    sudo -n kill -9 "$game_process" 2>/dev/null || kill -9 "$game_process"
    [ "$(greeting "$login")" = HC ] || fail "the login server fell with the game server"
    wait_for_game
    stop_cleanly "$container"
}

split() {
    local shared=(--network "$run" -v "$run:/emu129" -e "EMU_NETWORK_LINKSECRET=$run")
    docker network create "$run" >/dev/null
    # Le jeu part le premier : il doit attendre que la connexion ait créé les bases.
    containers+=("$run-game" "$run-login")
    docker run -d --name "$run-game" "${shared[@]}" -e EMU_ROLE=game -p 127.0.0.1::5555 "$image" >/dev/null
    docker run -d --name "$run-login" "${shared[@]}" -e EMU_ROLE=login -e "EMU_LOGIN_GAMEADDRESSES=$run-game" \
        -p 127.0.0.1::450 -p 127.0.0.1::8080 "$image" >/dev/null
    login=$(port "$run-login" 450)
    game=$(port "$run-game" 5555)
    web=$(port "$run-login" 8080)

    wait_for_game
    wait_for_login "the login server does not answer"

    stop_cleanly "$run-game"
    [ "$(greeting "$login")" = HC ] || fail "the login server fell with the game server"
    [ "$(status /api/encyclopedia/filters)" = 503 ] || fail "the site does not see that the game server is stopped"
    docker start "$run-game" >/dev/null
    game=$(port "$run-game" 5555)
    wait_for_game
    stop_cleanly "$run-login"
    docker rm "$run-login" >/dev/null
    open_second_game
    stop_cleanly "$run-game"
}

# Le conteneur du premier serveur de jeu n'est ni arrêté ni modifié.
open_second_game() {
    local first=$game
    local servers=(-e EMU_SERVERS_0_ID=4007 -e EMU_SERVERS_0_PORT=5555
        -e EMU_SERVERS_1_ID=1 -e EMU_SERVERS_1_NAME=Second -e EMU_SERVERS_1_PORT=5556
        -e EMU_SERVERS_1_SAVE_URL=jdbc:sqlite:./data/second.db)
    containers+=("$run-second")
    docker run -d --name "$run-second" "${shared[@]}" "${servers[@]}" -e EMU_ROLE=game -e EMU_SERVERID=1 \
        -p 127.0.0.1::5556 "$image" >/dev/null
    docker run -d --name "$run-login" "${shared[@]}" "${servers[@]}" -e EMU_ROLE=login \
        -e "EMU_LOGIN_GAMEADDRESSES=$run-game,$run-second" \
        -p 127.0.0.1::450 -p 127.0.0.1::8080 "$image" >/dev/null
    login=$(port "$run-login" 450)
    web=$(port "$run-login" 8080)

    game=$(port "$run-second" 5556)
    wait_for_game
    [ "$(greeting "$first")" = HG ] || fail "the first game server fell when the second one opened"

    # Second serveur fermé : la connexion redémarre sans lui.
    stop_cleanly "$run-second"
    docker restart -t 30 "$run-login" >/dev/null
    login=$(port "$run-login" 450)
    web=$(port "$run-login" 8080)
    game=$first
    wait_for_game
    wait_for_login "the login server needs the closed game server"
    stop_cleanly "$run-login"
}

all_in_one
echo "OK: $image, all in one container"
split
echo "OK: $image, one container per server"
