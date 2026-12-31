package net.xpack.companion.forge1122;

import net.xpack.companion.legacy.Lang;
import net.xpack.companion.legacy.LocalCommand;
import net.xpack.companion.legacy.LegacyUi;
import net.xpack.companion.legacy.PauseBlock;
import net.xpack.companion.core.ItemKey;
import net.xpack.companion.core.PauseButtonLayout;
import net.xpack.companion.legacy.SettingsScreen;
import net.xpack.companion.legacy.SpeedrunLegacy;
import net.xpack.companion.legacy.SupportScreen;
import net.xpack.companion.legacy.TeamScreen;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.resources.ResourcePackRepository;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.client.CPacketChatMessage;
import net.minecraft.network.play.client.CPacketClientStatus;
import net.minecraft.network.play.server.SPacketAdvancementInfo;
import net.minecraft.network.play.server.SPacketCollectItem;
import net.minecraft.network.play.server.SPacketStatistics;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.stats.StatBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.GameType;
import net.minecraftforge.client.event.ClientChatEvent;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.xpack.companion.core.ApiClient;
import net.xpack.companion.core.Config;
import net.xpack.companion.core.Credentials;
import net.xpack.companion.core.Diagnostics;
import net.xpack.companion.core.IntegrityRules;
import net.xpack.companion.core.ItemArrivals;
import net.xpack.companion.core.J8;
import net.xpack.companion.core.LegacyStats;
import net.xpack.companion.core.ModFiles;
import net.xpack.companion.core.ModpackDetector;
import net.xpack.companion.core.QuestRewards;
import net.xpack.companion.core.QuestWatcher;
import net.xpack.companion.core.XPackCore;

/**
 * Pont entre Minecraft 1.12.2 (noms MCP) et le cœur du mod. Pas de Mixin en 1.12.2 : les progrès,
 * statistiques et ramassages sont lus dans les paquets du serveur par {@link PacketSpy}, les
 * commandes par l'événement de chat de Forge, le reste à chaque tick du client.
 */
public final class Client1122 {
    private static final String MOD_VERSION = "0.5.0";
    /** Fréquence de demande des statistiques au serveur (#36). */
    private static final int STATS_INTERVAL_TICKS = 20 * 60;
    /** Vérification du mode de jeu et des capacités (#47, #48). */
    private static final int STATE_INTERVAL_TICKS = 10;
    /** Relevé de l'inventaire pour le journal des objets reçus (#128). */
    private static final int ITEMS_INTERVAL_TICKS = 20;
    private static final int PAUSE_BUTTON_ID = 7_300;
    private static final String PLAY_TIME = "minecraft:custom/minecraft:play_time";

    private static XPackCore core;
    private static Path configDir;
    private static Path gameDir;
    private static List<String> modIds = J8.listOf();
    private static boolean inWorld;
    private static int ticks;
    /** Quêtes BetterQuesting du monde solo en cours (RLCraft) ; null sans BetterQuesting ou en multijoueur. */
    private static QuestWatcher quests;
    private static long ticksSinceStats;
    /** Multijoueur : temps joué reçu avec les dernières statistiques (-1 : pas encore reçu). */
    private static long playerPlaytime = -1;
    private static Object lastPlayer;
    private static Set<String> questRewards;

    /** Actions à jouer au prochain tick : le chat se ferme juste après l'envoi d'une commande et refermerait un écran ouvert tout de suite. */
    private static final java.util.Queue<Runnable> DEFERRED = new java.util.concurrent.ConcurrentLinkedQueue<>();

    public static void defer(Runnable action) {
        DEFERRED.add(action);
    }

    private Client1122() {}

    public static XPackCore core() {
        return core;
    }

    // ------------------------------------------------------------------ démarrage

