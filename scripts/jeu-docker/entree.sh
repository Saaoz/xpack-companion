#!/usr/bin/env bash
# Point d'entrée du conteneur : prépare ou lance UNE version du jeu.
#   entree.sh preparer <loader> <mc> <jdk>      installe Minecraft + loader + MC-Runtime-Test dans le cache
#   entree.sh lancer   <loader> <mc> <jdk> <délai_s> [mod.jar]   lance le client avec le mod
# Reprend les étapes de l'action headlesshq/mc-runtime-test@5.0.0 (ancien runtime-test.yml).
# Cache (volume Docker monté sur /cache) : /cache/minecraft (= ~/.minecraft de HeadlessMC) et /cache/mcrt.
set -u
CMD="${1:?commande}"; LOADER="${2:?loader}"; MC="${3:?mc}"; JDK="${4:?jdk}"
JAVA_JEU="/opt/jdk/$JDK"
HMC_JAVA="/opt/jdk/25/bin/java"
MCRT_VERSION="${XPACK_MCRT_VERSION:-5.0.0}"
CACHE=/cache
MCRT_JAR="$CACHE/mcrt/mc-runtime-test-$MC-$LOADER-$MCRT_VERSION.jar"
WORK=/work
mkdir -p "$CACHE/minecraft" "$CACHE/mcrt" "$WORK/HeadlessMC" "$WORK/run/mods"
cd "$WORK" || exit 2
cp /opt/hmc/headlessmc.jar "$WORK/headlessmc.jar"

# Configuration de HeadlessMC (mêmes clés que l'action). Le dossier du jeu est local au conteneur.
cat > HeadlessMC/config.properties <<CFG
hmc.java.versions=$JAVA_JEU
hmc.files.game=$WORK/run
hmc.files.game-for-each-version=false
hmc.files.mc=$CACHE/minecraft
hmc.jline.enabled=false
hmc.launcher.crash-report-watcher=true
hmc.assets.dummy=true
CFG
export HMC_FILES_LOCATION="$WORK/HeadlessMC"

# MC-Runtime-Test : jar de la release « <mc>-<version> » du dépôt headlesshq/mc-runtime-test-mod.
telecharger_mcrt() {
    [ -s "$MCRT_JAR" ] && return 0
    local tag="$MC-$MCRT_VERSION" nom="mc-runtime-test-$MC-$LOADER-latest.jar"
    local url="https://github.com/headlesshq/mc-runtime-test-mod/releases/download/$tag/$nom"
    echo "[jeu-docker] MC-Runtime-Test : $url"
    if ! curl -fsSL "$url" -o "$MCRT_JAR.part"; then
        rm -f "$MCRT_JAR.part"
        echo "[jeu-docker] NON GERE : pas de MC-Runtime-Test $MCRT_VERSION pour $LOADER $MC"
        return 3
    fi
    mv "$MCRT_JAR.part" "$MCRT_JAR"
}

# MC-Runtime-Test quitte le jeu 100 ticks après l'arrivée dans le monde, avant la fin du scénario du mod. Son
# McRuntimeTest.tickHook() est fait pour être surchargé : la copie de ce conteneur (MIT, jamais redistribuée) renvoie
# false tant que la propriété xpack.mcrt.hold vaut true. Le scénario complet du mod (SmokeTest, #51) la pose en
# entrant et la retire à la fin. Source prise au commit du tag 26.3-5.0.0 (même classe dans tous les jars 5.0.0).
MCRT_SRC_COMMIT=3305838b72b8f8f3c8b51cd6455f2f8f2fc2c594
patcher_mcrt() {
    local cible="$1" dossier="$CACHE/mcrt/patch-$MCRT_SRC_COMMIT"
    local classe="me/earth/mc_runtime_test/McRuntimeTest.class"
    if [ ! -s "$dossier/classes/$classe" ]; then
        rm -rf "$dossier"; mkdir -p "$dossier/src" "$dossier/classes"
        curl -fsSL "https://raw.githubusercontent.com/headlesshq/mc-runtime-test-mod/$MCRT_SRC_COMMIT/api/src/main/java/me/earth/mc_runtime_test/McRuntimeTest.java" \
            -o "$dossier/src/McRuntimeTest.java" || return 1
        perl -0pi -e 's/(public static boolean tickHook\(\) \{\s*return )true;/$1!Boolean.getBoolean("xpack.mcrt.hold");/' "$dossier/src/McRuntimeTest.java"
        grep -q 'xpack.mcrt.hold' "$dossier/src/McRuntimeTest.java" || { echo "[jeu-docker] tickHook introuvable"; return 1; }
        /opt/jdk/8/bin/javac -nowarn -d "$dossier/classes" "$dossier/src/McRuntimeTest.java" || return 1
    fi
    local abs; abs="$(cd "$(dirname "$cible")" && pwd)/$(basename "$cible")"
    (cd "$dossier/classes" && /opt/jdk/25/bin/jar uf "$abs" "$classe")
}

