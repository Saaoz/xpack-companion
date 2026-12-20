# Client Minecraft sans écran pour tester les jars du mod (#49).
# Reproduit l'action headlesshq/mc-runtime-test@5.0.0 (celle de l'ancien runtime-test.yml, remplacé par le workflow « Mod ») :
# Xvfb + Mesa (rendu logiciel), JDK 8/17/21/25, HeadlessMC et le mod MC-Runtime-Test.
# Construire et lancer : scripts/jeu-docker/lancer.sh (ne pas appeler ce fichier à la main).
# Seules sources de téléchargement : dépôts Ubuntu, GitHub (Adoptium, HeadlessMC) ; Minecraft, loaders et
# MC-Runtime-Test sont téléchargés au premier lancement, dans le volume Docker nommé « xpack-jeu-cache ».
FROM ubuntu:24.04

ENV DEBIAN_FRONTEND=noninteractive

# Xvfb, Mesa (llvmpipe + lavapipe) et les bibliothèques X11/audio dont LWJGL a besoin.
RUN apt-get update \
 && apt-get install -y --no-install-recommends \
      ca-certificates curl xvfb xauth x11-xserver-utils \
      libgl1 libgl1-mesa-dri libglx-mesa0 libegl1 mesa-vulkan-drivers \
      libxrender1 libxtst6 libxi6 libxrandr2 libxcursor1 libxxf86vm1 libxinerama1 libxext6 libxfixes3 \
      libopenal1 libpulse0 libfreetype6 fontconfig unzip procps xdotool \
 && rm -rf /var/lib/apt/lists/*

# JDK Temurin à version fixée (GitHub releases d'Adoptium), somme de contrôle vérifiée.
RUN set -eux; mkdir -p /opt/jdk; \
    get() { \
      url="$1"; sum="$2"; dest="$3"; \
      curl -fsSL "$url" -o /tmp/jdk.tgz; \
      echo "$sum  /tmp/jdk.tgz" | sha256sum -c -; \
      mkdir -p "$dest"; tar -xzf /tmp/jdk.tgz -C "$dest" --strip-components=1; rm /tmp/jdk.tgz; \
    }; \
    get https://github.com/adoptium/temurin8-binaries/releases/download/jdk8u514-b01/OpenJDK8U-jdk_x64_linux_hotspot_8u514b01.tar.gz \
        27eda854481d20806d918b30cdd417c6bed4fd15882e24f3595dc8ae7fb5d095 /opt/jdk/8; \
    get https://github.com/adoptium/temurin17-binaries/releases/download/jdk-17.0.21.1%2B2/OpenJDK17U-jdk_x64_linux_hotspot_17.0.21.1_2.tar.gz \
        0b0ac5eab6db6abaec68c9913bcddb31321e5da411c45073d520d9c125e6f7b4 /opt/jdk/17; \
    get https://github.com/adoptium/temurin21-binaries/releases/download/jdk-21.0.9%2B10/OpenJDK21U-jdk_x64_linux_hotspot_21.0.9_10.tar.gz \
        810d3773df7e0d6c4394e4e244b264c8b30e0b05a0acf542d065fd78a6b65c2f /opt/jdk/21; \
    get https://github.com/adoptium/temurin25-binaries/releases/download/jdk-25.0.5.1%2B2/OpenJDK25U-jdk_x64_linux_hotspot_25.0.5.1_2.tar.gz \
        760f91b22c3efc9bd1b64ff950598231be82928cc807e30691a0e7a2995a62c0 /opt/jdk/25

# HeadlessMC 3.0.0-RC5 (même version que l'action), lancé avec le JDK 25 comme dans l'action.
RUN mkdir -p /opt/hmc \
 && curl -fsSL https://github.com/headlesshq/headlessmc/releases/download/3.0.0-RC5/headlessmc.jar -o /opt/hmc/headlessmc.jar \
 && echo "240809e92fdf0dc880bf4a9a5d2e2657a7172f9c603fc5f5536fe4f0aa16e833  /opt/hmc/headlessmc.jar" | sha256sum -c -

ENV XPACK_MCRT_VERSION=5.0.0 \
    LIBGL_ALWAYS_SOFTWARE=1 \
    GALLIUM_DRIVER=llvmpipe

# Node (dépôt Ubuntu) : fausse API XPack (fausse-api/, #52), lancée dans le conteneur avant le client.
# Couche à part, après le JDK : changer cette ligne ne retélécharge pas les JDK.
RUN apt-get update \
 && apt-get install -y --no-install-recommends nodejs \
 && rm -rf /var/lib/apt/lists/*

COPY entree.sh relais-entrees.sh /opt/xpack/
RUN chmod +x /opt/xpack/entree.sh /opt/xpack/relais-entrees.sh
ENTRYPOINT ["/opt/xpack/entree.sh"]
