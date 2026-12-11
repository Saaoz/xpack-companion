#!/usr/bin/env bash
# Lance les jars de test du mod dans un vrai client Minecraft sans écran, dans Docker (#49).
#
#   scripts/jeu-docker/lancer.sh [dossier-de-jars] [--parallele N] [--seulement motif]
#
#   dossier-de-jars   dossier produit par scripts/jars-de-test.sh (défaut : le plus récent build/test-jars/*/)
#   --parallele N     nombre de clients en même temps (défaut 2)
#   --seulement motif ne lance que les jars dont le nom contient motif (ex. forge-1.20 ou 26.2)
#
# Variables : XPACK_DELAI_S (délai maximal par version, défaut 600), XPACK_MEMOIRE (mémoire par client, défaut 6g).
# Sortie : scripts/.sortie/jeu-docker/<sha>/<version>/ (journaux, rapports de plantage) et resume.txt (tableau).
# Premier lancement : télécharge Minecraft, les loaders et MC-Runtime-Test dans le volume Docker « xpack-jeu-cache ».
# Code de sortie : 0 si aucune version n'est en ÉCHEC ou ERREUR OUTIL, 1 sinon.
set -u
export MSYS_NO_PATHCONV=1   # Git Bash ne doit pas réécrire les chemins « /cache », « /out »… passés à docker

RACINE="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
ICI="$RACINE/scripts/jeu-docker"
IMAGE="xpack-jeu-docker:5"       # à incrémenter quand le Dockerfile ou entree.sh change
VOLUME="xpack-jeu-cache"
DELAI="${XPACK_DELAI_S:-600}"
MEMOIRE="${XPACK_MEMOIRE:-6g}"
PARALLELE=2
MOTIF=""
DOSSIER=""

while [ $# -gt 0 ]; do
    case "$1" in
        --parallele) PARALLELE="${2:?nombre attendu}"; shift 2 ;;
        --seulement) MOTIF="${2:?motif attendu}"; shift 2 ;;
        --aide|-h|--help) sed -n '2,12p' "${BASH_SOURCE[0]}" | cut -c3-; exit 0 ;;
        -*) echo "Option inconnue : $1 (voir --aide)"; exit 2 ;;
        *) DOSSIER="$1"; shift ;;
    esac
done

# Chemin lisible par Docker Desktop (C:/...) sous Git Bash ; tel quel ailleurs.
chemin_docker() { if command -v cygpath >/dev/null 2>&1; then cygpath -m "$1"; else echo "$1"; fi; }

if [ -z "$DOSSIER" ]; then
    DOSSIER="$(ls -1dt "$RACINE"/build/test-jars/*/ 2>/dev/null | head -1)"
    DOSSIER="${DOSSIER%/}"
    [ -n "$DOSSIER" ] || { echo "Aucun dossier build/test-jars/*/ : lancer d'abord scripts/jars-de-test.sh"; exit 2; }
fi
[ -d "$DOSSIER" ] || { echo "Dossier introuvable : $DOSSIER"; exit 2; }
DOSSIER="$(cd "$DOSSIER" && pwd)"
SHA="$(basename "$DOSSIER")"
SORTIE="$RACINE/scripts/.sortie/jeu-docker/$SHA"
command -v docker >/dev/null 2>&1 || { echo "docker introuvable : démarrer Docker Desktop"; exit 2; }
docker info >/dev/null 2>&1 || { echo "Docker ne répond pas : démarrer Docker Desktop"; exit 2; }

# Jars retenus : xpack-companion-<loader>-<mc>-<version>.jar
JARS=()
for j in "$DOSSIER"/xpack-companion-*.jar; do
    [ -e "$j" ] || continue
    case "$j" in *-sources.jar|*-dev.jar|*-javadoc.jar) continue ;; esac
    if [ -n "$MOTIF" ] && [[ "$(basename "$j")" != *"$MOTIF"* ]]; then continue; fi
    JARS+=("$j")
done
[ "${#JARS[@]}" -gt 0 ] || { echo "Aucun jar xpack-companion-*.jar dans $DOSSIER (motif : ${MOTIF:-aucun})"; exit 2; }