# Mini-modpack de test (#50) : si packs/<loader>-<mc>.json existe, on y installe les mods de quêtes (version fixée,
# SHA-256 vérifié, téléchargés au lancement et gardés dans le cache ; rien de tiers n'est commité), un manifeste de
# modpack (modrinth.index.json : nom + version, comme un vrai lanceur) et le petit livre de quêtes de test.
# Sans manifeste (pas de version de FTB Quests pour cette version), le jar du mod est lancé seul. Pas de repli
# silencieux : un téléchargement ou une somme fausse arrête le lancement (code 6, « ERREUR OUTIL »).
PACK_JSON="/opt/xpack/packs/$LOADER-$MC.json"
installer_pack() {
    [ -f "$PACK_JSON" ] || { echo non > /out/pack.txt; return 0; }
    mkdir -p "$CACHE/packs" run/config
    local ligne fichier url somme
    while IFS='|' read -r fichier url somme; do
        [ -n "$fichier" ] || continue
        if ! { [ -s "$CACHE/packs/$fichier" ] && echo "$somme  $CACHE/packs/$fichier" | sha256sum -c - >/dev/null 2>&1; }; then
            echo "[jeu-docker] pack : téléchargement $fichier"
            curl -fsSL "$url" -o "$CACHE/packs/$fichier.part" || { rm -f "$CACHE/packs/$fichier.part"; echo "[jeu-docker] ERREUR OUTIL : téléchargement impossible : $url"; return 6; }
            if ! echo "$somme  $CACHE/packs/$fichier.part" | sha256sum -c - >/dev/null 2>&1; then
                rm -f "$CACHE/packs/$fichier.part"; echo "[jeu-docker] ERREUR OUTIL : SHA-256 différent pour $fichier"; return 6
            fi
            mv "$CACHE/packs/$fichier.part" "$CACHE/packs/$fichier"
        fi
        cp "$CACHE/packs/$fichier" run/mods/
        echo "$fichier" >> /out/pack-mods.txt
    done < <(node -e 'const m=JSON.parse(require("fs").readFileSync(process.argv[1],"utf8"));for(const x of m.mods)console.log(x.fichier+"|"+x.url+"|"+x.sha256)' "$PACK_JSON")
    # Manifeste de modpack (format .mrpack décompressé, lu par ModpackDetector.modrinth).
    node -e 'const m=JSON.parse(require("fs").readFileSync(process.argv[1],"utf8"));require("fs").writeFileSync("run/modrinth.index.json",JSON.stringify({formatVersion:1,game:"minecraft",versionId:m.modpack.version,name:m.modpack.nom,files:[],dependencies:{minecraft:m.mc}},null,2)+"\n")' "$PACK_JSON"
    local livre; livre="$(node -e 'console.log(JSON.parse(require("fs").readFileSync(process.argv[1],"utf8")).livre||"")' "$PACK_JSON")"
    # Dossier du livre dans le jeu : config/ftbquests/quests (FTB Quests, défaut) ou config/betterquesting (BetterQuesting :
    # DefaultQuests.json, copié par le mod dans chaque nouveau monde).
    local cible; cible="$(node -e 'console.log(JSON.parse(require("fs").readFileSync(process.argv[1],"utf8")).livreCible||"config/ftbquests/quests")' "$PACK_JSON")"
    if [ -n "$livre" ] && [ -d "/opt/xpack/packs/livres/$livre" ]; then
        mkdir -p "run/$(dirname "$cible")" && rm -rf "run/$cible" && cp -r "/opt/xpack/packs/livres/$livre" "run/$cible"
        echo "$livre" > /out/pack-livre.txt
    fi
    echo oui > /out/pack.txt
}

case "$CMD" in
preparer)
    telecharger_mcrt; r=$?
    [ "$r" = 3 ] && exit 3
    echo "[jeu-docker] installation $LOADER $MC"
    "$HMC_JAVA" -jar headlessmc.jar version install "$LOADER" "$MC"
    exit $?
    ;;
