#!/usr/bin/env bash
# Lance les jars de test du mod dans un vrai client Minecraft sans écran, dans Docker (#49).
#
#   scripts/jeu-docker/lancer.sh [dossier-de-jars] [--parallele N] [--seulement motif] [--cas nom] [--mc version]
#
#   dossier-de-jars   dossier produit par scripts/jars-de-test.sh (défaut : le plus récent build/test-jars/*/)
#   --parallele N     nombre de clients en même temps (défaut 2)
#   --seulement motif ne lance que les jars dont le nom contient motif (ex. forge-1.20 ou 26.2)
#   --cas nom         variante du scénario (#54) : pause (coupure de l'envoi), alerte (détection automatique + lien du chat),
#                     config-url, config-consent (config forgée) ;
#                     sortie dans <sha>-cas-<nom>/ ; 1.12.2 et 1.7.10 ne les jouent pas (NON GÉRÉ)
#   --mc version      lance les jars retenus sur cette version de Minecraft au lieu de celle de leur nom (ex. le jar 1.21.1 en 1.21,
#                     versions.json « jeuAussi ») ; sortie dans <sha>-mc-<version>/, cumulable avec --cas (<sha>-cas-<nom>-mc-<version>/) ;
#                     le verdict dit quel jar a été lancé
#
# Variables : XPACK_DELAI_S (délai maximal par version, défaut 600), XPACK_MEMOIRE (mémoire par client, défaut 6g),
# XPACK_PACKS (dossier de mini-modpacks à la place de packs/ ; packs-conflits/ : mods qui touchent aux mêmes endroits du jeu que nous),
# XPACK_FAUSSE_API_CAS (cas forcés de la fausse API, voir fausse-api/serveur.js ; vide par défaut).
# Sortie : scripts/.sortie/jeu-docker/<sha>/<version>/ (journaux, rapports de plantage, api-recue.jsonl = requêtes reçues par
# la fausse API, captures/), resume.txt (tableau) et galerie.html (version x capture, ouvrable hors ligne).
# Premier lancement : télécharge Minecraft, les loaders et MC-Runtime-Test dans le volume Docker « xpack-jeu-cache ».
# Code de sortie : 0 si aucune version n'est en ÉCHEC ou ERREUR OUTIL, 1 sinon.
set -u
export MSYS_NO_PATHCONV=1   # Git Bash ne doit pas réécrire les chemins « /cache », « /out »… passés à docker

RACINE="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
ICI="$RACINE/scripts/jeu-docker"
IMAGE="xpack-jeu-docker:13"       # à incrémenter quand le Dockerfile, entree.sh ou relais-entrees.sh change
VOLUME="xpack-jeu-cache"
DELAI="${XPACK_DELAI_S:-600}"
MEMOIRE="${XPACK_MEMOIRE:-6g}"
PACKS="$(cd "${XPACK_PACKS:-$ICI/packs}" && pwd)" || { echo "XPACK_PACKS introuvable : $XPACK_PACKS"; exit 2; }
PARALLELE=2
MOTIF=""
CAS=""
MC_FORCE=""
DOSSIER=""

while [ $# -gt 0 ]; do
    case "$1" in
        --parallele) PARALLELE="${2:?nombre attendu}"; shift 2 ;;
        --seulement) MOTIF="${2:?motif attendu}"; shift 2 ;;
        --cas) CAS="${2:?nom attendu}"; shift 2
            case "$CAS" in pause|alerte|config-url|config-consent) ;; *) echo "Cas inconnu : $CAS (pause, alerte, config-url, config-consent)"; exit 2 ;; esac ;;
        --mc) MC_FORCE="${2:?version attendue}"; shift 2
            [[ "$MC_FORCE" =~ ^[0-9]+(\.[0-9]+)+$ ]] || { echo "Version de Minecraft inconnue : $MC_FORCE (ex. 1.21, 26.1.1)"; exit 2; } ;;
        --aide|-h|--help) sed -n '2,20p' "${BASH_SOURCE[0]}" | cut -c3-; exit 0 ;;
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
SORTIE="$RACINE/scripts/.sortie/jeu-docker/$SHA${CAS:+-cas-$CAS}${MC_FORCE:+-mc-$MC_FORCE}"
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