# JDK du jeu pour une version de Minecraft (ce que l'action choisit via son entrée « java »).
jdk_pour() {
    case "$1" in
        1.7.10|1.12.2|1.16.5) echo 8 ;;
        1.17*|1.18*|1.19*|1.20*) echo 17 ;;
        1.21*) echo 21 ;;
        26.*) echo 25 ;;
        *) echo 21 ;;
    esac
}

# Image (reconstruite seulement si elle manque ; changer IMAGE ci-dessus pour forcer).
debut_total=$(date +%s)
if ! docker image inspect "$IMAGE" >/dev/null 2>&1; then
    echo "== Construction de l'image $IMAGE (une seule fois, quelques minutes)"
    docker build -t "$IMAGE" "$(chemin_docker "$ICI")" || { echo "Construction de l'image impossible"; exit 2; }
fi
docker volume create "$VOLUME" >/dev/null

mkdir -p "$SORTIE"
echo "Jars : $DOSSIER"
echo "Sortie : $SORTIE"
echo "${#JARS[@]} version(s), $PARALLELE en parallèle, délai $DELAI s chacune"

# Découpe « xpack-companion-fabric-1.21.1-0.6.1.jar » -> loader, mc.
nom_version() {
    local b; b="$(basename "$1" .jar)"; b="${b#xpack-companion-}"
    LOADER="${b%%-*}"; local reste="${b#*-}"; MC="${reste%%-*}"
}

# ---------------------------------------------------------------- phase 1 : préparation (séquentielle)
# Installation de Minecraft + loader + MC-Runtime-Test dans le volume. Séquentielle : deux conteneurs qui
# téléchargent en même temps les mêmes bibliothèques pourraient s'abîmer mutuellement.
echo
echo "== Préparation du cache (Minecraft, loaders, MC-Runtime-Test)"
for jar in "${JARS[@]}"; do
    nom_version "$jar"
    id="$LOADER-$MC"
    dest="$SORTIE/$id"
    rm -rf "$dest"; mkdir -p "$dest"
    t0=$(date +%s)
    docker run --rm -v "$VOLUME:/cache" "$IMAGE" preparer "$LOADER" "$MC" "$(jdk_pour "$MC")" >"$dest/preparation.log" 2>&1
    code=$?
    echo "$code" > "$dest/preparation.code"
    printf '  %-18s ' "$id"
    case "$code" in
        0) echo "prêt ($(( $(date +%s) - t0 )) s)" ;;
        3) echo "pas de MC-Runtime-Test pour cette version" ;;
        *) echo "ÉCHEC de l'installation (voir $dest/preparation.log)" ;;
    esac
done

# ---------------------------------------------------------------- phase 2 : lancement (en parallèle)
lance_une() {
    local jar="$1" LOADER MC
    nom_version "$jar"
    local id="$LOADER-$MC" jdk
    local dest="$SORTIE/$id"
    jdk="$(jdk_pour "$MC")"
    local prep; prep="$(cat "$dest/preparation.code" 2>/dev/null || echo 1)"
    [ "$prep" = 0 ] || return 0
    mkdir -p "$dest/sortie-conteneur"
    local t0; t0=$(date +%s)
    local nom="xpack-jeu-$SHA-$id-$$"
    timeout $((DELAI + 180)) docker run --rm --name "$nom" --memory "$MEMOIRE" \
        -v "$VOLUME:/cache" -v "$(chemin_docker "$jar"):/jar/mod.jar:ro" -v "$(chemin_docker "$dest/sortie-conteneur"):/out" \
        "$IMAGE" lancer "$LOADER" "$MC" "$jdk" "$DELAI" /jar/mod.jar >"$dest/console.txt" 2>&1
    local code=$?
    [ "$code" = 124 ] && docker rm -f "$nom" >/dev/null 2>&1
    echo "$code" > "$dest/lancement.code"
    echo $(( $(date +%s) - t0 )) > "$dest/duree.txt"
    # Remonte les journaux au premier niveau du dossier de la version.
    [ -d "$dest/sortie-conteneur/logs" ] && cp -r "$dest/sortie-conteneur/logs" "$dest/" 2>/dev/null
    [ -d "$dest/sortie-conteneur/crash-reports" ] && cp -r "$dest/sortie-conteneur/crash-reports" "$dest/" 2>/dev/null
    ls "$dest"/sortie-conteneur/hs_err_pid*.log >/dev/null 2>&1 && cp "$dest"/sortie-conteneur/hs_err_pid*.log "$dest/" 2>/dev/null
    [ -d "$dest/sortie-conteneur/captures" ] && cp -r "$dest/sortie-conteneur/captures" "$dest/" 2>/dev/null
    printf '  %-18s fini en %s s (code %s)\n' "$id" "$(cat "$dest/duree.txt")" "$code"
}