lancer)
    DELAI="${5:?délai}"; MOD="${6:-}"
    mkdir -p /out
    if [ -n "$MOD" ]; then
        cp "$MOD" run/mods/
        # Le jar contient-il le scénario « XPACK SMOKE OK » (-Dxpack.smoke.ci) ? Les classes sont compressées : on les extrait.
        if unzip -p "$MOD" 2>/dev/null | grep -aq "XPACK SMOKE OK"; then echo oui > /out/scenario-ci.txt; else echo non > /out/scenario-ci.txt; fi
        # Scénario complet sur jar de release (#51) ?
        if unzip -p "$MOD" 2>/dev/null | grep -aq "xpack.mcrt.hold"; then echo oui > /out/scenario-complet.txt; else echo non > /out/scenario-complet.txt; fi
    fi
    if ! telecharger_mcrt; then exit 3; fi
    cp "$MCRT_JAR" run/mods/mc-runtime-test.jar
    rm -f /out/pack.txt /out/pack-mods.txt /out/pack-livre.txt
    # Variantes (#54, XPACK_CAS) : sans mini-modpack, le scénario ne joue que sa variante.
    rp=0; if [ -z "${XPACK_CAS:-}" ]; then installer_pack; rp=$?; else echo non > /out/pack.txt; fi
    if [ "$rp" != 0 ]; then exit "$rp"; fi
    if ! patcher_mcrt run/mods/mc-runtime-test.jar; then
        echo "[jeu-docker] ERREUR OUTIL : MC-Runtime-Test n'a pas pu être adapté au scénario complet"; exit 4
    fi
    # Scénario complet du mod (#51) : il ne joue que si l'API est réglée sur le serveur local (localhost:8787).
    mkdir -p run/config
    printf '{"apiUrl":"http://localhost:8787","linkUrl":"http://localhost:5173/link"}\n' > run/config/xpack.json
    # config/xpack.json forgée (#54), comme un modpack pourrait la livrer :
    #   config-url     : API et liaison vers un autre hôte (evil.example, renvoyé vers ce conteneur par lancer.sh) ;
    #                    le mod doit revenir à l'API officielle (elle-même bloquée par lancer.sh) et ne jamais appeler evil.example.
    #   config-consent : « consented: true » pré-coché ; le mod doit l'ignorer et redemander (refus automatique en CI).
    case "${XPACK_CAS:-}" in
        config-url) printf '{"apiUrl":"http://evil.example:8787","linkUrl":"http://evil.example:8787/link"}\n' > run/config/xpack.json ;;
        config-consent) printf '{"apiUrl":"http://localhost:8787","linkUrl":"http://localhost:5173/link","consented":true}\n' > run/config/xpack.json ;;
    esac
    # Fausse API XPack (#52), dans le conteneur : 127.0.0.1:8787, journal des requêtes dans /out/api-recue.jsonl.
    # Cas forcés : variable XPACK_FAUSSE_API_CAS (voir fausse-api/serveur.js).
    rm -f /out/api-recue.jsonl
    if [ ! -f /opt/xpack/fausse-api/serveur.js ]; then echo "[jeu-docker] ERREUR OUTIL : fausse API absente"; exit 5; fi
    node /opt/xpack/fausse-api/serveur.js > /out/fausse-api.log 2>&1 &
    FAUSSE_API=$!
    for _ in $(seq 1 20); do curl -fs http://127.0.0.1:8787/v1/health >/dev/null 2>&1 && break; sleep 0.5; done
    if ! curl -fs http://127.0.0.1:8787/v1/health >/dev/null 2>&1; then
        echo "[jeu-docker] ERREUR OUTIL : la fausse API ne répond pas (voir fausse-api.log)"; exit 5
    fi
    rm -f /out/api-recue.jsonl   # les requêtes de la sonde ci-dessus ne comptent pas
    # Compte lié + consentement donné, rangés HORS de l'instance (Credentials.defaultLocation(), comme pour un joueur qui
    # a déjà dit oui sur ce PC, décision du propriétaire du 11/12/2026). Le mod garde ses gardes : rien n'est contourné.
    # Joueur hors ligne de HeadlessMC : pseudo « Offline », UUID 22689332-a7fd-4191-9600-b0fe1135ee34 (fixes, vus dans
    # --username / --uuid de toutes les versions). Jeton factice : la fausse API accepte tout jeton non vide.
    CRED_DIR="${XDG_CONFIG_HOME:-$HOME/.config}/xpack"
    mkdir -p "$CRED_DIR"
    printf '{"servers":{"http://localhost:8787":{"22689332a7fd41919600b0fe1135ee34":{"token":"jeton-factice-fausse-api","minecraftName":"Offline"}}},"consent":true,"consentVersion":2}\n' > "$CRED_DIR/credentials.json"
    case "${XPACK_CAS:-}" in
        # Jeton aussi pour evil.example : si le mod gardait l'adresse forgée, il ouvrirait une session là-bas (vue par la fausse API).
        config-url) printf '{"servers":{"http://evil.example:8787":{"22689332a7fd41919600b0fe1135ee34":{"token":"jeton-factice-fausse-api","minecraftName":"Offline"}}},"consent":true,"consentVersion":2}\n' > "$CRED_DIR/credentials.json" ;;
        # Compte lié mais aucun consentement rangé hors de l'instance : seul « consented » du fichier forgé dit oui.
        config-consent) printf '{"servers":{"http://localhost:8787":{"22689332a7fd41919600b0fe1135ee34":{"token":"jeton-factice-fausse-api","minecraftName":"Offline"}}}}\n' > "$CRED_DIR/credentials.json" ;;
    esac
    cat >> run/options.txt <<OPT