# Découpe « xpack-companion-fabric-1.21.1-0.6.1.jar » -> loader, mc (celui du nom : MC_JAR). Avec --mc, MC est la version
# demandée : c'est elle que tout le reste utilise (id, JDK, cache, manifeste de pack), une seule source.
nom_version() {
    local b; b="$(basename "$1" .jar)"; b="${b#xpack-companion-}"
    LOADER="${b%%-*}"; local reste="${b#*-}"; MC_JAR="${reste%%-*}"; MC="${MC_FORCE:-$MC_JAR}"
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
    if [ -n "$CAS" ]; then case "$MC" in 1.12.2|1.7.10) return 0 ;; esac; fi   # variantes non codées dans ces ports
    mkdir -p "$dest/sortie-conteneur"
    local t0; t0=$(date +%s)
    local nom="xpack-jeu-$SHA-$id-$$"
    timeout $((DELAI + 180)) docker run --rm --name "$nom" --memory "$MEMOIRE" \
        -v "$VOLUME:/cache" -v "$(chemin_docker "$jar"):/jar/mod.jar:ro" -v "$(chemin_docker "$dest/sortie-conteneur"):/out" \
        -v "$(chemin_docker "$ICI/fausse-api"):/opt/xpack/fausse-api:ro" -v "$(chemin_docker "$PACKS"):/opt/xpack/packs:ro" -v "$(chemin_docker "$ICI/packs/livres"):/opt/xpack/packs/livres:ro" -e "XPACK_FAUSSE_API_CAS=${XPACK_FAUSSE_API_CAS:-}" -e "XPACK_CAS=$CAS" \
        --add-host api.xpack.saaoz.fr:127.0.0.1 --add-host xpack.saaoz.fr:127.0.0.1 --add-host evil.example:127.0.0.1 \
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
    [ -f "$dest/sortie-conteneur/api-recue.jsonl" ] && cp "$dest/sortie-conteneur/api-recue.jsonl" "$dest/" 2>/dev/null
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
    printf 'Lancé le %s\n' "$(date '+%d/%m/%Y %H:%M')"
    [ -n "$MC_FORCE" ] && printf 'Version du jeu forcée (--mc) : %s ; chaque jar est lancé sur cette version, pas sur celle de son nom\n' "$MC_FORCE"
    printf '\n'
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

    if [ -n "$CAS" ] && { [ "$MC" = 1.12.2 ] || [ "$MC" = 1.7.10 ]; }; then
        verdict="NON GÉRÉ"; detail="les variantes (--cas) ne sont pas codées en 1.12.2 et 1.7.10 : rien n'a été lancé"
    elif [ "$prep" = 3 ]; then
        verdict="NON GÉRÉ"; detail="MC-Runtime-Test 5.0.0 n'a pas de version pour $LOADER $MC : le client ne peut pas rejoindre un monde tout seul, rien n'a été lancé"
    elif [ "$prep" != 0 ]; then
        verdict="ERREUR OUTIL"; detail="installation de Minecraft/$LOADER impossible (preparation.log), le mod n'est pas en cause"; ECHECS=$((ECHECS + 1))
    elif [ "$code" = 6 ]; then
        verdict="ERREUR OUTIL"; detail="mini-modpack de test : téléchargement ou somme SHA-256 des mods de quêtes en échec (console.txt), le mod n'est pas en cause"; ECHECS=$((ECHECS + 1))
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
        ancien=""; case "$MC" in 1.12.2|1.7.10) ancien=1 ;; esac
        verif_api="$dest/sortie-conteneur/verification-api.txt"
        if [ -n "$CAS" ]; then
            # Variantes (#54). Une vérification absente = ÉCHEC avec sa raison.
            raisons=""
            ajoute() { raisons="${raisons}${raisons:+ ; }$1"; }
            [ -n "$exc" ] && ajoute "exception citant xpack : $(echo "$exc" | head -1 | cut -c1-120)"
            [ -n "$echecs_scenario" ] && ajoute "scénario : $(echo "$echecs_scenario" | cut -c1-200)"
            if [ ! -f "$verif_api" ]; then
                ajoute "requêtes reçues par la fausse API non contrôlées (verification-api.txt absent)"
            elif grep -q '^MANQUE' "$verif_api"; then
                ajoute "fausse API : $(grep '^MANQUE' "$verif_api" | sed 's/^MANQUE: //' | head -3 | tr '\n' ';' | cut -c1-240)"
            fi
            case "$CAS" in
                pause)
                    grep -qE '\[SMOKE\] in world, status=COUNTED' "$log" || ajoute "monde non comptabilisé au départ"
                    grep -qF '[SMOKE] stop confirmation shown' "$log" || ajoute "pas d'écran de confirmation avant la coupure"
                    apres="$(grep -oE 'after rejoin status=[A-Z_]*' "$log" | head -1)"
                    [ "$apres" = "after rejoin status=TRACKING_STOPPED" ] || ajoute "monde pas arrêté après sortie et retour (${apres:-pas de ligne after rejoin})"
                    grep -qF '[SMOKE] quitting' "$log" || ajoute "scénario pas allé au bout (code $code)"
                    ok="coupure confirmée (capture), progrès pendant la coupure envoyé duringPause, blocs de diamant via pause, tracking_paused reçu, monde TRACKING_STOPPED après sortie et retour (simulés côté mod)" ;;
                alerte)
                    grep -qE '\[SMOKE\] in world, status=COUNTED' "$log" || ajoute "monde non comptabilisé au départ"
                    grep -qF '[SMOKE] alert xpack.flagged.creative' "$log" || ajoute "pas d'alerte automatique pour le mode créatif"
                    grep -qF '[Contacter le support]' "$log" || grep -qF '[Contact support]' "$log" || ajoute "lien du support absent du chat"
                    grep -qF 'entrée OK : lien « [Contacter le support] » cliqué dans le chat' "$log" || ajoute "clic sur le lien du chat non vérifié"
                    grep -qF '[SMOKE] quitting' "$log" || ajoute "scénario pas allé au bout (code $code)"
                    ok="mode créatif détecté seul, alerte (capture), lien « [Contacter le support] » du chat cliqué à la souris → écran du support" ;;
                config-url)
                    [ "$joint" -gt 0 ] || ajoute "monde non rejoint (code $code)"
                    ok="adresse d'API forgée ignorée : aucune requête vers evil.example" ;;
                config-consent)
                    [ "$joint" -gt 0 ] || ajoute "monde non rejoint (code $code)"
                    grep -qF 'consent auto-refused (CI)' "$log" || ajoute "consentement pas redemandé malgré consented: true forgé"
                    ok="consented: true forgé ignoré : consentement redemandé (refusé en CI), aucune session envoyée" ;;
            esac
            if [ -n "$raisons" ]; then
                verdict="ÉCHEC"; detail="cas $CAS : $raisons"; ECHECS=$((ECHECS + 1))
            else
                verdict="RÉUSSI"; detail="cas $CAS : $ok"
            fi
        elif [ "$complet" = oui ]; then
            # Scénario complet (#51, #52) : triche + alerte, progrès, écran pause, audit des écrans du mod, et ce que la
            # fausse API a reçu. Une vérification absente = ÉCHEC avec sa raison, jamais « réussi » sans preuve.
            raisons=""
            ajoute() { raisons="${raisons}${raisons:+ ; }$1"; }
            # Mini-modpack de test (#50) : si un manifeste existe pour cette version, il DOIT avoir été installé (mods de
            # quêtes + livre + manifeste de modpack) ; sans manifeste, on le dit (pas de FTB Quests pour cette version).
            pack_manifeste="$ICI/packs/$id.json"; pack_installe="$(cat "$dest/sortie-conteneur/pack.txt" 2>/dev/null || echo absent)"
            if [ -f "$pack_manifeste" ]; then
                [ "$pack_installe" = oui ] || ajoute "mini-modpack de test non installé (pack.txt : $pack_installe)"
                [ -f "$dest/sortie-conteneur/pack-livre.txt" ] || ajoute "livre de quêtes de test non installé"
                grep -qE "ftb-quests-|BetterQuesting-" "$dest/sortie-conteneur/pack-mods.txt" 2>/dev/null || ajoute "mod de quêtes (FTB Quests ou BetterQuesting) absent du dossier mods"
                grep -qF "[SMOKE] quêtes de test : en attente de la sauvegarde" "$log" || ajoute "étape des quêtes de test non jouée (« quêtes de test : monde sauvegardé » absent)"
            fi
            [ -n "$echecs_scenario" ] && ajoute "scénario : $(echo "$echecs_scenario" | cut -c1-200)"
            grep -qF '[SMOKE] quitting' "$log" || ajoute "scénario pas allé au bout (pas de « [SMOKE] quitting »), code $code"
            grep -q 'XPACK SMOKE OK' "$log" || ajoute "progrès non détecté (« XPACK SMOKE OK » absent)"
            if ! grep -qE '\[SMOKE\] in world, status=COUNTED' "$log"; then
                ajoute "monde non suivi (attendu « in world, status=COUNTED » : $(grep -oE '\[SMOKE\] (in world, status=[A-Z_]*|hors ligne)' "$log" | head -1 | cut -c1-80))"
            fi
            grep -qF '[SMOKE] warning screen shown' "$log" || ajoute "écran d'alerte de triche non affiché (« [SMOKE] warning screen shown » absent)"
            grep -qF 'alerte de triche non vérifiée' "$log" && ajoute "alerte de triche non vérifiée (monde non suivi)"
            if [ -z "$ancien" ]; then
                # Toasts (#54) : un par coin. La limite du support : verifier.js et les lignes FAIL du scénario.
                nt="$(grep -cF '[SMOKE] toast affiché' "$log")"
                [ "$nt" -ge 4 ] || ajoute "toasts de succès : $nt coin(s) sur 4"
                grep -qF '[SMOKE] support 3 : xpack.support.limitedNoTime' "$log" || ajoute "limite du support pas vérifiée jusqu'au bout"
                # Vraies entrées clavier et souris (xdotool, #54) : commandes tapées, complétion, touches, F3+F4, Mod Menu.
                entrees="$(grep -oE 'entrées réelles \(principal\) : [0-9]+ OK, [0-9]+ échec' "$log" | head -1)"
                if [ -z "$entrees" ]; then ajoute "vraies entrées clavier et souris non jouées"
                else
                    n_ok="$(echo "$entrees" | grep -oE '[0-9]+ OK' | grep -oE '[0-9]+')"
                    [ "$n_ok" -ge 12 ] || ajoute "vraies entrées : seulement $n_ok vérifiées"
                fi
            fi
            if [ ! -f "$verif_api" ]; then
                ajoute "requêtes reçues par la fausse API non contrôlées (verification-api.txt absent)"
            elif grep -q '^MANQUE' "$verif_api"; then
                ajoute "fausse API : $(grep '^MANQUE' "$verif_api" | sed 's/^MANQUE: //' | head -3 | tr '\n' ';' | cut -c1-240)"
            fi
            if [ -n "$raisons" ]; then
                verdict="ÉCHEC"; detail="scénario complet : $raisons"; ECHECS=$((ECHECS + 1))
            else
                n="$(grep -cF '[SMOKE]' "$log")"; nreq="$(wc -l < "$dest/api-recue.jsonl" 2>/dev/null || echo 0)"
                verdict="RÉUSSI"; detail="scénario complet ($n étapes [SMOKE], aucun FAIL, monde COUNTED), alerte de triche affichée et confirmée$([ -z "$ancien" ] && echo ", 4 toasts de succès, limite du support (200 puis 429 avec et sans délai), $(grep -oE 'entrées réelles \(principal\) : [0-9]+ OK' "$log" | head -1 | grep -oE '[0-9]+ OK') entrées réelles (commandes tapées, complétion, touches, F3+F4$(grep -qF 'entrée OK : Mod Menu' "$log" && echo ", Mod Menu"))"), fausse API : integrity /give + progrès reçus ($nreq requêtes) + XPACK SMOKE OK"
                if [ -f "$pack_manifeste" ]; then detail="$detail ; mini-modpack $(tr '\n' ' ' < "$dest/sortie-conteneur/pack-mods.txt" | cut -c1-200) : modpack reconnu, catalogue de quêtes + quêtes terre/pierre terminées reçus, 3e quête jamais envoyée"; else detail="$detail ; sans mini-modpack (pas de manifeste packs/$id.json : pas de FTB Quests pour cette version)"; fi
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
                [ -n "$arret" ] && detail="$detail ; client arrêté par le script : un écran du mod est resté ouvert (MC-Runtime-Test attendait sa fermeture)"
                if grep -q '"chemin":"/v1/sessions","jeton":true' "$dest/api-recue.jsonl" 2>/dev/null; then detail="$detail ; la fausse API a vu s'ouvrir une session (compte lié et consentement pré-remplis)"; fi
            else
                verdict="ÉCHEC"; ECHECS=$((ECHECS + 1))
                if [ -n "$exc" ]; then detail="exception citant xpack : $(echo "$exc" | head -1 | cut -c1-120)"
                elif [ "$joint" -eq 0 ]; then detail="le monde n'a pas été rejoint (aucune ligne « joined the game »), code $code"
                else detail="le client s'est arrêté en erreur (code $code)"; fi
            fi
        fi
    fi
    [ -n "$MC_FORCE" ] && detail="jar $(basename "$jar" .jar) lancé sur Minecraft $MC (--mc) ; $detail"
    printf '%-20s %-4s %-18s %-7s %s\n' "$id" "$jdk" "$verdict" "${duree}s" "$detail" >> "$RESUME"
