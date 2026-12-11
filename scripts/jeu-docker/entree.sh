#!/usr/bin/env bash
# Point d'entrée du conteneur : prépare ou lance UNE version du jeu.
#   entree.sh preparer <loader> <mc> <jdk>      installe Minecraft + loader + MC-Runtime-Test dans le cache
#   entree.sh lancer   <loader> <mc> <jdk> <délai_s> [mod.jar]   lance le client avec le mod
# Reprend les étapes de l'action headlesshq/mc-runtime-test@5.0.0 (voir runtime-test.yml).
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
    fi
    if ! telecharger_mcrt; then exit 3; fi
    cp "$MCRT_JAR" run/mods/
    cat >> run/options.txt <<OPT
onboardAccessibility:false
pauseOnLostFocus:false
OPT
    # Jars sans scénario smoke.ci (1.12.2, 1.7.10) : l'écran de consentement du mod reste ouvert et MC-Runtime-Test
    # attend sans fin qu'il se ferme (« Waiting for overlay to disappear »). Le consentement est rangé hors de
    # l'instance volontairement (#40) : on ne le pré-remplit pas. Une fois le monde rejoint et l'attente installée
    # depuis 60 s, on arrête le client et on le note dans /out/arret-ecran-mod.txt (le verdict le dit).
    (
        attente=0
        while sleep 5; do
            L=run/logs/latest.log
            [ -f "$L" ] || continue
            if grep -qE 'joined the game|logged in with entity id' "$L" && grep -q 'Waiting for overlay to disappear' "$L"; then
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
    echo "[jeu-docker] lancement $LOADER $MC (JDK $JDK, délai ${DELAI}s)"
    timeout -k 30 "$DELAI" xvfb-run -a -s "-screen 0 1920x1080x24 +extension GLX +render -noreset" \
        "$HMC_JAVA" -Dhmc.xvfb.check=true -jar headlessmc.jar launch --offline \
        --jvm "-Djava.awt.headless=true -Dxpack.smoke.ci=true" "$LOADER" "$MC"
    code=$?
    kill "$SURVEILLANT" 2>/dev/null
    echo "[jeu-docker] code de sortie : $code"
    # Récupération des journaux pour l'hôte.
    mkdir -p /out
    [ -d run/logs ] && cp -r run/logs /out/ 2>/dev/null
    [ -d run/crash-reports ] && cp -r run/crash-reports /out/ 2>/dev/null
    find run -maxdepth 2 -name 'hs_err_pid*.log' -exec cp {} /out/ \; 2>/dev/null
    exit "$code"
    ;;
*)
    echo "commande inconnue : $CMD"; exit 2 ;;
esac
