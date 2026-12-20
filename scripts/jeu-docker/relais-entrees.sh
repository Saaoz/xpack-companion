#!/usr/bin/env bash
# Vraies entrées clavier et souris des tests en jeu (#54). Le mod ne lance aucun programme : il dépose un ordre dans
# un dossier, ce relais le joue avec xdotool et rend le code de sortie. Lancé par entree.sh dans l'affichage de xvfb-run.
#   relais-entrees.sh <dossier> <commande du jeu...>
#   <dossier>/pret       le relais écoute
#   <dossier>/<n>.ordre  un argument de xdotool par ligne (déposé par le mod, renommé une fois complet)
#   <dossier>/<n>.fait   code de sortie de xdotool
set -u
DOSSIER="${1:?dossier}"; shift
rm -rf "$DOSSIER"; mkdir -p "$DOSSIER"
(
    n=1
    touch "$DOSSIER/pret"
    while sleep 0.02; do
        [ -f "$DOSSIER/$n.ordre" ] || continue
        mapfile -t ARGS < "$DOSSIER/$n.ordre"
        timeout 5 xdotool "${ARGS[@]}"
        echo "$?" > "$DOSSIER/$n.part" && mv "$DOSSIER/$n.part" "$DOSSIER/$n.fait"
        n=$((n + 1))
    done
) &
exec "$@"