done

# ---------------------------------------------------------------- galerie : version x capture (#52)
# Une page statique (liens relatifs, aucune ressource externe) pour juger le rendu sans lancer chaque version :
# texte net, pas de « %s » ni de clé brute, rien hors de l'écran. Ouvrable hors ligne.
GALERIE="$SORTIE/galerie.html"
html() { local t="$1"; t="${t//&/&amp;}"; t="${t//</&lt;}"; t="${t//>/&gt;}"; t="${t//\"/&quot;}"; printf '%s' "$t"; }
# Colonnes : les captures connues dans l'ordre du scénario, puis toute autre trouvée.
COLONNES=(xpack-alerte-triche.png xpack-badge.png xpack-ecran-settings.png xpack-ecran-support.png xpack-ecran-team.png xpack-ecran-speedrun.png)
for jar in "${JARS[@]}"; do
    nom_version "$jar"
    for png in "$SORTIE/$LOADER-$MC"/captures/*.png; do
        [ -e "$png" ] || continue
        p="$(basename "$png")"
        trouve=0; for c in "${COLONNES[@]}"; do [ "$c" = "$p" ] && trouve=1; done
        [ "$trouve" = 1 ] || COLONNES+=("$p")
    done
done
{
    echo '<!DOCTYPE html><html lang="fr"><head><meta charset="utf-8"><title>Galerie des captures — '"$(html "$SHA")"'</title>'
    echo '<style>body{font:14px system-ui,sans-serif;margin:16px;background:#1b1b1f;color:#e6e6e6}table{border-collapse:collapse}th,td{border:1px solid #444;padding:6px;vertical-align:top}'
    echo 'th{background:#2a2a30;position:sticky;top:0}td img{width:320px;display:block;image-rendering:auto}td.vide{color:#777;text-align:center}'
    echo '.v{font-weight:bold;white-space:nowrap}.RÉUSSI{color:#7ddc7d}.ÉCHEC,.ERREUR{color:#ff7b7b}.autre{color:#e0c060}small{display:block;max-width:320px;color:#aaa}</style></head><body>'
    echo '<h1>Captures du client sans écran — jars '"$(html "$SHA")"'</h1>'
    echo '<p>Une ligne par version, une colonne par étape du scénario. Cliquer une image l'"'"'ouvre en taille réelle. Verdicts : <code>resume.txt</code>.</p>'
    echo '<table><tr><th>Version</th>'
    for c in "${COLONNES[@]}"; do echo "<th>$(html "${c%.png}")</th>"; done
    echo '</tr>'
    for jar in "${JARS[@]}"; do
        nom_version "$jar"
        id="$LOADER-$MC"
        verdict_ligne="$(grep -E "^$id " "$RESUME" | head -1)"
        v="$(echo "$verdict_ligne" | awk '{print $3}')"
        case "$v" in RÉUSSI) cls="RÉUSSI" ;; ÉCHEC) cls="ÉCHEC" ;; ERREUR) cls="ERREUR" ;; *) cls="autre" ;; esac
        echo "<tr><td class=\"v $cls\">$(html "$id")<small>$(html "$(echo "$verdict_ligne" | awk '{$1="";$2="";print}' | cut -c1-160)")</small></td>"
        for c in "${COLONNES[@]}"; do
            if [ -e "$SORTIE/$id/captures/$c" ]; then
                echo "<td><a href=\"$id/captures/$c\"><img loading=\"lazy\" src=\"$id/captures/$c\" alt=\"$(html "$id $c")\"></a></td>"
            else
                echo '<td class="vide">—</td>'
            fi
        done
        echo '</tr>'
    done
    echo '</table></body></html>'
} > "$GALERIE"

fin_total=$(date +%s)
{
    echo
    printf 'Durée totale : %s s\n' $((fin_total - debut_total))
    echo "Journaux et rapports de plantage : $SORTIE/<version>/ ; requêtes de la fausse API : <version>/api-recue.jsonl"
    echo "Galerie des captures : $GALERIE"
    echo "RÉUSSI = scénario du mod vu dans le journal. DÉMARRAGE SEUL = le jeu démarre avec le mod, rien de plus."
    echo "NON GÉRÉ = pas testé. ERREUR OUTIL = l'outillage a échoué avant le mod."
} >> "$RESUME"

echo
cat "$RESUME"
[ "$ECHECS" = 0 ]
