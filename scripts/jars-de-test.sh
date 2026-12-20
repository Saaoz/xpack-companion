#!/usr/bin/env bash
# Fabrique VRAIMENT les jars de toutes les versions du mod et les range dans
#   build/test-jars/<sha court>[-dirty]/
# (-dirty : l'arbre a des modifications non commitées). Le commit est aussi écrit dans chaque jar
# et affiché par /xpack diagnostic : un testeur compare les deux.
#
# Contrairement à scripts/test-local.sh, qui ne fait que compiler, ce script reconstruit les jars.
# Gradle tourne en --offline (caches déjà remplis) ; XPACK_EN_LIGNE=1 pour l'autoriser à télécharger.
#
#   scripts/jars-de-test.sh
#
# Un JDK manquant (8 pour 1.12.2, 25 pour 1.7.10 et Fabric 26.x) : la version est signalée et sautée.
set -u

RACINE="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
OFFLINE="--offline"
[ "${XPACK_EN_LIGNE:-0}" = 1 ] && OFFLINE=""
ECHECS=0
AVERTS=0

# Cherche un JDK d'une version donnée ; renvoie vide s'il n'y en a pas (même détection que test-local.sh).
trouve_jdk() {
    local version="$1" c
    # Runner GitHub : actions/setup-java exporte JAVA_HOME_<version>_X64.
    local var="JAVA_HOME_${version}_X64"
    if [ -n "${!var:-}" ] && [ -x "${!var}/bin/java" ]; then echo "${!var}"; return; fi
    for c in "/c/Program Files/Eclipse Adoptium"/jdk-"$version"* "/c/Program Files/Java"/jdk-"$version"* \
             /usr/lib/jvm/*"-$version"-* /usr/lib/jvm/java-"$version"-*; do
        if [ -x "$c/bin/java" ] || [ -x "$c/bin/java.exe" ]; then echo "$c"; return; fi
    done
}

# Même règle que gradle/build-info.gradle.
if git -C "$RACINE" rev-parse --short=8 HEAD >/dev/null 2>&1 && [ -z "$(git -C "$RACINE" rev-parse --show-prefix 2>/dev/null)" ]; then
    COMMIT="$(git -C "$RACINE" rev-parse --short=8 HEAD)"
    [ -n "$(git -C "$RACINE" status --porcelain --untracked-files=no 2>/dev/null)" ] && COMMIT="$COMMIT-dirty"
else
    COMMIT="inconnu"
fi
SORTIE="$RACINE/build/test-jars/$COMMIT"
rm -rf "$SORTIE"
mkdir -p "$SORTIE"
echo "Commit : $COMMIT"
echo "Dossier : $SORTIE"

# Copie les jars de $1/build/libs (hors -sources, -dev, -javadoc) vers le dossier de sortie.
copie() {
    local dossier="$1" n=0 j
    for j in "$dossier"/build/libs/*.jar; do
        [ -e "$j" ] || continue
        case "$j" in *-sources.jar|*-dev.jar|*-javadoc.jar|*-all-dev.jar) continue ;; esac
        cp "$j" "$SORTIE/" && n=$((n + 1))
    done
    [ "$n" -gt 0 ]
}

# $1 = libellé, $2 = dossier du jar, puis la commande de build
construit() {
    local nom="$1" dossier="$2"
    shift 2
    printf '\n== %s\n' "$nom"
    rm -f "$dossier"/build/libs/*.jar
    if "$@" >"$SORTIE/$nom.log" 2>&1 && copie "$dossier"; then
        echo "  OK"
        rm -f "$SORTIE/$nom.log"
    else
        echo "  ECHEC : voir $SORTIE/$nom.log"
        tail -15 "$SORTIE/$nom.log" | sed 's/^/      /'
        ECHECS=$((ECHECS + 1))
    fi
}

# Build racine : fabric 1.21.1, fabric 1.20.1, fabric 1.21.11, neoforge 1.21.1 / 1.21.11 / 1.21.10 / 1.21.8 / 1.21.4, forge 1.21.1, forge 1.20.1, forge 1.19.2, forge 1.18.2.
printf '\n== Build racine (Fabric 1.21.1 / 1.20.1 / 1.19.2 / 1.20.4 / 1.18.2 / 1.21.11 / 1.21.9-1.21.10 / 1.21.6-1.21.8 / 1.21.4 / 1.21.5 / 1.21.2-1.21.3, NeoForge 1.21.1 / 1.21.11 / 1.21.9-1.21.10 / 1.21.6-1.21.8 / 1.21.4, Forge 1.21.1 / 1.20.1 / 1.19.2 / 1.18.2)\n'
for d in fabric/1.21.1 fabric/1.20.1 fabric/1.19.2 fabric/1.20.4 fabric/1.18.2 fabric/1.21.11 fabric/1.21.10 fabric/1.21.8 fabric/1.21.4 fabric/1.21.5 fabric/1.21.3 neoforge/1.21.1 neoforge/1.21.11 neoforge/1.21.4 neoforge/1.21.8 neoforge/1.21.10 forge/1.21.1 forge/1.20.1 forge/1.19.2 forge/1.18.2; do rm -f "$RACINE/$d"/build/libs/*.jar; done
if (cd "$RACINE" && ./gradlew build $OFFLINE -q >"$SORTIE/racine.log" 2>&1); then
    ok=1
    for d in fabric/1.21.1 fabric/1.20.1 fabric/1.19.2 fabric/1.20.4 fabric/1.18.2 fabric/1.21.11 fabric/1.21.10 fabric/1.21.8 fabric/1.21.4 fabric/1.21.5 fabric/1.21.3 neoforge/1.21.1 neoforge/1.21.11 neoforge/1.21.4 neoforge/1.21.8 neoforge/1.21.10 forge/1.21.1 forge/1.20.1 forge/1.19.2 forge/1.18.2; do
        copie "$RACINE/$d" || { echo "  ECHEC : aucun jar dans $d/build/libs"; ok=0; ECHECS=$((ECHECS + 1)); }
    done
    [ "$ok" = 1 ] && { echo "  OK"; rm -f "$SORTIE/racine.log"; }
else
    echo "  ECHEC : voir $SORTIE/racine.log"
    tail -15 "$SORTIE/racine.log" | sed 's/^/      /'
    ECHECS=$((ECHECS + 1))
fi

construit "forge-1.16.5" "$RACINE/forge/1.16.5" bash -c "cd '$RACINE/forge/1.16.5' && ./gradlew build $OFFLINE -q"

jdk8="$(trouve_jdk 8)"
if [ -n "$jdk8" ]; then
    construit "forge-1.12.2" "$RACINE/forge/1.12.2" bash -c "cd '$RACINE/forge/1.12.2' && JAVA_HOME='$jdk8' ./gradlew build $OFFLINE -q"
else
    printf '\n== forge-1.12.2\n  ATTN  ignoré : aucun JDK 8 trouvé (ForgeGradle 2.3 l'"'"'exige)\n'
    AVERTS=$((AVERTS + 1))
fi
jdk25="$(trouve_jdk 25)"
if [ -n "$jdk25" ]; then
    construit "forge-1.7.10" "$RACINE/forge/1.7.10" bash -c "cd '$RACINE/forge/1.7.10' && JAVA_HOME='$jdk25' ./gradlew build $OFFLINE -q"
else
    printf '\n== forge-1.7.10\n  ATTN  ignoré : aucun JDK 25 trouvé (RetroFuturaGradle l'"'"'exige)\n'
    AVERTS=$((AVERTS + 1))
fi
# Fabric 26.x : projet à part fabric/26.x/, un jar par plage du jeu (26.1–26.1.2, 26.2, 26.3, 26.4), JDK 25.
if [ -n "$jdk25" ]; then
    for mc in 26.1.2 26.2 26.3 26.4; do
        construit "fabric-$mc" "$RACINE/fabric/26.x" bash -c "cd '$RACINE/fabric/26.x' && JAVA_HOME='$jdk25' ./gradlew build -Pfabric26_minecraft_version=$mc $OFFLINE -q"
    done
else
    printf '\n== fabric-26.x\n  ATTN  ignoré : aucun JDK 25 trouvé (Fabric Loom 1.19 l'"'"'exige)\n'
    AVERTS=$((AVERTS + 1))
fi

printf '\n== Jars de test pour le commit %s\n' "$COMMIT"
ls -1 "$SORTIE"/*.jar 2>/dev/null | while read -r j; do printf '  %s (%s Ko)\n' "$(basename "$j")" "$(( $(wc -c < "$j") / 1024 ))"; done
bash "$RACINE/scripts/ci/jars-propres.sh" "$SORTIE"/*.jar || ECHECS=$((ECHECS + 1))
echo "  Dossier : $SORTIE"
echo "  Dans le jeu, /xpack diagnostic doit afficher « Commit : $COMMIT »."
[ "$COMMIT" = "inconnu" ] && echo "  ATTN  commit inconnu : pas de dépôt git ici."
case "$COMMIT" in *-dirty) echo "  ATTN  -dirty : modifications non commitées ; commite avant d'envoyer des jars aux testeurs." ;; esac
if [ "$ECHECS" -gt 0 ]; then echo "  $ECHECS échec(s), $AVERTS version(s) sautée(s)"; exit 1; fi
echo "  aucun échec, $AVERTS version(s) sautée(s)"
