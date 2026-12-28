#!/usr/bin/env bash
# Vérifie une image avant sa publication : les deux serveurs répondent, la connexion survit au jeu, l'arrêt est propre.
# Usage : docker/smoke-test.sh <image>
set -euo pipefail

image=$1
container=$(docker run -d -p 127.0.0.1::450 -p 127.0.0.1::5555 -p 127.0.0.1::8080 "$image")
trap 'docker rm -f "$container" >/dev/null' EXIT

port() { docker port "$container" "$1" | head -1 | cut -d: -f2; }
login=$(port 450)
game=$(port 5555)
web=$(port 8080)

fail() {
    echo "FAILED: $1"
    docker logs "$container" 2>&1 | tail -80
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

wait_for_game
[ "$(greeting "$login")" = HC ] || fail "the login server does not answer"

game_process=$(docker top "$container" -eo pid,args | awk '/--emu.role=game/ {print $1}')
sudo -n kill -9 "$game_process" 2>/dev/null || kill -9 "$game_process"
[ "$(greeting "$login")" = HC ] || fail "the login server fell with the game server"
wait_for_game

docker stop -t 30 "$container" >/dev/null
docker logs "$container" 2>&1 | grep -q "did not stop in time" && fail "a server had to be killed"
echo "OK: $image"
