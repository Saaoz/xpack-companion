#!/usr/bin/env bash
# Refuse un jar du mod qui sait lancer un programme (ProcessBuilder ou Runtime.exec : tous deux rendent un Process).
# Ce code n'a rien à faire chez les joueurs et ressemble à un logiciel malveillant pour l'analyse des plateformes.
#   scripts/ci/jars-propres.sh <jar>...
set -u
[ $# -gt 0 ] || { echo "Aucun jar à contrôler"; exit 2; }
mauvais=0
for jar in "$@"; do
    noms="$(unzip -p "$jar" | tr -c '[:alnum:]/_$' '\n')" || { echo "  ECHEC  jar illisible : $jar"; mauvais=1; continue; }
    if ! grep -q 'net/xpack/companion' <<<"$noms"; then echo "  ECHEC  aucune classe du mod dans $jar"; mauvais=1; continue; fi
    trouve="$(grep -oE 'java/lang/Process(Builder)?$' <<<"$noms" | sort -u | tr '\n' ' ')"
    if [ -n "$trouve" ]; then echo "  ECHEC  $(basename "$jar") peut lancer un programme : $trouve"; mauvais=1; fi
done
[ "$mauvais" = 0 ] && echo "  OK     $# jar(s) : aucun lancement de programme"
exit "$mauvais"