onboardAccessibility:false
pauseOnLostFocus:false
OPT
    # Filet de sécurité : si un écran du mod reste ouvert (MC-Runtime-Test attend alors sans fin « Waiting for overlay to
    # disappear »), une fois le monde rejoint et l'attente installée depuis 60 s, on arrête le client et on le note dans
    # /out/arret-ecran-mod.txt (le verdict le dit). Le consentement étant pré-rempli ci-dessus, ce cas ne devrait plus arriver.
    (
        attente=0
        while sleep 5; do
            L=run/logs/latest.log
            [ -f "$L" ] || continue
            if grep -qE 'joined the game|logged in with entity id' "$L" && tail -n 20 "$L" | grep -q 'Waiting for overlay to disappear'; then   # attente EN COURS (fin du journal), pas une trace ancienne
                attente=$((attente + 5))
            else
                attente=0
            fi
            if [ "$attente" -ge 60 ]; then
                echo oui > /out/arret-ecran-mod.txt
                grep -m1 'Screen not yet null' "$L" > /out/ecran-bloquant.txt
                pkill -TERM -f 'xvfb-run' ; sleep 2; pkill -KILL java; pkill -KILL Xvfb
                break
            fi
        done
    ) &
    SURVEILLANT=$!
    JVM_QUETES=""; [ -f /out/pack-livre.txt ] && JVM_QUETES=" -Dxpack.smoke.quests=true"
    [ -n "${XPACK_CAS:-}" ] && JVM_QUETES="$JVM_QUETES -Dxpack.smoke.cas=$XPACK_CAS"
    echo "[jeu-docker] lancement $LOADER $MC (JDK $JDK, délai ${DELAI}s)"
    timeout -k 30 "$DELAI" xvfb-run -a -s "-screen 0 1920x1080x24 +extension GLX +render -noreset" \
        /opt/xpack/relais-entrees.sh "$WORK/entrees" "$HMC_JAVA" -Dhmc.xvfb.check=true -jar headlessmc.jar launch --offline \
        --jvm "-Djava.awt.headless=true -Dfile.encoding=UTF-8 -Dxpack.smoke.ci=true -Dxpack.smoke.entrees=$WORK/entrees$JVM_QUETES" "$LOADER" "$MC"
    code=$?
    kill "$SURVEILLANT" 2>/dev/null
    kill "$FAUSSE_API" 2>/dev/null
    # Ce que la fausse API a reçu, contrôlé par fausse-api/verifier.js (lu par le verdict de lancer.sh).
    if [ "$(cat /out/scenario-complet.txt 2>/dev/null)" = oui ]; then
        ancien=""; case "$MC" in 1.12.2|1.7.10) ancien=1 ;; esac   # pas de toasts ni de limite du support dans ces ports
        XPACK_ANCIEN="$ancien" XPACK_CAS="${XPACK_CAS:-}" node /opt/xpack/fausse-api/verifier.js /out/api-recue.jsonl $([ -f /out/pack-livre.txt ] && echo quetes "$(cat /out/pack-livre.txt)") > /out/verification-api.txt 2>&1
    fi
    echo "[jeu-docker] code de sortie : $code"
    # Récupération des journaux pour l'hôte.
    mkdir -p /out
    for m in run/saves/*/ftbquests; do [ -d "$m" ] && cp -r "$m" /out/ftbquests-monde 2>/dev/null; done
    for m in run/saves/*/betterquesting; do [ -d "$m" ] && cp -r "$m" /out/betterquesting-monde 2>/dev/null; done
    [ -f run/config/xpack.json ] && cp run/config/xpack.json /out/config-finale.json
    [ -d run/config/ftbquests ] && cp -r run/config/ftbquests /out/ftbquests-config 2>/dev/null
    [ -d run/logs ] && cp -r run/logs /out/ 2>/dev/null
    [ -d run/crash-reports ] && cp -r run/crash-reports /out/ 2>/dev/null
    [ -d run/screenshots ] && cp -r run/screenshots /out/captures 2>/dev/null
    find run -maxdepth 2 -name 'hs_err_pid*.log' -exec cp {} /out/ \; 2>/dev/null
    exit "$code"
    ;;
*)
    echo "commande inconnue : $CMD"; exit 2 ;;
esac
