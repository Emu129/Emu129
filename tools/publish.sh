#!/usr/bin/env bash
# Publie une version d'Alaxar : le client (Emu129-client-ruffle), puis le serveur, sous le même numéro.
# Voir « Publier une version » dans le README. Demande gh, avec le droit de lancer les Actions des deux dépôts.
#
#   tools/publish.sh <version> <fichier des nouveautés> [commit du serveur] [commit d'Emu129-client]
#
# Sans commit, la tête de main de chaque dépôt.
set -euo pipefail
[ $# -ge 2 ] || { echo "usage: $0 <version> <notes file> [server commit] [Emu129-client commit]" >&2; exit 1; }
version=$1 notes=$(cat "$2") client_ref=${4:-main}
server=Emu129/Emu129 game=Emu129/Emu129-client-ruffle client=Emu129/Emu129-client
[[ $version =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || { echo "Invalid version: $version" >&2; exit 1; }
commit=$(gh api "repos/$server/commits/${3:-main}" --jq .sha)
client_commit=$(gh api "repos/$client/commits/$client_ref" --jq .sha)

# Lance un workflow sur main et attend sa fin ; affiche le numéro de l'exécution.
run_workflow() {
  local repository=$1 workflow=$2 input=$3 before id="" run
  before=$(latest_run "$repository" "$workflow")
  gh api -X POST "repos/$repository/actions/workflows/$workflow/dispatches" --input - <<<"$input" >/dev/null
  for _ in $(seq 30); do
    sleep 4
    id=$(latest_run "$repository" "$workflow")
    [ "$id" = "$before" ] || break
  done
  [ "$id" != "$before" ] || { echo "$repository: $workflow did not start" >&2; return 1; }
  echo "https://github.com/$repository/actions/runs/$id" >&2
  while true; do
    run=$(gh api "repos/$repository/actions/runs/$id" --jq '"\(.status) \(.conclusion) \(.run_number)"')
    case $run in
      "completed success "*) echo "${run##* }"; return ;;
      completed*) echo "$repository: $workflow failed ($run)" >&2; return 1 ;;
    esac
    sleep 20
  done
}

latest_run() {
  gh api "repos/$1/actions/workflows/$2/runs?event=workflow_dispatch&per_page=1" --jq '.workflow_runs[0].id // "none"'
}

# Le serveur d'abord vérifié : inutile de mettre le client en ligne s'il ne peut pas suivre.
state=$(gh api "repos/$server/actions/workflows/docker.yml/runs?head_sha=$commit&status=success&per_page=1" --jq .total_count)
[ "$state" -gt 0 ] || { echo "The server image of ${commit::7} is not built yet" >&2; exit 1; }

build=$(run_workflow "$game" build.yml "$(jq -n --arg version "$version" --arg client "$client_commit" \
  '{ref: "main", inputs: {version: $version, client_ref: $client}}')")
notes+=$'\n\n'"Client build $build (${client_commit::7})"
run_workflow "$server" publish.yml "$(jq -n --arg version "$version" --arg commit "$commit" --arg notes "$notes" \
  '{ref: "main", inputs: {version: $version, commit: $commit, notes: $notes}}')" >/dev/null
echo "Alaxar $version is published: https://github.com/$server/releases/tag/v$version"
