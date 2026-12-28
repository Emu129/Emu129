#!/usr/bin/env bash
# Demande à Dokploy de redéployer des applications par leur webhook.
# Usage : docker/request-deployment.sh [--may-be-closed] <url>...
#   --may-be-closed : une application dont l'interrupteur Autodeploy est coupé est laissée comme elle est.
set -euo pipefail

may_be_closed=false
if [ "${1:-}" = --may-be-closed ]; then
    may_be_closed=true
    shift
fi

attempts=4
answer=$(mktemp)
trap 'rm -f "$answer"' EXIT

# Les adresses sont secrètes : ne jamais les afficher.
request() {
    local status
    for attempt in $(seq "$attempts"); do
        : >"$answer"
        status=$(curl -sS -m 30 -o "$answer" -w '%{http_code}' "$1") || true
        case $status in
            2??) return ;;
        esac
        if $may_be_closed && grep -qi "automatic deployments are disabled" "$answer"; then
            echo "::notice::A game server is closed in Dokploy (Autodeploy off): left as it is."
            return
        fi
        [ "$attempt" -eq "$attempts" ] || sleep "${RETRY_DELAY:-5}"
    done
    echo "::error::Dokploy refused a deployment (HTTP $status)."
    return 1
}

for url in "$@"; do
    request "$url"
done