echo
echo "== Lancement des clients"
en_cours=0
for jar in "${JARS[@]}"; do
    lance_une "$jar" &
    en_cours=$((en_cours + 1))
    if [ "$en_cours" -ge "$PARALLELE" ]; then wait -n; en_cours=$((en_cours - 1)); fi
done
wait

# ---------------------------------------------------------------- phase 3 : verdicts
# Verdict honnête par version. Jamais « réussi » sans preuve dans le journal.
RESUME="$SORTIE/resume.txt"
ECHECS=0
{
    printf 'Jars de test : %s\n' "$SHA"
    printf 'Lancé le %s\n\n' "$(date '+%d/%m/%Y %H:%M')"
    printf '%-20s %-4s %-18s %-7s %s\n' "Version" "JDK" "Verdict" "Durée" "Détail"
    printf '%-20s %-4s %-18s %-7s %s\n' "-------" "---" "-------" "-----" "------"
} > "$RESUME"

for jar in "${JARS[@]}"; do
    nom_version "$jar"
    id="$LOADER-$MC"; dest="$SORTIE/$id"; jdk="$(jdk_pour "$MC")"
    prep="$(cat "$dest/preparation.code" 2>/dev/null || echo 1)"
    code="$(cat "$dest/lancement.code" 2>/dev/null || echo "")"
    duree="$(cat "$dest/duree.txt" 2>/dev/null || echo -)"
    log="$dest/logs/latest.log"
    arret=""; [ -f "$dest/sortie-conteneur/arret-ecran-mod.txt" ] && arret=1
    verdict=""; detail=""
    crashs=""
    [ -d "$dest/crash-reports" ] && crashs="$(ls -A "$dest/crash-reports" 2>/dev/null)"
    ls "$dest"/hs_err_pid*.log >/dev/null 2>&1 && crashs="$crashs hs_err"

    if [ "$prep" = 3 ]; then
        verdict="NON GÉRÉ"; detail="MC-Runtime-Test 5.0.0 n'a pas de version pour $LOADER $MC : le client ne peut pas rejoindre un monde tout seul, rien n'a été lancé"
    elif [ "$prep" != 0 ]; then
        verdict="ERREUR OUTIL"; detail="installation de Minecraft/$LOADER impossible (preparation.log), le mod n'est pas en cause"; ECHECS=$((ECHECS + 1))
    elif [ -n "$crashs" ]; then
        verdict="ÉCHEC"; detail="plantage : $(echo $crashs | cut -c1-80) (crash-reports/ ou hs_err)"; ECHECS=$((ECHECS + 1))
    elif { [ "$code" = 124 ] || [ "$code" = 137 ]; } && [ ! -f "$dest/sortie-conteneur/arret-ecran-mod.txt" ]; then
        verdict="ÉCHEC"; detail="délai de ${DELAI}s dépassé (code $code), le client ne s'est pas arrêté"; ECHECS=$((ECHECS + 1))
    elif [ ! -f "$log" ]; then
        verdict="ÉCHEC"; detail="pas de logs/latest.log (code $code), voir console.txt"; ECHECS=$((ECHECS + 1))
    else
        scenario="$(cat "$dest/sortie-conteneur/scenario-ci.txt" 2>/dev/null || echo non)"
        # Exception citant le mod : trace de pile par net.xpack, ou ligne ERROR/Exception qui cite xpack
        # (hors lignes du scénario lui-même).
        exc="$(grep -nE '^[[:space:]]*at net\.xpack\.|(ERROR|FATAL|Exception).*[Xx][Pp]ack|[Xx][Pp]ack.*(ERROR|Exception)' "$log" | grep -v 'XPACK SMOKE' | head -3)"
        joint="$(grep -cE 'joined the game|logged in with entity id' "$log")"
        complet="$(cat "$dest/sortie-conteneur/scenario-complet.txt" 2>/dev/null || echo non)"
        echecs_scenario="$(grep -F '[SMOKE] FAIL' "$log" | sed 's/.*\[SMOKE\] FAIL //' | head -3 | tr '\n' ';')"
        if [ "$complet" = oui ]; then
            # Scénario complet (#51) : triche + alerte, progrès, écran pause, audit des écrans du mod.
            if [ -n "$echecs_scenario" ]; then
                verdict="ÉCHEC"; detail="scénario complet : $(echo "$echecs_scenario" | cut -c1-200)"; ECHECS=$((ECHECS + 1))
            elif ! grep -qF '[SMOKE] quitting' "$log"; then
                verdict="ÉCHEC"; detail="scénario complet pas allé au bout (pas de « [SMOKE] quitting »), code $code"; ECHECS=$((ECHECS + 1))
            elif ! grep -q 'XPACK SMOKE OK' "$log"; then
                verdict="ÉCHEC"; detail="scénario complet fini mais progrès non détecté (« XPACK SMOKE OK » absent)"; ECHECS=$((ECHECS + 1))
            else
                n="$(grep -cF '[SMOKE]' "$log")"
                verdict="RÉUSSI"; detail="scénario complet ($n étapes [SMOKE], aucun FAIL) + XPACK SMOKE OK"
                grep -qF 'hors ligne : API XPack absente' "$log" && detail="$detail ; hors ligne (envoi non vérifié, #52)"
                grep -qF 'alerte de triche non vérifiée' "$log" && detail="$detail ; alerte de triche non vérifiée (monde non suivi, #52)"
            fi
            [ -n "$exc" ] && detail="$detail ; ATTN exception citant xpack : $(echo "$exc" | head -1 | cut -c1-120)"
        elif [ "$scenario" = oui ]; then
            if grep -q 'XPACK SMOKE OK' "$log" && [ "$code" = 0 ]; then
                verdict="RÉUSSI"; detail="XPACK SMOKE OK (scénario -Dxpack.smoke.ci)"
            elif grep -q 'XPACK SMOKE OK' "$log"; then
                verdict="ÉCHEC"; detail="XPACK SMOKE OK vu mais le client s'est arrêté en erreur (code $code)"; ECHECS=$((ECHECS + 1))
            else
                verdict="ÉCHEC"; detail="ligne « XPACK SMOKE OK » absente (code $code)"; ECHECS=$((ECHECS + 1))
            fi
            [ -n "$exc" ] && detail="$detail ; ATTN exception citant xpack : $(echo "$exc" | head -1 | cut -c1-120)"
        else
            # Pas de scénario dans ce jar : on ne prouve que le démarrage, et on le dit.
            if [ "$joint" -gt 0 ] && { [ "$code" = 0 ] || [ -n "$arret" ]; } && [ -z "$exc" ]; then
                verdict="DÉMARRAGE SEUL"; detail="monde rejoint, pas de plantage, aucune exception citant xpack ; ce jar n'a pas de scénario smoke.ci (rien de plus n'est vérifié)"
                [ -n "$arret" ] && detail="$detail ; client arrêté par le script : MC-Runtime-Test attendait la fermeture de l'écran de consentement du mod"
            else
                verdict="ÉCHEC"; ECHECS=$((ECHECS + 1))
                if [ -n "$exc" ]; then detail="exception citant xpack : $(echo "$exc" | head -1 | cut -c1-120)"
                elif [ "$joint" -eq 0 ]; then detail="le monde n'a pas été rejoint (aucune ligne « joined the game »), code $code"
                else detail="le client s'est arrêté en erreur (code $code)"; fi
            fi
        fi
    fi
    printf '%-20s %-4s %-18s %-7s %s\n' "$id" "$jdk" "$verdict" "${duree}s" "$detail" >> "$RESUME"
done

fin_total=$(date +%s)
{
    echo
    printf 'Durée totale : %s s\n' $((fin_total - debut_total))
    echo "Journaux et rapports de plantage : $SORTIE/<version>/"
    echo "RÉUSSI = scénario du mod vu dans le journal. DÉMARRAGE SEUL = le jeu démarre avec le mod, rien de plus."
    echo "NON GÉRÉ = pas testé. ERREUR OUTIL = l'outillage a échoué avant le mod."
} >> "$RESUME"

echo
cat "$RESUME"
[ "$ECHECS" = 0 ]