    static void init() {
        Minecraft mc = Minecraft.getMinecraft();
        gameDir = mc.gameDir.toPath();
        ModFiles.start(gameDir); // empreintes des jars (#76), en fond, envoyées seulement avec une session
        configDir = new File(mc.gameDir, "config").toPath();
        List<String> ids = new ArrayList<>();
        for (ModContainer m : Loader.instance().getModList()) ids.add(m.getModId());
        modIds = J8.copyOf(ids);

        Path configFile = configDir.resolve("xpack.json");
        Config config = Config.load(configFile);
        config.save(configFile); // écrit les valeurs par défaut au premier lancement
        String userAgent = "XPackCompanion/" + MOD_VERSION + " (forge 1.12.2)";
        ApiClient api = new ApiClient(ApiClient.http(() -> config.apiUrl, userAgent));
        core = new XPackCore(config, configFile, new Credentials(Credentials.defaultLocation()), api, new LegacyUi(), mc::addScheduledTask, Clock.systemUTC(), IntegrityRules.bundled());
        core.setLoadedMods(modIds);
        core.setLocalProbe(new ApiClient(ApiClient.http(Config.LOCAL_API, userAgent)));
        // Fichier du monde écrit hors du thread de jeu (#74), et une dernière fois à la fermeture.
        ExecutorService disk = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "XPack disk");
            t.setDaemon(true);
            return t;
        });
        core.writeWorldFilesWith(disk);
        Runtime.getRuntime().addShutdownHook(new Thread(core::flushWorldFile, "XPack flush"));
        MinecraftForge.EVENT_BUS.register(new Client1122());
        MinecraftForge.EVENT_BUS.register(new ChatSuggestions());
        MinecraftForge.EVENT_BUS.register(new Toasts1122());
        net.minecraftforge.client.ClientCommandHandler.instance.registerCommand(new XPackCommand());
    }

    // ------------------------------------------------------------------ connexion : espion de paquets

    @SubscribeEvent
    public void onConnected(FMLNetworkEvent.ClientConnectedToServerEvent event) {
        NetworkManager manager = event.getManager();
        try {
            if (manager.channel().pipeline().get(PacketSpy.NAME) == null) manager.channel().pipeline().addBefore("packet_handler", PacketSpy.NAME, new PacketSpy());
        } catch (RuntimeException | LinkageError e) {
            // Pipeline inattendu (un autre mod a renommé « packet_handler ») : jamais couper la connexion, on se passe de l'espion.
            org.apache.logging.log4j.LogManager.getLogger("xpack").warn("[XPack] espion de paquets non installé : {}", e.toString());
        }
    }

    // ------------------------------------------------------------------ tick client

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || core == null) return;
        Minecraft mc = Minecraft.getMinecraft();
        // Seulement en jeu, sans écran : pas pendant le chargement du monde (qui fermerait l'écran) ni avec le chat ouvert.
        if (mc.currentScreen == null && mc.world != null) for (Runnable r; (r = DEFERRED.poll()) != null; ) r.run();
        boolean nowInWorld = mc.world != null && mc.player != null && mc.getConnection() != null;
        if (nowInWorld && !inWorld) join(mc);
        if (!nowInWorld && inWorld) {
            ticks = 0;
            stopQuests();
            SpeedrunLegacy.onLeaveWorld(core);
            core.onLeaveWorld();
        }
        inWorld = nowInWorld;
        speedrunTick(mc);
        Toasts1122.tick(mc);
        Sounds1122.tick(mc);
        if (inWorld) ItemIcons1122.tick(mc, core);

        if (inWorld) {
            ticksSinceStats++;
            long playtime = playtime(mc);
            core.setPlaytime(playtime);
            ticks++;
            if (quests != null) quests.tick();
            if (ticks % STATE_INTERVAL_TICKS == 0 && mc.playerController != null) {
                core.onPlayerState(new XPackCore.PlayerState(mc.playerController.getCurrentGameType().getName(), mc.player.capabilities.disableDamage), playtime);
                core.onCheatsAllowed(cheatsAllowed(mc));
                Map<String, String> others = new HashMap<>();
                for (NetworkPlayerInfo info : mc.getConnection().getPlayerInfoMap()) {
                    if (!info.getGameProfile().getId().equals(mc.player.getUniqueID())) others.put(info.getGameProfile().getId().toString(), info.getGameProfile().getName());
                }
                core.setOtherPlayers(others);
                // Badge de difficulté (#116).
                boolean hardcore = mc.world.getWorldInfo().isHardcoreModeEnabled();
                String difficulty = hardcore ? "hardcore" : mc.world.getDifficulty().name().toLowerCase(Locale.ROOT);
                core.onDifficulty(difficulty, mc.getIntegratedServer() != null && !mc.world.getWorldInfo().isDifficultyLocked() && !hardcore, playtime);
                core.onResourcePacks(resourcePacks(mc), playtime);
            }
            if (mc.player != lastPlayer) {
                // Réapparition ou changement de dimension : nouveau joueur, inventaire renvoyé par le serveur.
                lastPlayer = mc.player;
                core.resetInventory();
            }
            if (ticks % ITEMS_INTERVAL_TICKS == 0) observeInventory(mc, playtime);
            // Première demande 5 s après l'entrée dans le monde, puis toutes les 60 s.
            if ((ticks == 100 || ticks % STATS_INTERVAL_TICKS == 0) && !core.trackedStats().isEmpty()) {
                mc.getConnection().sendPacket(new CPacketClientStatus(CPacketClientStatus.State.REQUEST_STATS));
            }
        }
        SmokeTest1122.tick(mc, inWorld);
        core.tick();
    }

    private static void join(Minecraft mc) {
        playerPlaytime = -1;
        ticksSinceStats = 0;
        lastPlayer = mc.player;
        if (questRewards == null) questRewards = QuestRewards.scan(gameDir);
        core.setQuestRewards(questRewards);
        core.onJoinWorld(worldContext(mc));
        SpeedrunLegacy.onJoinWorld(core);
        refreshCatalog(mc);
        startQuests(mc);
    }

    /**
     * Livre BetterQuesting (RLCraft) : chaque quête est un succès. Solo seulement : en multijoueur
     * les fichiers de quêtes restent sur le serveur.
     */
    private static void startQuests(Minecraft mc) {
        stopQuests();
        IntegratedServer server = mc.getIntegratedServer();
        if (server == null || !modIds.contains("betterquesting")) return;
        Path worldDir = server.getWorld(0).getSaveHandler().getWorldDirectory().toPath();
        quests = new QuestWatcher(core, worldDir, mc.player.getUniqueID().toString(), Client1122::translate,
                () -> mc.gameSettings.language == null ? "en_us" : mc.gameSettings.language, () -> playtime(mc));
    }

    private static void stopQuests() {
        if (quests != null) quests.close();
        quests = null;
    }

    /** Texte du jeu pour une clé de traduction ; un texte déjà rédigé (GT: New Horizons) reste tel quel. */
    private static String translate(String key) {
        if (key == null || key.isEmpty() || key.indexOf(' ') >= 0 || !I18n.hasKey(key)) return key;
        return I18n.format(key);
    }

    private static XPackCore.WorldContext worldContext(Minecraft mc) {
        IntegratedServer server = mc.getIntegratedServer();
        Path storeFile;
        String kind;
        boolean cheatsAllowed;
        GameType mode = mc.playerController != null ? mc.playerController.getCurrentGameType() : GameType.SURVIVAL;
        boolean creative = mode == GameType.CREATIVE || mode == GameType.SPECTATOR;
        if (server != null) {
            storeFile = server.getWorld(0).getSaveHandler().getWorldDirectory().toPath().resolve("xpack.json");
            kind = "singleplayer";
            cheatsAllowed = server.getWorld(0).getWorldInfo().areCommandsAllowed();
            // Monde créé en créatif : un monde de test, même si le joueur est repassé en survie.
            creative |= server.getWorld(0).getWorldInfo().getGameType() == GameType.CREATIVE;
        } else {
            net.minecraft.client.multiplayer.ServerData data = mc.getCurrentServerData();
            String address = data != null ? data.serverIP : "inconnu";
            storeFile = net.xpack.companion.core.ServerStore.fileFor(sha256(address.toLowerCase(Locale.ROOT)).substring(0, 24), configDir);
            kind = "multiplayer";
            cheatsAllowed = mc.player.canUseCommand(2, "");
        }
        JsonObject fingerprint = new JsonObject();
        fingerprint.addProperty("minecraft", "1.12.2");
        fingerprint.addProperty("loader", "forge");
        fingerprint.addProperty("modsHash", ModpackDetector.modsHash(modIds));
        fingerprint.addProperty("modCount", modIds.size());
        ModFiles.addTo(fingerprint, gameDir); // recouvrement avec la version officielle du pack (#76)
        fingerprint.addProperty("modVersion", MOD_VERSION);
        JsonArray helpers = new JsonArray();
        for (String h : core.miningHelpers()) helpers.add(new com.google.gson.JsonPrimitive(h));
        fingerprint.add("miningMods", helpers);
        // Horloge de playtimeTicks (#74) : le serveur ne prend pas le changement d'horloge pour un recul.
        fingerprint.addProperty("playtimeClock", server != null ? "world" : "player");
        return new XPackCore.WorldContext(storeFile, kind, Instant.now().toString(), cheatsAllowed, mc.player.getUniqueID().toString(), mc.player.getName(),
                ModpackDetector.detect(gameDir, modIds), fingerprint, creative);
    }

    /**
     * Temps de jeu des événements (#74). Solo : l'âge du monde. Multijoueur : le temps joué par le
     * joueur, car l'âge du monde est celui du serveur. Les statistiques n'arrivent que toutes les
     * 60 s : on ajoute les ticks écoulés depuis.
     */
    private static long playtime(Minecraft mc) {
        if (mc.getIntegratedServer() != null) return mc.world.getTotalWorldTime();
        long played = playerPlaytime < 0 ? 0 : playerPlaytime + ticksSinceStats;
        return Math.max(played, core.playtimeFloor());
    }

    /** Commandes de triche possibles : monde ouvert avec les commandes, ou joueur opérateur. */
    private static boolean cheatsAllowed(Minecraft mc) {
        IntegratedServer server = mc.getIntegratedServer();
        return server != null ? server.getWorld(0).getWorldInfo().areCommandsAllowed() : mc.player.canUseCommand(2, "");
    }

    private static List<String> resourcePacks(Minecraft mc) {
        List<String> out = new ArrayList<>();
        for (ResourcePackRepository.Entry e : mc.getResourcePackRepository().getRepositoryEntries()) out.add(e.getResourcePackName());
        return out;
    }

    // ------------------------------------------------------------------ progrès, statistiques, ramassages (paquets)

    /**
     * Progrès reçus (#35). On lit après le traitement du paquet par le jeu : notre tâche en planifie
     * une seconde, qui passe donc après celle que le jeu planifie pour ce même paquet.
     */
    static void onAdvancementPacket(SPacketAdvancementInfo packet) {
        Minecraft mc = Minecraft.getMinecraft();
        boolean reset = packet.isFirstSync();
        boolean added = !packet.getAdvancementsToAdd().isEmpty();
        Map<ResourceLocation, AdvancementProgress> progress = packet.getProgressUpdates();
        mc.addScheduledTask(() -> mc.addScheduledTask(() -> {
            if (core == null || mc.world == null || mc.player == null) return;
            if (!inWorld) {
                // Le paquet initial arrive avant le premier tick « en jeu » : on ouvre la partie tout de suite.
                join(mc);
                inWorld = true;
            }
            List<String> done = new ArrayList<>();
            for (Map.Entry<ResourceLocation, AdvancementProgress> e : progress.entrySet()) {
                if (e.getValue().isDone()) done.add(e.getKey().toString());
            }
            if (!done.isEmpty()) core.onAdvancements(done, reset, playtime(mc));
            SmokeTest1122.onAdvancements(done);
            // Progrès nouvellement visibles (multijoueur) : le catalogue envoyé à XPack s'enrichit (#80).
            if (reset || added) refreshCatalog(mc);
        }));
    }

    /** Catalogue des progrès du modpack (#80) : solo = l'arbre complet du serveur intégré, multijoueur = ce que le serveur montre. */
    private static void refreshCatalog(Minecraft mc) {
        if (core == null || mc.world == null) return;
        IntegratedServer server = mc.getIntegratedServer();
        Iterable<Advancement> all = server != null
                ? server.getAdvancementManager().getAdvancements()
                : mc.getConnection() != null ? mc.getConnection().getAdvancementManager().getAdvancementList().getAdvancements() : new ArrayList<Advancement>();
        List<XPackCore.AdvancementInfo> out = new ArrayList<>();
        for (Advancement a : all) {
            DisplayInfo d = a.getDisplay();
            if (d == null) continue;
            ResourceLocation icon = Item.REGISTRY.getNameForObject(d.getIcon().getItem());
            out.add(new XPackCore.AdvancementInfo(a.getId().toString(), a.getParent() == null ? null : a.getParent().getId().toString(), d.getTitle().getUnformattedText(),
                    d.getDescription().getUnformattedText(), d.getFrame().getName(), icon == null ? "minecraft:air" : ItemKey.of(icon.toString(), d.getIcon().getHasSubtypes() ? d.getIcon().getMetadata() : 0), d.isHidden()));
        }
        core.onAdvancementCatalog(out, mc.gameSettings.language == null ? "en_us" : mc.gameSettings.language);
    }

    /** Statistiques reçues après notre demande (#36), au format commun (voir {@link LegacyStats}). */
    static void onStatsPacket(SPacketStatistics packet) {
        Map<StatBase, Integer> stats = packet.getStatisticMap();
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            if (core == null || mc.world == null) return;
            Map<String, Integer> out = new HashMap<>();
            for (Map.Entry<StatBase, Integer> e : stats.entrySet()) {
                String key = LegacyStats.toKey(e.getKey().statId);
                if (key != null) out.put(key, e.getValue());
            }
            Integer played = out.get(PLAY_TIME);
            if (played != null) {
                playerPlaytime = played;
                ticksSinceStats = 0;
            }
            core.onStats(out, playtime(mc));
        });
    }

    /** Ramassage d'un objet (#128) : l'entité de l'objet existe encore tant que la tâche passe avant celle du jeu. */
    static void onCollectItemPacket(SPacketCollectItem packet) {
        int itemId = packet.getCollectedItemEntityID();
        int playerId = packet.getEntityID();
        int amount = packet.getAmount();
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            if (core == null || mc.world == null || mc.player == null || playerId != mc.player.getEntityId()) return;
            Entity e = mc.world.getEntityByID(itemId);
            if (e instanceof EntityItem) core.onItemPickup(itemId(((EntityItem) e).getItem()), amount);
        });
    }

    // ------------------------------------------------------------------ objets reçus (#128)

    /** Inventaire complet (armure, seconde main) et objet tenu au curseur, par identifiant d'objet. */
    private static void observeInventory(Minecraft mc, long playtime) {
        Map<String, Integer> counts = new HashMap<>();
        for (ItemStack s : mc.player.inventory.mainInventory) count(counts, s);
        for (ItemStack s : mc.player.inventory.armorInventory) count(counts, s);
        for (ItemStack s : mc.player.inventory.offHandInventory) count(counts, s);
        count(counts, mc.player.inventory.getItemStack());
        boolean nearPlayer = false;
        for (Object p : mc.world.playerEntities) {
            if (p != mc.player && ((Entity) p).getDistanceSq(mc.player) < 64) nearPlayer = true;
        }
        core.onInventory(counts, new ItemArrivals.Context(screenId(mc.currentScreen), nearPlayer), playtime);
    }

    private static void count(Map<String, Integer> counts, ItemStack stack) {
        if (stack == null || stack.isEmpty()) return;
        String id = itemId(stack);
        Integer prev = counts.get(id);
        counts.put(id, (prev == null ? 0 : prev) + stack.getCount());
    }

    private static String itemId(ItemStack stack) {
        ResourceLocation id = Item.REGISTRY.getNameForObject(stack.getItem());
        return id == null ? "unknown" : id.toString();
    }

    /** Écran ouvert à l'arrivée d'un objet : inventaire, chat, ou nom de l'écran (coffre, four, quêtes d'un mod). */
    private static String screenId(GuiScreen screen) {
        if (screen == null) return null;
        if (screen instanceof GuiChat) return "chat";
        if (screen instanceof GuiInventory) return "inventory";
        if (screen instanceof GuiContainer) return screen.getClass().getSimpleName();
        return screen.getClass().getSimpleName();
    }

    // ------------------------------------------------------------------ commandes (#44) et /xpack

    @SubscribeEvent
    public void onChat(ClientChatEvent event) {
        String message = event.getMessage();
        if (core == null || message == null || !message.startsWith("/")) return;
        String command = message.substring(1);
        if (handleLocalCommand(command)) {
            event.setCanceled(true);
            return;
        }
        // Retenue : l'écran d'alerte demande confirmation, puis renvoie la commande tel quel (sans repasser par ici).
        Consumer<String> resend = c -> {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.getConnection() != null) mc.getConnection().sendPacket(new CPacketChatMessage("/" + c));
        };
        if (!core.onCommand(command, resend)) event.setCanceled(true);
    }

    /** Commandes du mod, traitées dans le client et jamais envoyées au serveur (voir {@link LocalCommand}). */
    public static boolean handleLocalCommand(String command) {
        return LocalCommand.handle(command);
    }

    public static Path gameDir() {
        return gameDir;
    }

    public static List<String> modIds() {
        return modIds;
    }

    public static String modVersion() {
        return MOD_VERSION;
    }

    /** Speedrun libre (#47) : données du tick passées au code commun (rien ici ne s'active sans l'option du joueur). */
    private static void speedrunTick(Minecraft mc) {
        boolean in = inWorld && mc.player != null && mc.world != null;
        SpeedrunLegacy.tick(core, in, mc.isGamePaused(), mc.currentScreen instanceof net.minecraft.client.gui.GuiDownloadTerrain, mc.currentScreen != null,
                mc.currentScreen instanceof net.minecraft.client.gui.GuiWinGame,
                in ? mc.player.posX : 0, in ? mc.player.posY : 0, in ? mc.player.posZ : 0, in ? "dim" + mc.world.provider.getDimension() : "");
    }

    /** Chrono du speedrun dessiné sur le jeu, une fois tout le reste de l'interface dessiné. */
    @SubscribeEvent
    public void onOverlay(net.minecraftforge.client.event.RenderGameOverlayEvent.Post event) {
        if (event.getType() != net.minecraftforge.client.event.RenderGameOverlayEvent.ElementType.ALL || core == null || !inWorld) return;
        Minecraft mc = Minecraft.getMinecraft();
        SpeedrunLegacy.render(core, mc.fontRenderer, event.getResolution().getScaledWidth(), event.getResolution().getScaledHeight(), mc.gameSettings.hideGUI);
    }

    // ------------------------------------------------------------------ bouton XPack du menu pause

    @SubscribeEvent
    public void onPauseMenuInit(GuiScreenEvent.InitGuiEvent.Post event) {
        if (!(event.getGui() instanceof GuiIngameMenu)) return;
        if (core != null) core.onPauseMenu();
        // Bouton ⚙ en haut à gauche par défaut, ou où le joueur l'a mis (#78) ; le badge d'état s'affiche à côté.
        PauseButtonLayout.Layout block = PauseBlock.place(event.getGui().width, event.getGui().height);
        event.getButtonList().add(new GuiButton(PAUSE_BUTTON_ID, block.gear.x, block.gear.y, block.gear.width, 20, "") {
            @Override
            public void drawButton(Minecraft mc, int mouseX, int mouseY, float partialTicks) {
                super.drawButton(mc, mouseX, mouseY, partialTicks);
                if (!visible) return;
                boolean hovered = mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
                net.xpack.companion.legacy.GearIcon.draw(x, y, width, height, hovered);
            }
        });
    }

    /** Pastille 🟢 comptabilisé / 🟡 hors-ligne ou non lié / 🔴 non comptabilisé (#39), à droite du bouton ⚙. */
    @SubscribeEvent
    public void onPauseMenuDraw(GuiScreenEvent.DrawScreenEvent.Post event) {
        if (!(event.getGui() instanceof GuiIngameMenu) || core == null) return;
        PauseBlock.drawBadge(event.getGui().width, event.getGui().height);
    }

    @SubscribeEvent
    public void onPauseMenuAction(GuiScreenEvent.ActionPerformedEvent.Post event) {
        if (event.getGui() instanceof GuiIngameMenu && event.getButton().id == PAUSE_BUTTON_ID) {
            Minecraft.getMinecraft().displayGuiScreen(new SettingsScreen(event.getGui()));
        }
    }

    private static String sha256(String s) {
        try {
            return J8.hex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
