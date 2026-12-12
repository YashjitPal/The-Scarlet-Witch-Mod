package com.yashjit.scarlet.client.dev;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.client.ScarletKeyMappings;
import com.yashjit.scarlet.client.costume.SpeedWardrobe;
import com.yashjit.scarlet.client.costume.VisionWardrobe;
import com.yashjit.scarlet.client.fx.MindspacePassage;
import com.yashjit.scarlet.player.VisionAppearance;
import com.yashjit.scarlet.player.VisionForm;
import com.yashjit.scarlet.player.SpeedAppearance;
import com.yashjit.scarlet.player.WiccanOutfit;
import com.yashjit.scarlet.player.GlowingEyes;
import net.minecraft.client.gui.components.Checkbox;
import com.yashjit.scarlet.client.costume.WiccanWardrobe;
import com.yashjit.scarlet.client.anim.Ease;
import com.yashjit.scarlet.client.anim.FirstPersonGestures;
import com.yashjit.scarlet.client.config.SettingsScreen;
import com.yashjit.scarlet.client.darkhold.DreamwalkClient;
import com.yashjit.scarlet.client.hex.HomePlacement;
import com.yashjit.scarlet.client.hex.ShowrunnerScreen;
import com.yashjit.scarlet.client.magic.MindControlClient;
import com.yashjit.scarlet.darkhold.Dreamwalk;
import com.yashjit.scarlet.entity.DreamBody;
import com.yashjit.scarlet.entity.StarkAI;
import com.yashjit.scarlet.hex.HexSky;
import com.yashjit.scarlet.network.DreamPayload;
import com.yashjit.scarlet.hex.HexBuild;
import com.yashjit.scarlet.network.ShowrunnerPayload;
import com.yashjit.scarlet.client.magic.SpellWheel;
import com.yashjit.scarlet.client.magic.TelekinesisClient;
import com.yashjit.scarlet.hex.Hex;
import com.yashjit.scarlet.hex.HexData;
import com.yashjit.scarlet.hex.HexSnapshot;
import com.yashjit.scarlet.hex.Hexes;
import com.yashjit.scarlet.hex.Residents;
import com.yashjit.scarlet.hex.Sitcom;
import com.yashjit.scarlet.magic.Magic;
import com.yashjit.scarlet.magic.WiccanMagic;
import com.yashjit.scarlet.magic.Mastery;
import com.yashjit.scarlet.magic.Spell;
import com.yashjit.scarlet.network.CastPayload;
import com.yashjit.scarlet.network.SelectSpellPayload;
import com.yashjit.scarlet.network.ToggleSuitPayload;
import com.yashjit.scarlet.platform.Services;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import com.mojang.serialization.Lifecycle;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Development-only automated scenes for reviewing visuals without manual play.
 *
 * <p>Enabled by {@code -Pshowcase=<scene>} on a {@code runClient} task. Loads a flat creative test world, plays the
 * scene's steps and saves screenshots to {@code runs/client/screenshots/scarlet_*.png}. Then it hands control to the
 * player, or quits if {@code -PshowcaseQuit} is also given.
 */
public final class Showcase {

    /**
     * Films are made in a world of ordinary land grown from a seed of its own, given by {@code -PshowcaseFilm}; other
     * scenes play on flat test ground, or in a copy of a world someone played, given by {@code -PshowcaseWorld=<folder>}.
     */
    private static final @Nullable String WORLD_GIVEN = System.getProperty("scarlet.showcase.world");
    /** Or a world of ordinary land grown from a seed given by {@code -PshowcaseSeed=<seed>}, someone's own world's. */
    private static final @Nullable Long SEED_GIVEN = Long.getLong("scarlet.showcase.seed");
    private static final boolean FILM_WORLD = "film".equals(WORLD_GIVEN) || SEED_GIVEN != null;
    private static final boolean PLAYED_WORLD = WORLD_GIVEN != null && !WORLD_GIVEN.isBlank() && !"film".equals(WORLD_GIVEN);
    private static final String WORLD = PLAYED_WORLD ? WORLD_GIVEN : SEED_GIVEN != null ? "scarlet-seed-" + SEED_GIVEN : FILM_WORLD ? "scarlet-film"
            : "scarlet-showcase";
    private static final long FILM_SEED = SEED_GIVEN != null ? SEED_GIVEN : 20261004L;
    private static final @Nullable String SCENE = System.getProperty("scarlet.showcase");
    private static final boolean QUIT = Boolean.getBoolean("scarlet.showcase.quit");
    /** A server to play the scene on instead of the test world, given by {@code -PshowcaseServer=<address>}. */
    private static final @Nullable String SERVER = System.getProperty("scarlet.showcase.server");
    private static final int SETTLE_TICKS = 60;
    /** Half a block on into the Hex, for whoever is stepped in through its wall a little at a time. */
    private static final String STEP_IN = "execute as @a at @s run tp @s ~ ~ ~-0.5";
    private static final String PIG_IN = "execute as @e[tag=scarlet_walker] at @s run tp @s ~ ~ ~-0.5";

    private static State state = State.WAITING_FOR_MENU;
    private static int wait;
    private static int index;
    private static List<Step> steps = List.of();
    private static @Nullable ArmorStand camera;
    /** A camera move under way, the free camera put along its path each tick as the steps go on. */
    private static @Nullable Move move;
    private static @Nullable Entity subject;
    /** Where the player stood when a scene marked it, for views and aims placed from there. */
    private static Vec3 anchor = Vec3.ZERO;
    /** While a scene clicks the mouse itself, which goes through as a player's click would. */
    private static boolean clicking;
    /** How far either way from the anchor the ground is noted, past where a Hex cast there builds. */
    private static final int GROUND_REACH = 44;
    /** The blocks around the anchor as a scene noted them, by position. */
    private static final java.util.Map<Long, BlockState> GROUND = new java.util.HashMap<>();
    private static @Nullable Boolean savedImprovedTransparency;
    private static @Nullable BackupConfirmScreen answeredPrompt;
    /** While a film wants only the mod's own overlays over the picture, the rest of the HUD left undrawn. */
    private static boolean overlaysOnly;
    /** How far ahead of whoever an orbit circles it looks, so that what they face is in the shot with them. */
    private static double lookAhead;

    private Showcase() {
    }

    public static boolean enabled() {
        return SCENE != null && !SCENE.isBlank() && Services.PLATFORM.isDevelopmentEnvironment();
    }

    public static boolean isFreeCameraActive() {
        return camera != null && Minecraft.getInstance().getCameraEntity() == camera;
    }

    public static boolean overlaysOnly() {
        return overlaysOnly;
    }

    /**
     * While a scene plays, the real keyboard and mouse are ignored, so typing elsewhere while its window has focus
     * cannot walk the player off or open screens mid-scene. The scene presses its own keys directly.
     */
    public static boolean ignoresPlayerInput() {
        return enabled() && state != State.DONE && !clicking;
    }

    public static void tick(Minecraft minecraft) {
        switch (state) {
            case WAITING_FOR_MENU -> {
                if (minecraft.gui.overlay() == null && minecraft.gui.screen() != null) {
                    minecraft.options.pauseOnLostFocus = false;
                    steps = scene(SCENE);
                    openWorld(minecraft);
                    state = State.WAITING_FOR_WORLD;
                }
            }
            case WAITING_FOR_WORLD -> {
                if (minecraft.gui.screen() instanceof BackupConfirmScreen screen) {
                    skipBackupPrompt(screen);
                }
                respawnIfDead(minecraft);
                if (minecraft.player != null && minecraft.level != null && minecraft.gui.screen() == null) {
                    reportUnstableRegistries(minecraft);
                    wait = SETTLE_TICKS;
                    state = State.PLAYING;
                }
            }
            case PLAYING -> play(minecraft);
            case DONE -> {
            }
        }
    }

    /**
     * A run left the player falling out of the world, or something killed them: back they come at the world's spawn,
     * rather than every step after waiting on the death screen.
     */
    private static void respawnIfDead(Minecraft minecraft) {
        if (minecraft.player != null && minecraft.player.isDeadOrDying()) {
            minecraft.player.respawn();
            if (minecraft.gui.screen() instanceof DeathScreen) {
                minecraft.gui.setScreen(null);
            }
        }
    }

    private static void play(Minecraft minecraft) {
        if (minecraft.gui.screen() instanceof PauseScreen) {
            minecraft.gui.setScreen(null);
        }
        respawnIfDead(minecraft);
        advanceMove(minecraft);
        if (wait > 0) {
            wait--;
            return;
        }
        if (index >= steps.size()) {
            state = State.DONE;
            if (QUIT) {
                Scarlet.LOG.info("Showcase '{}' finished, quitting", SCENE);
                minecraft.stop();
            } else {
                Scarlet.LOG.info("Showcase '{}' finished, handing control to the player", SCENE);
                handOver(minecraft);
            }
            return;
        }
        Step step = steps.get(index++);
        step.action().accept(minecraft);
        wait = step.waitAfter();
    }

    /**
     * Starts a camera move, putting the camera at its start at once.
     */
    private static void startMove(Minecraft minecraft, int ticks, Path path) {
        Move started = new Move(Math.max(1, ticks), path);
        move = started;
        path.place(minecraft, 0.0F, true);
        started.tick = 1;
    }

    /**
     * Moves the camera on along its path. Once through, it stands still where it ended, its last place and this one
     * the same, as anything drawn between the two would shake.
     */
    private static void advanceMove(Minecraft minecraft) {
        Move moving = move;
        if (moving == null) {
            return;
        }
        if (moving.tick > moving.ticks) {
            if (camera != null) {
                camera.setOldPosAndRot();
                camera.yHeadRotO = camera.getYHeadRot();
            }
            move = null;
            return;
        }
        moving.path.place(minecraft, Ease.inOutCubic(moving.tick / (float) moving.ticks), false);
        moving.tick++;
    }

    /**
     * Where a camera move puts the camera, {@code t} of the way along it.
     */
    @FunctionalInterface
    private interface Path {
        void place(Minecraft minecraft, float t, boolean first);
    }

    private static final class Move {
        final int ticks;
        final Path path;
        int tick;

        Move(int ticks, Path path) {
            this.ticks = ticks;
            this.path = path;
        }
    }

    private static void handOver(Minecraft minecraft) {
        minecraft.setCameraEntity(minecraft.player);
        minecraft.options.setCameraType(CameraType.FIRST_PERSON);
        minecraft.options.pauseOnLostFocus = true;
        if (minecraft.gui.hud.isHidden()) {
            minecraft.gui.hud.toggle();
        }
    }

    /**
     * Answers vanilla's experimental-settings warning with "I know what I'm doing", so the scene can go on.
     */
    private static void skipBackupPrompt(BackupConfirmScreen screen) {
        // the screen stays up for a few ticks while loading resumes, and a second press would load the world twice
        if (answeredPrompt == screen) {
            return;
        }
        answeredPrompt = screen;
        String skip = Component.translatable("selectWorld.backupJoinSkipButton").getString();
        for (GuiEventListener child : screen.children()) {
            if (child instanceof Button button && button.getMessage().getString().equals(skip)) {
                Scarlet.LOG.warn("Showcase: the world was flagged as using experimental settings; loading it anyway");
                button.onPress(new KeyEvent(InputConstants.KEY_RETURN, 0, 0));
                return;
            }
        }
    }

    /**
     * Logs whatever makes a world count as experimental, which players would be warned about on every load.
     */
    private static void reportUnstableRegistries(Minecraft minecraft) {
        IntegratedServer server = minecraft.getSingleplayerServer();
        if (server == null) {
            return;
        }
        Scarlet.LOG.info("Showcase: world settings lifecycle {}", server.getWorldData().worldGenSettingsLifecycle());
        server.registryAccess().registries().forEach(entry -> reportUnstable(entry.value()));
    }

    private static <T> void reportUnstable(Registry<T> registry) {
        if (registry.registryLifecycle() == Lifecycle.stable()) {
            return;
        }
        Scarlet.LOG.warn("Showcase: registry {} is {}", registry.key().identifier(), registry.registryLifecycle());
        for (ResourceKey<T> key : registry.registryKeySet()) {
            registry.registrationInfo(key).filter(info -> info.lifecycle() != Lifecycle.stable()).ifPresent(info ->
                    Scarlet.LOG.warn("Showcase:   {} is {} (pack {})", key.identifier(), info.lifecycle(), info.knownPackInfo()));
        }
    }

    private static void openWorld(Minecraft minecraft) {
        if (SERVER != null && !SERVER.isBlank()) {
            ConnectScreen.startConnecting(new TitleScreen(), minecraft, ServerAddress.parseString(SERVER), new ServerData("Showcase", SERVER, ServerData.Type.OTHER),
                    false, null);
            return;
        }
        if (minecraft.getLevelSource().levelExists(WORLD)) {
            minecraft.createWorldOpenFlows().openWorld(WORLD, () -> minecraft.gui.setScreen(new TitleScreen()));
            return;
        }
        if (PLAYED_WORLD) {
            Scarlet.LOG.error("Showcase: there is no world {} in the saves folder to play in", WORLD);
            return;
        }
        LevelSettings settings = new LevelSettings(WORLD, GameType.CREATIVE,
                new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT);
        WorldOptions options = FILM_WORLD ? new WorldOptions(FILM_SEED, "wundagore".equals(SCENE) || "wundagore_guardians".equals(SCENE)
                || "wundagore_guardian_throw".equals(SCENE) || "wundagore_throne_bow".equals(SCENE), false) : WorldOptions.testWorldWithRandomSeed();
        Function<HolderLookup.Provider, WorldDimensions> dimensions = FILM_WORLD ? WorldPresets::createNormalWorldDimensions
                : WorldPresets::createTestWorldDimensions;
        minecraft.createWorldOpenFlows().createFreshLevel(WORLD, settings, options, dimensions, new TitleScreen());
    }

    /**
     * Every era decoration in one era, set down in a row six blocks in front of the player and facing them: the
     * kitchen to the left, the living room in the middle, the wall hangings to the right against the wall behind.
     */
    private static List<String> decorRow(String era) {
        String e = "era=" + era + ",facing=north";
        List<String> c = new ArrayList<>();
        c.add("execute at @a run setblock ~-12 ~ ~6 scarlet:refrigerator[" + e + ",half=lower]");
        c.add("execute at @a run setblock ~-12 ~1 ~6 scarlet:refrigerator[" + e + ",half=upper]");
        c.add("execute at @a run setblock ~-10 ~ ~6 scarlet:stove[" + e + ",lit=true]");
        c.add("execute at @a run setblock ~-8 ~ ~6 minecraft:smooth_quartz");
        c.add("execute at @a run setblock ~-8 ~1 ~6 scarlet:toaster[" + e + "]");
        c.add("execute at @a run setblock ~-6 ~ ~6 scarlet:television[" + e + ",lit=true]");
        c.add("execute at @a run setblock ~-4 ~ ~6 scarlet:couch[" + e + ",part=left]");
        c.add("execute at @a run setblock ~-3 ~ ~6 scarlet:couch[" + e + ",part=middle]");
        c.add("execute at @a run setblock ~-2 ~ ~6 scarlet:couch[" + e + ",part=right]");
        c.add("execute at @a run setblock ~0 ~ ~6 scarlet:armchair[" + e + "]");
        c.add("execute at @a run setblock ~2 ~ ~6 scarlet:lamp[" + e + ",lit=true]");
        c.add("execute at @a run setblock ~4 ~ ~6 scarlet:radio[" + e + ",lit=true]");
        c.add("execute at @a run setblock ~6 ~ ~6 minecraft:oak_slab[type=top]");
        c.add("execute at @a run setblock ~6 ~1 ~6 scarlet:telephone[" + e + "]");
        c.add("execute at @a run setblock ~8 ~1 ~6 scarlet:wall_clock[" + e + "]");
        c.add("execute at @a run setblock ~10 ~1 ~6 scarlet:picture_frame[" + e + "]");
        c.add("execute at @a run setblock ~12 ~1 ~6 scarlet:poster[" + e + "]");
        return c;
    }

    /**
     * The steps of a scene, or of several one after another, given as {@code a,b,c}.
     */
    private static List<Step> scene(String name) {
        if (name.contains(",")) {
            List<Step> steps = new ArrayList<>();
            for (String part : name.split(",")) {
                steps.addAll(scene(part.strip()));
            }
            return steps;
        }
        Scene s = new Scene();
        // a scene before this one may have left the view on its free camera, from where the player's turns never
        // reach the server
        s.then(minecraft -> {
            if (minecraft.player != null) {
                minecraft.setCameraEntity(minecraft.player);
            }
            subject = null;
            move = null;
            overlaysOnly = false;
            lookAhead = 0.0;
        }, 0);
        s.command("time set noon").command("weather clear").camera(CameraType.THIRD_PERSON_FRONT).hideHud(true);
        switch (name) {
            case "morgue_workshop" -> s.serverCheck(MorgueWorkshop::setup).until(MorgueWorkshop::deliveryVisible,400)
                    .serverCheck(MorgueWorkshop::inspect).camera(CameraType.THIRD_PERSON_FRONT).settle()
                    .shot("morgue_gown",8).camera(CameraType.FIRST_PERSON)
                    .serverCheck(MorgueWorkshop::faceCabinet).settle().shot("morgue_cabinet",8)
                    .serverCheck(MorgueWorkshop::finish);
            case "witches_road_earth_migration" -> s.serverCheck(WitchesRoadShowcase::loadDivinationLoft).film(32)
                    .serverCheck(WitchesRoadShowcase::checkMigratedEarth).walk(true)
                    .until(mc->mc.level!=null && mc.level.dimension()!=WiccanMagic.ROAD,240).walk(false)
                    .serverCheck(WitchesRoadShowcase::checkEarthHome);
            case "witches_road_earth", "witches_road_earth_coven", "witches_road_earth_departures" -> {
                boolean mirrors=name.endsWith("_coven");
                boolean departures=name.endsWith("_departures");
                s.serverCheck(MorgueWorkshop::checkCatalog).camera(CameraType.FIRST_PERSON)
                    .serverCheck(WitchesRoadShowcase::loadDivinationLoft).film(24)
                    .serverCheck(WitchesRoadShowcase::reachEarthLanterns).film(170)
                    .serverCheck(WitchesRoadShowcase::crossShoeLine).film(55)
                    .serverCheck(WitchesRoadShowcase::inspectMorgue).settle().shot("earth_morgue",8)
                    .serverCheck(p->WitchesRoadShowcase.wakeEarth(p,mirrors,departures));
                if(mirrors) s.film(36).serverCheck(WitchesRoadShowcase::inspectReflections)
                    .serverCheck(p->WitchesRoadShowcase.solveEarth(p,true));
                else s.sneak(true).film(100).sneak(false);
                if(departures) s.serverCheck(p->WitchesRoadShowcase.tryEarthDeparture(p,true));
                s.serverCheck(WitchesRoadShowcase::plantEarth).film(47).shot("earth_dandelion",8)
                    .film(120).serverCheck(WitchesRoadShowcase::leaveEarth)
                    .walk(true).until(mc->mc.level!=null && mc.level.dimension()!=WiccanMagic.ROAD,240).walk(false)
                    .serverCheck(WitchesRoadShowcase::checkEarthHome);
            }
            case "witches_road_castle_wardrobe" -> s.camera(CameraType.FIRST_PERSON)
                    .serverCheck(WitchesRoadShowcase::craftStorybookCostumes).camera(CameraType.THIRD_PERSON_FRONT)
                    .film(85).settle().shot("crafted_queen_overworld",8).camera(CameraType.FIRST_PERSON)
                    .serverCheck(WitchesRoadShowcase::loadDivinationLoft).film(30)
                    .serverCheck(WitchesRoadShowcase::prepareCastleCoven).film(12)
                    .serverCheck(WitchesRoadShowcase::enterWithCastleCoven).settle()
                    .serverCheck(WitchesRoadShowcase::checkCastleCoven).shot("castle_costumes",8)
                    .serverCheck(WitchesRoadShowcase::standWithCastleCoven).camera(CameraType.THIRD_PERSON_FRONT).settle().shot("castle_maleficent",8)
                    .serverCheck(WitchesRoadShowcase::enterForReading)
                    .serverCheck(WitchesRoadShowcase::wrongTarot).film(52).serverCheck(WitchesRoadShowcase::solveTarot)
                    .serverCheck(WitchesRoadShowcase::leaveCastleCoven).film(12).serverCheck(WitchesRoadShowcase::checkCastleExit);
            case "witches_road_long_valley" -> s.camera(CameraType.FIRST_PERSON)
                    .serverCheck(WitchesRoadShowcase::loadDivinationLoft).film(40)
                    .serverCheck(WitchesRoadShowcase::lookDownGoldRoad).settle().shot("lilia_woodland_exit",10)
                    .serverCheck(WitchesRoadShowcase::longValley).settle().shot("lilia_long_road",10)
                    .serverCheck(WitchesRoadShowcase::castleApproach).settle().shot("lilia_castle_hill",10)
                    .serverCheck(WitchesRoadShowcase::castleInterior).settle()
                    .serverCheck(WitchesRoadShowcase::wrongTarot).film(52).serverCheck(WitchesRoadShowcase::solveTarot);
            case "witches_road_cabin_exit" -> s.camera(CameraType.FIRST_PERSON)
                    .serverCheck(WitchesRoadShowcase::loadDivinationLoft).film(25)
                    .serverCheck(WitchesRoadShowcase::replayCabin).film(95).serverCheck(WitchesRoadShowcase::trueContact)
                    .film(65).serverCheck(WitchesRoadShowcase::resumeSeance).film(70).serverCheck(WitchesRoadShowcase::resumeSeance)
                    .film(75).serverCheck(WitchesRoadShowcase::revealMother).serverCheck(WitchesRoadShowcase::callAlice)
                    .serverCheck(WitchesRoadShowcase::readFloor).film(150).serverCheck(WitchesRoadShowcase::closeSeance)
                    .film(32).serverCheck(WitchesRoadShowcase::beginDescent).settle().shot("cabin_loft_exit",5)
                    .walk(true).film(45).walk(false).serverCheck(WitchesRoadShowcase::checkDescent)
                    .serverCheck(WitchesRoadShowcase::standOnGoldTrail).film(60).serverCheck(WitchesRoadShowcase::checkGoldTrail)
                    .settle().shot("cabin_castle_approach",6);
            case "witches_road_mire_billy" -> s.camera(CameraType.FIRST_PERSON)
                    .serverCheck(WitchesRoadShowcase::loadDivinationLoft).film(35)
                    .serverCheck(WitchesRoadShowcase::enterMireAsBilly).film(85)
                    .serverCheck(WitchesRoadShowcase::checkMireAsBilly);
            case "witches_road_mire" -> s.camera(CameraType.FIRST_PERSON)
                    .serverCheck(WitchesRoadShowcase::loadDivinationLoft).film(35)
                    .serverCheck(WitchesRoadShowcase::enterMire).film(85)
                    .serverCheck(WitchesRoadShowcase::checkMire).settle().shot("mire_tunnel",8)
                    .serverCheck(WitchesRoadShowcase::castleApproach);
            case "witches_road_divination" -> s.camera(CameraType.FIRST_PERSON)
                    .serverCheck(WitchesRoadShowcase::loadDivinationLoft).film(24)
                    .serverCheck(WitchesRoadShowcase::castleApproach).settle().shot("divination_castle",10)
                    .serverCheck(WitchesRoadShowcase::castleInterior).settle().shot("divination_chamber",10)
                    .serverCheck(WitchesRoadShowcase::wrongTarot).film(52).serverCheck(WitchesRoadShowcase::solveTarot)
                    .shot("divination_reading",4);
            case "spell_orbs" -> {
                s.command("gamemode creative @p").land().serverCheck(p -> {
                    var floor = p.blockPosition().atY(64);
                    for (var pos : BlockPos.betweenClosed(floor.offset(-10, 0, -5), floor.offset(12, 0, 23)))
                        p.level().setBlockAndUpdate(pos, Blocks.GRASS_BLOCK.defaultBlockState());
                    for (var pos : BlockPos.betweenClosed(floor.offset(-4, 1, 18), floor.offset(4, 5, 18)))
                        p.level().setBlockAndUpdate(pos, Blocks.STONE_BRICKS.defaultBlockState());
                    p.teleportTo(p.level(), floor.getX() + 0.5, 65, floor.getZ() + 0.5, java.util.Set.of(), 0, 0, false);
                }).then(mc -> {}, 40).anchor()
                        .command("item replace entity @p weapon.mainhand with air");
                var spells = List.of(Spell.CHAOS_BOLT, Spell.STARFIRE, Spell.VIOLET_BLAST, Spell.GRAVE_LIGHT);
                var heads = List.of("scarlet:witch_tiara", "scarlet:wiccan_crown", "air", "air");
                var hands = List.of("air", "air", "scarlet:agatha_brooch", "scarlet:vidal_flower");
                for (int i = 0; i < spells.size(); i++) {
                    Spell spell = spells.get(i);
                    s.command("item replace entity @p armor.head with " + heads.get(i))
                            .command("item replace entity @p weapon.offhand with " + hands.get(i))
                            .playerCamera().face(0, 0).hideHud(false).wheel(true).wheelCursor(0, -42)
                            .shot("orb_wheel_" + spell.id(), 8).wheel(false)
                            .serverCheck(p -> {
                                if (Magic.state(p).selectedSpell() != spell) throw new IllegalStateException("Wheel slot one: " + spell);
                            })
                            .hideHud(true).view(8, 2.4, 5, 0, 1.35, 5)
                            .then(mc -> com.yashjit.scarlet.client.magic.CastInput.tryCast(mc), 0)
                            .shot("orb_flight_" + spell.id(), 4)
                            .view(6, 2.2, 12, 0, 1.5, 18).shot("orb_impact_" + spell.id(), 3)
                            .serverCheck(p -> {
                                long ready = Magic.state(p).readyAt(spell);
                                if (ready < p.level().getGameTime() - 25) throw new IllegalStateException("Missing cast: " + spell);
                            })
                            .then(mc -> {}, 48);
                }
            }
            case "siphon_audio" -> {
                var voices = new java.util.HashSet<net.minecraft.client.resources.sounds.SoundInstance>();
                net.minecraft.client.sounds.SoundEventListener hear = (sound, event, range) -> {
                    if (sound.getIdentifier().equals(Scarlet.id("agatha.siphon_stereo")) ||
                            sound.getIdentifier().equals(Scarlet.id("agatha.siphon"))) voices.add(sound);
                };
                s.command("gamemode creative @p").command("difficulty normal").land().elsewhere().levelGround(8,8,8,8)
                        .command("item replace entity @p armor.head with air")
                        .then(mc -> mc.getSoundManager().addListener(hear),0)
                        .serverCheck(SalemShowcase::siphon).then(mc -> {},12).then(mc -> {
                            if (voices.size() != 1 || !mc.getSoundManager().isActive(voices.iterator().next()))
                                throw new IllegalStateException("Expected one active drain sound for the seven attackers");
                            var voice = voices.iterator().next();
                            if (voice.isLooping() || voice.getPitch() != 1F || !voice.getIdentifier().equals(Scarlet.id("agatha.siphon_stereo")))
                                throw new IllegalStateException("Expected the caster's original stereo recording at normal speed");
                        },0)
                        .serverCheck(p -> Magic.handleCast(p,false,Spell.SIPHON.ordinal())).then(mc -> {},6)
                        .then(mc -> {
                            var voice = voices.iterator().next();
                            if (!mc.getSoundManager().isActive(voice) || voice.getVolume() <= 0.1F || voice.getVolume() >= 0.85F)
                                throw new IllegalStateException("Expected the siphon to be fading audibly after release");
                        },22)
                        .then(mc -> {
                            mc.getSoundManager().removeListener(hear);
                            if (voices.stream().anyMatch(mc.getSoundManager()::isActive))
                                throw new IllegalStateException("Siphon still audible after release");
                            Scarlet.LOG.info("Verified one original recording for group siphon and silence after release");
                        },0);
            }
            case "wundagore_throne_bow" -> s.camera(CameraType.FIRST_PERSON).command("gamemode spectator @p")
                    .serverCheck(WundagoreShowcase::locate).serverCheck(WundagoreShowcase::takeThrone)
                    .command("gamemode creative @p").command("item replace entity @p armor.head with air")
                    .settle().serverCheck(p -> WundagoreShowcase.checkBow(p, false))
                    .serverCheck(WundagoreShowcase::leaveThrone).command("item replace entity @p armor.head with scarlet:witch_tiara")
                    .ensureUnsuited().suitUp().film(50).serverCheck(p -> WundagoreShowcase.checkBow(p, false))
                    .serverCheck(WundagoreShowcase::takeThrone).look(15, 0, 3, -0.3)
                    .film(35).serverCheck(p -> WundagoreShowcase.checkBow(p, true)).shot("wundagore_throne_bow", 2)
                    .command("item replace entity @p armor.head with air").film(24).serverCheck(p -> WundagoreShowcase.checkBow(p, false))
                    .command("item replace entity @p armor.head with scarlet:witch_tiara").film(30).serverCheck(p -> WundagoreShowcase.checkBow(p, true))
                    .serverCheck(WundagoreShowcase::leaveThrone).film(24).serverCheck(p -> WundagoreShowcase.checkBow(p, false));
            case "wundagore_guardians", "wundagore_guardian_throw" -> {
                s.camera(CameraType.FIRST_PERSON).command("gamemode spectator @p")
                    .command("difficulty normal").serverCheck(WundagoreShowcase::locate)
                    .serverCheck(WundagoreShowcase::guardView).settle()
                    .serverCheck(WundagoreShowcase::poseGuards).then(mc -> {}, 12).shot("wundagore_guardian", 8)
                    .command("item replace entity @p armor.head with air")
                    .command("effect give @p resistance 40 2 true")
                    .serverCheck(WundagoreShowcase::intrude).then(mc -> {}, 46)
                    .serverCheck(WundagoreShowcase::recognition).then(mc -> {}, 110)
                    .serverCheck(WundagoreShowcase::verifyWatch);
                if (name.equals("wundagore_guardian_throw")) s.roll("wundagore_guardian_throw");
                s.serverCheck(WundagoreShowcase::rangedIntruder)
                    .shot("wundagore_guardian_charge", 11).shot("wundagore_guardian_release", 4)
                    .film(21).serverCheck(WundagoreShowcase::verifyChaosHit)
                    .film(24).serverCheck(WundagoreShowcase::verifyChaosImmunity);
                if (name.equals("wundagore_guardian_throw")) s.cut();
            }
            case "hex_costumes" -> {
                s.command("gamemode creative @p").command("difficulty normal").land().dispelHexes().elsewhere()
                        .levelGround(8,8,8,8).face(0,0).anchor()
                        .command("execute at @p run fill ~-8 ~ ~-8 ~8 ~3 ~8 air replace short_grass")
                        .command("execute at @p run fill ~-8 ~ ~-8 ~8 ~3 ~8 air replace tall_grass")
                        .command("item replace entity @p armor.head with scarlet:witch_tiara")
                        .command("execute as @p run scarlet hex build nothing")
                        .serverCheck(p -> Hexes.cast(p, p.level().getGameTime()))
                        .command("execute at @p run summon scarlet:salem_owl ~1.4 ~ ~ {Rotation:[0f,0f],NoAI:1b,PersistenceRequired:1b}")
                        .command("item replace entity @p weapon.offhand with air")
                        .command("item replace entity @p weapon.mainhand with air")
                        .command("item replace entity @p inventory.0 with scarlet:speed_suit").then(mc -> {},100);
                for (var era : com.yashjit.scarlet.hex.Era.values()) {
                    String period = era.getSerializedName();
                    // The single model also hosts the Hex. Restore its caster's crown between sittings.
                    s.command("item replace entity @p armor.head with scarlet:witch_tiara")
                            .command("execute as @p run scarlet hex era " + period).then(mc -> {},40)
                            .command("item replace entity @p armor.head with scarlet:wiccan_crown")
                            .serverCheck(p -> com.yashjit.scarlet.player.SuitUp.setSuited(p,true))
                            .then(mc -> {},40).then(mc -> {
                                if (com.yashjit.scarlet.client.hex.Outfits.wornEra(mc.player,1) != era)
                                    throw new IllegalStateException("Expected wardrobe " + era);
                            },0).view(-0.4,1.2,3.5,0.7,1.05,0).shot("billy_hex_" + period,4)
                            .command("item replace entity @p armor.head with scarlet:speed_goggles")
                            .serverCheck(p -> Services.PLAYER_DATA.set(p,Services.PLAYER_DATA.get(p)
                                    .withGoggles(true,true,p.level().getGameTime())))
                            .then(mc -> {},18).then(mc -> {
                                if (!com.yashjit.scarlet.client.costume.SpeedLook.dressed(mc.player))
                                    throw new IllegalStateException("Expected Tommy's suit");
                            },0).shot("tommy_hex_" + period,4);
                }
                s.command("execute at @p run tp @p ~128 ~ ~").then(mc -> {},35).then(mc -> {
                    if (com.yashjit.scarlet.client.hex.Outfits.wornEra(mc.player,1) != null)
                        throw new IllegalStateException("Expected regular clothes outside the Hex");
                },0);
            }
            case "wundagore" -> s.camera(CameraType.FIRST_PERSON).command("gamemode spectator @p")
                    .then(mc -> mc.options.cloudStatus().set(net.minecraft.client.CloudStatus.OFF), 2)
                    .serverCheck(WundagoreShowcase::locate).settle().shot("wundagore_summit", 5)
                    .serverCheck(WundagoreShowcase::inspectExterior).then(mc -> {}, 40).shot("wundagore_rear", 5)
                    .serverCheck(WundagoreShowcase::mountainRange).settle().shot("wundagore_range", 5)
                    .serverCheck(WundagoreShowcase::throne).shot("wundagore_throne", 20)
                    .serverCheck(WundagoreShowcase::tomb).shot("wundagore_tomb", 20)
                    .command("gamemode creative @p").command("item replace entity @p armor.head with scarlet:witch_tiara")
                    .then(mc -> {}, 22).serverCheck(WundagoreShowcase::leave)
                    .until(mc -> mc.player != null && mc.player.onGround() && mc.player.getX() < 2 && mc.player.getX() > -2, 400)
                    .then(mc -> {}, 10).serverCheck(WundagoreShowcase::verify);
            case "vision_fx" -> {
                s.command("gamemode survival @p").command("difficulty peaceful").land().levelGround(9, 9, 6, 13)
                        .command("item replace entity @p armor.head with air").command("item replace entity @p weapon.mainhand with air")
                        .command("item replace entity @p weapon.offhand with air").face(0, 0).anchor().hideHud(true)
                        .command("execute at @p run fill ~-1 ~ ~7 ~1 ~3 ~7 minecraft:stone_bricks")
                        .command("execute at @p run fill ~-4 ~ ~-3 ~4 ~2 ~6 minecraft:air replace minecraft:short_grass")
                        .serverCheck(p -> VisualChecks.craftVision(p, VisionForm.MIND))
                        .view(6.4, 2.0, 3.9, 0, 1.3, 3.0).then(mc -> {}, 12)
                        .serverCheck(p -> VisionPowerChecks.cast(p, com.yashjit.scarlet.player.VisionPower.BEAM))
                        .shot("vision_fx_beam", 0).then(mc -> {}, 30)
                        .playerCamera().camera(CameraType.FIRST_PERSON).hideHud(false)
                        .then(mc -> mc.gui.hud.getChat().clearMessages(false), 2)
                        .serverCheck(p -> VisionPowerChecks.cast(p, com.yashjit.scarlet.player.VisionPower.BEAM))
                        .shot("vision_fx_first_person", 0).then(mc -> {}, 30)
                        .serverCheck(p -> VisualChecks.craftVision(p, VisionForm.WHITE))
                        .serverCheck(p -> VisionPowerChecks.cast(p, com.yashjit.scarlet.player.VisionPower.BEAM))
                        .shot("vision_fx_white_beam", 0).then(mc -> {}, 30)
                        .serverCheck(p -> VisualChecks.craftVision(p, VisionForm.QUEST))
                        .serverCheck(p -> VisionPowerChecks.cast(p, com.yashjit.scarlet.player.VisionPower.BEAM))
                        .shot("vision_fx_quest_beam", 0).then(mc -> {}, 30)
                        .command("execute at @p run setblock ~ ~1 ~1 minecraft:stone_bricks")
                        .serverCheck(p -> VisionPowerChecks.cast(p, com.yashjit.scarlet.player.VisionPower.BEAM))
                        .shot("vision_fx_close_beam", 0).then(mc -> {}, 30)
                        .command("execute at @p run setblock ~ ~1 ~1 minecraft:air")
                        .face(0, -89).serverCheck(p -> VisionPowerChecks.cast(p, com.yashjit.scarlet.player.VisionPower.BEAM))
                        .shot("vision_fx_sky_beam", 0).then(mc -> {}, 30)
                        .face(0, 0).hideHud(true).view(6.4, 2.0, 3.9, 0, 1.3, 3.0)
                        .serverCheck(p -> VisualChecks.craftVision(p, VisionForm.WHITE))
                        .serverCheck(p -> VisionPowerChecks.cast(p, com.yashjit.scarlet.player.VisionPower.BLAST))
                        .shot("vision_fx_blast", 0).shot("vision_fx_impact", 0)
                        .playerCamera().camera(CameraType.FIRST_PERSON).hideHud(false).then(mc -> {}, 20)
                        .serverCheck(p -> VisionPowerChecks.cast(p, com.yashjit.scarlet.player.VisionPower.BLAST))
                        .shot("vision_fx_white_palm", 0).hideHud(true).view(6.4, 2.0, 3.9, 0, 1.3, 3.0)
                        .serverCheck(p -> VisualChecks.craftVision(p, VisionForm.QUEST))
                        .serverCheck(p -> VisionPowerChecks.cast(p, com.yashjit.scarlet.player.VisionPower.GUARD))
                        .shot("vision_fx_guard", 1).then(mc -> {}, 60)
                        .look(3.5, 23, 3, 1.03)
                        .suitUp()
                        .shot("vision_fx_form", 0).then(mc -> {}, 14)
                        .serverCheck(VisionPowerChecks::toggleFlight)
                        .shot("vision_fx_lift", 1).then(mc -> {}, 12)
                        .serverCheck(VisionPowerChecks::toggleFlight)
                        .shot("vision_fx_land", 0);
            }
            case "vision_body_fx" -> {
                s.command("gamemode survival @p").command("difficulty peaceful").command("time set noon")
                        .land().levelGround(8, 8, 6, 12).face(0,0).anchor()
                        .command("execute at @p run fill ~-5 ~ ~-3 ~5 ~4 ~7 minecraft:air")
                        .command("execute at @p run fill ~-1 ~ ~2 ~1 ~2 ~2 minecraft:stone_bricks")
                        .command("item replace entity @p armor.head with air").command("item replace entity @p weapon.mainhand with air")
                        .command("item replace entity @p weapon.offhand with air")
                        .serverCheck(p -> VisualChecks.craftVision(p, VisionForm.MIND)).hideHud(true)
                        .view(4.3,1.65,1.5,0,0.9,1.5).then(mc -> {}, 12)
                        .serverCheck(p -> VisionPowerChecks.cast(p, com.yashjit.scarlet.player.VisionPower.GUARD))
                        .shot("vision_body_guard", 4).shot("vision_body_guard_late", 12).then(mc -> {}, 60)
                        .command("execute at @p run fill ~-2 ~ ~-3 ~2 ~3 ~-1 minecraft:air")
                        .serverCheck(p -> VisualChecks.craftVision(p, VisionForm.WHITE)).look(2.8, 30, 9, 1.05)
                        .suitUp()
                        .shot("vision_body_human", 2).shot("vision_body_human_late", 3).then(mc -> {}, 20)
                        .suitUp()
                        .shot("vision_body_synthetic", 3).then(mc -> {}, 20)
                        .serverCheck(VisionPowerChecks::bodyTarget).look(5.5, 85, 4, 1.15).then(mc -> {}, 18)
                        .serverCheck(VisionPowerChecks::bodyPunch).shot("vision_body_strength", 0).then(mc -> {}, 12)
                        .serverCheck(VisionPowerChecks::removeTarget)
                        .serverCheck(p -> VisualChecks.craftVision(p, VisionForm.QUEST)).look(2.8, 30, 9, 1.05)
                        .serverCheck(p -> { p.getFoodData().setFoodLevel(8); p.setHealth(8); })
                        .until(mc -> com.yashjit.scarlet.client.fx.VisionFx.visiblePulse(mc.player,
                                com.yashjit.scarlet.network.VisionPulsePayload.Kind.REPAIR), 48)
                        .shot("vision_body_repair", 3).then(mc -> {}, 18)
                        .command("execute at @p run tp @p ~ ~6 ~")
                        .serverCheck(VisionPowerChecks::toggleFlight)
                        .look(3.2, 30, 4, 0.75).shot("vision_body_lift", 0)
                        .until(mc -> mc.player.getAbilities().flying && com.yashjit.scarlet.client.fx.VisionFx.visiblePulse(mc.player,
                                com.yashjit.scarlet.network.VisionPulsePayload.Kind.HOVER), 32)
                        .shot("vision_body_hover", 4)
                        .serverCheck(VisionPowerChecks::toggleFlight)
                        .shot("vision_body_release", 1)
                        .playerCamera().camera(CameraType.FIRST_PERSON).hideHud(false)
                        .command("time set midnight").then(mc -> mc.gui.hud.getChat().clearMessages(false), 35)
                        .shot("vision_body_optics", 1).command("time set noon");
            }
            case "mindspace_storm" -> {
                s.command("gamemode survival @p").land().playerCamera().camera(CameraType.FIRST_PERSON).hideHud(true)
                        .serverCheck(p -> VisualChecks.craftVision(p,VisionForm.MIND))
                        .serverCheck(MindspaceChecks::enterStormTower)
                        .until(mc -> mc.level.dimension()==com.yashjit.scarlet.player.Mindspace.LEVEL && !MindspacePassage.active(),1800)
                        .serverCheck(p -> {
                            com.yashjit.scarlet.player.Mindspace.act(p,com.yashjit.scarlet.player.Mindspace.Action.CREATIVE);
                            MindspaceChecks.markTower(p);
                            MindspaceChecks.castPortrait(p,StarkAI.Identity.JARVIS);
                        }).settle().shot("mindspace_storm_before",2)
                        .serverCheck(p -> MindspaceChecks.strikePhysicalBody(p,false))
                        .until(mc -> com.yashjit.scarlet.client.fx.MindspaceStorm.strength()>0,60).shot("mindspace_storm_hit",2)
                        .until(mc -> com.yashjit.scarlet.client.fx.MindspaceStorm.strength()==0,180)
                        .serverCheck(p -> MindspaceChecks.endPortrait(p,StarkAI.Identity.JARVIS))
                        .serverCheck(p -> {
                            p.getAbilities().flying=true;
                            p.onUpdateAbilities();
                            MindspaceChecks.viewRoom(p,-44,100,46,7,89,0);
                        }).settle().shot("mindspace_sky_calm",3)
                        .serverCheck(p -> MindspaceChecks.strikePhysicalBody(p,false))
                        .until(mc -> com.yashjit.scarlet.client.fx.MindspaceStorm.strength()>0,60)
                        .shot("mindspace_sky_signal",12)
                        .until(mc -> com.yashjit.scarlet.client.fx.MindspaceStorm.strength()==0,180)
                        .serverCheck(p -> MindspaceChecks.strikePhysicalBody(p,true))
                        .until(mc -> mc.player.isAlive() && mc.level.dimension()!=com.yashjit.scarlet.player.Mindspace.LEVEL && mc.gui.screen()==null,360)
                        .serverCheck(p -> VisualChecks.craftVision(p,VisionForm.WHITE))
                        .serverCheck(p -> com.yashjit.scarlet.player.Mindspace.act(p,com.yashjit.scarlet.player.Mindspace.Action.TOWER))
                        .until(mc -> mc.level.dimension()==com.yashjit.scarlet.player.Mindspace.LEVEL && !MindspacePassage.active(),1800)
                        .serverCheck(MindspaceChecks::verifyTowerAfterDeath);
            }
            case "mindspace_boundary" -> {
                s.command("gamemode survival @p").land().playerCamera()
                        .serverCheck(p -> VisualChecks.craftVision(p,VisionForm.MIND))
                        .serverCheck(MindspaceChecks::enterTower)
                        .until(mc -> mc.level.dimension()==com.yashjit.scarlet.player.Mindspace.LEVEL && !MindspacePassage.active(),1800)
                        .serverCheck(MindspaceChecks::towerReady)
                        .serverCheck(MindspaceChecks::blank).settle()
                        .serverCheck(MindspaceChecks::testBoundary)
                        .serverCheck(MindspaceChecks::roundTrip);
            }
            case "mindspace_wall" -> {
                s.playerCamera().camera(CameraType.FIRST_PERSON).hideHud(true)
                        .serverCheck(p -> VisualChecks.craftVision(p,VisionForm.MIND))
                        .then(mc -> MindspaceChecks.timing("perimeter study"),0)
                        .serverCheck(p -> com.yashjit.scarlet.player.Mindspace.act(p,com.yashjit.scarlet.player.Mindspace.Action.TOWER))
                        .until(mc -> mc.level.dimension()==com.yashjit.scarlet.player.Mindspace.LEVEL && !MindspacePassage.active(),1800)
                        .then(MindspaceChecks::arrived,0).serverCheck(p -> {
                            com.yashjit.scarlet.player.Mindspace.act(p,com.yashjit.scarlet.player.Mindspace.Action.CREATIVE);
                            p.getAbilities().flying=true;
                            p.onUpdateAbilities();
                            MindspaceChecks.viewRoom(p,-44,100,46,7,84,0);
                        }).settle().shot("mindspace_wall_tower",10)
                        .serverCheck(p -> MindspaceChecks.viewRoom(p,60,82,32,59,86,82)).settle();
                for (int i=0;i<20;i++) s.shot("mindspace_wall_detail_"+i,0);
                s.serverCheck(p -> com.yashjit.scarlet.player.Mindspace.act(p,com.yashjit.scarlet.player.Mindspace.Action.RETURN));
            }
            case "mindspace_household" -> {
                s.playerCamera().camera(CameraType.FIRST_PERSON).hideHud(true)
                        .serverCheck(p -> VisualChecks.craftVision(p,VisionForm.MIND))
                        .serverCheck(p -> com.yashjit.scarlet.player.Mindspace.act(p,com.yashjit.scarlet.player.Mindspace.Action.TOWER))
                        .until(mc -> mc.level.dimension()==com.yashjit.scarlet.player.Mindspace.LEVEL && !MindspacePassage.active(),1800)
                        .serverCheck(p -> MindspaceChecks.viewRoom(p,2.5,68,10,2.5,69,7)).settle()
                        .serverCheck(MindspaceChecks::castCheck).then(mc -> {},6).serverCheck(MindspaceChecks::loftCheck);
                for (var id : com.yashjit.scarlet.entity.StarkAI.Identity.values()) {
                    s.serverCheck(p -> MindspaceChecks.castPortrait(p,id)).shot("mindspace_cast_"+id.id,22)
                            .serverCheck(p -> MindspaceChecks.endPortrait(p,id));
                }
                s.serverCheck(p -> MindspaceChecks.viewRoom(p,-4.7,98,.4,-5.5,99,-4.5)).shot("mindspace_loft_lock",12)
                        .serverCheck(p -> com.yashjit.scarlet.player.Mindspace.act(p,com.yashjit.scarlet.player.Mindspace.Action.BLANK))
                        .settle().serverCheck(MindspaceChecks::emptyHousehold)
                        .serverCheck(p -> com.yashjit.scarlet.player.Mindspace.act(p,com.yashjit.scarlet.player.Mindspace.Action.TOWER))
                        .serverCheck(p -> MindspaceChecks.viewRoom(p,2.5,68,10,2.5,69,7)).settle()
                        .serverCheck(MindspaceChecks::castCheck).then(mc -> {},6).serverCheck(MindspaceChecks::loftCheck)
                        .serverCheck(p -> {
                            com.yashjit.scarlet.player.Mindspace.act(p,com.yashjit.scarlet.player.Mindspace.Action.RETURN);
                            Scarlet.LOG.info("Mindspace household, loft and repeat visit passed");
                        });
            }
            case "mindspace_furniture_saved" -> {
                s.playerCamera().camera(CameraType.FIRST_PERSON).hideHud(true)
                        .serverCheck(p -> VisualChecks.craftVision(p,VisionForm.MIND))
                        .serverCheck(p -> com.yashjit.scarlet.player.Mindspace.act(p,com.yashjit.scarlet.player.Mindspace.Action.TOWER))
                        .until(mc -> mc.level.dimension()==com.yashjit.scarlet.player.Mindspace.LEVEL && !MindspacePassage.active(),1200)
                        .serverCheck(p -> MindspaceChecks.viewRoom(p,-10,68,-11,-15.6,71.6,-16))
                        .settle().serverCheck(MindspaceChecks::fixtures).shot("mindspace_engine",8)
                        .serverCheck(p -> MindspaceChecks.viewRoom(p,-16,68,8,-11.8,68.8,2.5))
                        .shot("mindspace_parlour",12)
                        .serverCheck(p -> MindspaceChecks.viewRoom(p,-3.4,68,9,-3,71,2))
                        .shot("mindspace_banister",12);
            }
            case "mindspace" -> {
                s.command("gamemode survival @p").land().face(0,0).command("time set noon")
                        .playerCamera().camera(CameraType.FIRST_PERSON).hideHud(false)
                        .command("item replace entity @p armor.head with air")
                        .serverCheck(p -> VisualChecks.craftVision(p,VisionForm.MIND))
                        .serverCheck(MindspaceChecks::enterTower)
                        .until(mc -> MindspacePassage.elapsed() > 0.55, 180)
                        .then(MindspaceChecks::portrait, 0).shot("mindspace_depart",0)
                        .until(mc -> MindspacePassage.elapsed() > 2.27, 100).shot("mindspace_socket",0)
                        .until(mc -> MindspacePassage.elapsed() > 3.9, 180).shot("mindspace_transit",0)
                        .until(mc -> MindspacePassage.revealTime() > 0.79,1600).shot("mindspace_reveal",0)
                        .until(mc -> !MindspacePassage.active(),180)
                        .then(MindspaceChecks::arrived,0)
                        .serverCheck(MindspaceChecks::towerReady)
                        .playerCamera().camera(CameraType.FIRST_PERSON).hideHud(true).settle()
                        .shot("mindspace_tower",10)
                        .then(mc -> com.yashjit.scarlet.client.magic.MindspaceScreen.open(mc),5).shot("mindspace_control",1)
                        .then(mc -> mc.gui.setScreen(null),2).serverCheck(MindspaceChecks::towerFloor).settle().shot("mindspace_floor",5)
                        .serverCheck(MindspaceChecks::callLift).until(mc -> MindspaceChecks.docked(mc,2),300)
                        .face(180,0).shot("mindspace_lift_landing",3)
                        .serverCheck(MindspaceChecks::board).settle().shot("mindspace_cabin",2)
                        .serverCheck(MindspaceChecks::selectLobby).film(60).serverCheck(MindspaceChecks::clearDoor)
                        .until(MindspaceChecks::riding,180).serverCheck(MindspaceChecks::checkRide)
                        .shot("mindspace_lift_travel",0)
                        .until(mc -> MindspaceChecks.docked(mc,0),200).serverCheck(MindspaceChecks::furniture)
                        .until(mc -> MindspaceChecks.docked(mc,1),200).serverCheck(MindspaceChecks::queuedArrival)
                        .serverCheck(p -> com.yashjit.scarlet.player.Mindspace.act(p,com.yashjit.scarlet.player.Mindspace.Action.CREATIVE))
                        .serverCheck(MindspaceChecks::fixtures)
                        .serverCheck(p -> MindspaceChecks.viewRoom(p,-10,68,-11,-15.6,71.6,-16))
                        .shot("mindspace_engine",12)
                        .serverCheck(p -> MindspaceChecks.viewRoom(p,-16,68,8,-11.8,68.8,2.5))
                        .shot("mindspace_parlour",12)
                        .serverCheck(p -> MindspaceChecks.viewRoom(p,-3.4,68,9,-3,71,2))
                        .shot("mindspace_banister",12)
                        .serverCheck(MindspaceChecks::blank).settle().shot("mindspace_blank",4)
                        .serverCheck(MindspaceChecks::roundTrip)
                        .until(mc -> mc.level.dimension() != com.yashjit.scarlet.player.Mindspace.LEVEL && mc.gui.screen()==null,300)
                        .serverCheck(p -> VisualChecks.craftVision(p,VisionForm.QUEST)).face(0,0)
                        .then(mc -> MindspaceChecks.timing("saved blank"),0)
                        .then(mc -> Services.NETWORK.sendToServer(new com.yashjit.scarlet.network.MindspacePayload(
                                com.yashjit.scarlet.player.Mindspace.Action.BLANK)),0)
                        .until(mc -> MindspacePassage.elapsed() > 2.36,180).then(MindspaceChecks::portrait,0)
                        .shot("mindspace_source_code",0)
                        .until(mc -> MindspacePassage.revealTime() > 0,600)
                        .until(mc -> !MindspacePassage.active(),180).then(MindspaceChecks::arrived,0)
                        .serverCheck(MindspaceChecks::warmBlank)
                        .until(mc -> mc.level.dimension() != com.yashjit.scarlet.player.Mindspace.LEVEL && mc.gui.screen()==null,300)
                        .serverCheck(p -> VisualChecks.craftVision(p,VisionForm.WHITE)).face(0,0);
                boolean recordEntry = System.getProperty("scarlet.showcase.films") != null;
                if (recordEntry) s.roll("vision-mindspace");
                s.then(mc -> MindspaceChecks.timing("saved tower"),0);
                s.then(mc -> Services.NETWORK.sendToServer(new com.yashjit.scarlet.network.MindspacePayload(
                                com.yashjit.scarlet.player.Mindspace.Action.TOWER)),0)
                        .until(mc -> MindspacePassage.elapsed() > 2.3, 180).shot("mindspace_white_lens",0)
                        .until(mc -> MindspacePassage.revealTime() > 0,600)
                        .until(mc -> !MindspacePassage.active(),180).then(MindspaceChecks::arrived,8);
                if (recordEntry) s.cut();
                s.serverCheck(MindspaceChecks::warmTower);
            }
            case "vision_phase_walk" -> {
                s.command("gamemode survival @p").command("difficulty peaceful").land().levelGround(8,8,6,12)
                        .command("execute at @p run fill ~-4 ~ ~-2 ~4 ~3 ~7 air")
                        .command("execute at @p run fill ~-2 ~ ~2 ~2 ~2 ~2 minecraft:stone_bricks")
                        .command("clear @p").face(0,0).anchor().hideHud(true)
                        .serverCheck(p -> VisualChecks.craftVision(p,VisionForm.WHITE)).then(mc -> {},10)
                        .view(4.5,2.2,-2.5,0,1.1,1)
                        .serverCheck(VisionPowerChecks::startWalk).playerCamera().camera(CameraType.FIRST_PERSON).face(0,0).walk(true)
                        .until(mc -> com.yashjit.scarlet.player.VisionPhase.active(mc.player),30)
                        .then(mc -> {
                            if (!com.yashjit.scarlet.player.VisionPhase.active(mc.player))
                                throw new IllegalStateException("Walk did not open a personal passage");
                        },0)
                        .shot("vision_translucent",1)
                        .until(mc -> !com.yashjit.scarlet.player.VisionPhase.active(mc.player),45).walk(false)
                        .serverCheck(VisionPowerChecks::finishWalk).look(6,30,12,.6)
                        .serverCheck(p -> VisionPowerChecks.cast(p,com.yashjit.scarlet.player.VisionPower.DENSITY))
                        .shot("vision_density_pulse",3).playerCamera().hideHud(false);
            }
            case "vision_assembly" -> {
                s.command("gamemode survival @p").command("difficulty peaceful").command("time set day")
                        .command("weather clear").land().levelGround(8,8,8,8)
                        .command("execute at @p run fill ~-6 ~ ~-5 ~6 ~4 ~6 air").command("clear @p")
                        .face(0,0).serverCheck(p -> VisualChecks.craftVision(p,VisionForm.MIND))
                        .look(2.65,16,3,1).hideHud(true).film(12);
                for (String shot : new String[]{"down","up","wrist"}) {
                    if (shot.equals("wrist")) s.playerCamera().camera(CameraType.FIRST_PERSON).face(0,13).hideHud(false)
                            .then(mc -> mc.gui.hud.getChat().clearMessages(false),4);
                    s.then(mc -> KeyMapping.click(ScarletKeyMappings.SUIT_UP.getDefaultKey()),0);
                    for (int frame=0;frame<=22;frame++) {
                        String file="vision_assembly_"+shot+"_"+String.format(java.util.Locale.ROOT,"%02d",frame)+".png";
                        s.then(mc -> Screenshot.grab(mc.gameDirectory,file,mc.gameRenderer.mainRenderTarget(),1,
                                message -> Scarlet.LOG.debug("{}",message.getString())),0);
                    }
                    s.serverCheck(p -> {
                        if (com.yashjit.scarlet.player.VisionPower.human(p) == shot.equals("up"))
                            throw new IllegalStateException("Vision assembly did not finish: "+shot);
                    }).film(6);
                }
            }
            case "vision_powers" -> {
                s.command("gamemode survival @p").command("difficulty peaceful")
                        .command("time set day").command("weather clear")
                        .command("item replace entity @p armor.head with air")
                        .command("item replace entity @p weapon.mainhand with air")
                        .command("item replace entity @p weapon.offhand with air")
                        .command("effect clear @p").land().levelGround(6, 6, 6, 12)
                        .command("execute at @p run fill ~-5 ~ ~-1 ~5 ~4 ~9 air")
                        .command("execute at @p run kill @e[type=item,distance=..24]").command("clear @p")
                        .serverCheck(p -> VisualChecks.craftVision(p, VisionForm.MIND))
                        .then(mc -> mc.gui.hud.getChat().clearMessages(false), 10).face(0, 0).hideHud(false)
                        .wheel(true).then(mc -> com.yashjit.scarlet.client.magic.VisionPanel.move(
                                52 * mc.getWindow().getGuiScale(), -30 * mc.getWindow().getGuiScale()), 2)
                        .shot("vision_systems_panel", 5).wheel(false)
                        .serverCheck(VisionPowerChecks::armedBlast)
                        .hold(true).then(mc -> {}, 5).hold(false).then(mc -> {}, 5)
                        .serverCheck(VisionPowerChecks::blastHit).then(mc -> {}, 18)
                        .serverCheck(VisionPowerChecks::beamAndPhase)
                        .command("difficulty normal").serverCheck(VisionPowerChecks::flight)
                        .serverCheck(VisionPowerChecks::sprint).look(3.8,16,5,1.05).hideHud(true)
                        .serverCheck(VisionPowerChecks::guard).shot("vision_prism_guard",7).film(62)
                        .look(4.8,5,8,.92).serverCheck(VisionPowerChecks::stasis).shot("vision_stasis_lattice",10)
                        .serverCheck(VisionPowerChecks::removeTarget).command("difficulty peaceful").film(55)
                        .look(2.65,16,3,1.0)
                        .then(mc -> KeyMapping.click(ScarletKeyMappings.SUIT_UP.getDefaultKey()),1)
                        .shot("vision_suit_down",5).film(14)
                        .serverCheck(VisionPowerChecks::human).shot("vision_human_form",2)
                        .then(mc -> KeyMapping.click(ScarletKeyMappings.SUIT_UP.getDefaultKey()),1)
                        .shot("vision_suit_up",7).film(16)
                        .serverCheck(p -> {
                            if (com.yashjit.scarlet.player.VisionPower.human(p)) throw new IllegalStateException("Suit did not assemble");
                        })
                        .suitUp().film(22).serverCheck(VisionPowerChecks::human).serverCheck(VisionPowerChecks::siphon)
                        .serverCheck(VisionPowerChecks::forms).then(mc -> {}, 36)
                        .serverCheck(VisionPowerChecks::removed);
                for (var form : new VisionForm[]{VisionForm.WHITE, VisionForm.QUEST}) {
                    s.serverCheck(p -> VisualChecks.craftVision(p, form)).playerCamera().camera(CameraType.FIRST_PERSON)
                            .hideHud(false).face(0,0).then(mc -> {}, 8).wheel(true)
                            .then(mc -> com.yashjit.scarlet.client.magic.VisionPanel.move(
                                    -52 * mc.getWindow().getGuiScale(), -30 * mc.getWindow().getGuiScale()), 2)
                            .shot("vision_wheel_" + form.name().toLowerCase(java.util.Locale.ROOT), 6)
                            .then(mc -> com.yashjit.scarlet.client.magic.VisionPanel.move(
                                    52 * mc.getWindow().getGuiScale(), 30 * mc.getWindow().getGuiScale()), 2)
                            .wheel(false).then(mc -> {}, 8)
                            .then(mc -> {
                                if (MindspacePassage.active())
                                    throw new IllegalStateException("Neutral wheel release triggered Mindspace");
                            }, 0);
                }
            }
            case "vision_suits" -> {
                s.command("gamemode creative @p").command("difficulty peaceful").land().levelGround(5,5,5,5)
                        .command("execute at @p run fill ~-4 ~ ~-4 ~4 ~2 ~4 air replace short_grass")
                        .command("execute at @p run fill ~-4 ~ ~-4 ~4 ~2 ~4 air replace tall_grass")
                        .command("item replace entity @p armor.head with air")
                        .command("item replace entity @p weapon.mainhand with air")
                        .command("item replace entity @p weapon.offhand with air").face(0,0);
                for (var form : VisionForm.values()) {
                    s.serverCheck(p -> VisualChecks.craftVision(p, form))
                            .look(2.36, 16, 3, 1.00).shot(form.id, 10)
                            .look(1.28, 25, 2, 1.57).shot(form.id + "_portrait", 5)
                            .look(1.48, 70, 2, 1.50).shot(form.id + "_profile", 5)
                            .look(2.36, 155, 4, 1.00).shot(form.id + "_back", 5);
                    s.then(mc -> {
                        mc.options.keyShift.setDown(true);
                        KeyMapping.click(ScarletKeyMappings.SUIT_UP.getDefaultKey());
                    }, 3).then(mc -> {
                        mc.options.keyShift.setDown(false);
                        if (!(mc.gui.screen() instanceof VisionWardrobe)) throw new IllegalStateException("Vision wardrobe shortcut");
                    }, 2);
                    var chosen = form.outfits.getLast();
                    if (form == VisionForm.MIND) {
                        s.clickAt(sc -> sc.width / 2 + 50, sc -> sc.height / 2 - 26);
                    }
                    int maskY = -48 + 22 * form.outfits.size();
                    s.shot(form.id + "_wardrobe", 4)
                            .clickAt(sc -> sc.width / 2, sc -> sc.height / 2 + maskY)
                            .clickAt(sc -> sc.width / 2 + 50, sc -> sc.height / 2 + maskY + 26)
                            .serverCheck(p -> {
                                if (!VisionAppearance.of(p, form).equals(new VisionAppearance(chosen, false))) {
                                    throw new IllegalStateException("Unmasked " + form.id);
                                }
                            }).look(1.28, 25, 2, 1.57).shot(form.id + "_unmasked", 6)
                            .then(mc -> mc.gui.setScreen(new VisionWardrobe(mc.player, form)), 3)
                            .clickAt(sc -> sc.width / 2, sc -> sc.height / 2 + maskY)
                            .clickAt(sc -> sc.width / 2 + 50, sc -> sc.height / 2 + maskY + 26)
                            .serverCheck(p -> {
                                if (!VisionAppearance.of(p, form).equals(new VisionAppearance(chosen, true))) {
                                    throw new IllegalStateException("Restored mask " + form.id);
                                }
                            });
                    if (form == VisionForm.MIND) s.shot("synthezoid_portrait", 6);
                }
                s.playerCamera().camera(CameraType.FIRST_PERSON).hideHud(false).shot("vision_first_person",10)
                        .hideHud(true).command("time set midnight").look(2.0, 13, 4, 1.22).shot("vision_night",10)
                        .command("time set noon").command("item replace entity @p armor.chest with air");
            }
            case "crown_and_blade" -> s.command("gamemode survival @p").command("difficulty peaceful").land()
                    .command("item replace entity @p weapon.offhand with air")
                    .command("item replace entity @p weapon.mainhand with air")
                    .command("item replace entity @p armor.head with scarlet:witch_tiara")
                    .serverCheck(p -> com.yashjit.scarlet.player.SuitUp.setSuited(p,false))
                    .then(mc -> {},40).look(1.8,10,3,1.55).shot("wanda_tiara_unsuited",5)
                    .then(mc -> VisualChecks.crown(mc,true),0)
                    .command("item replace entity @p armor.head with scarlet:wiccan_crown")
                    .then(mc -> {},10).then(mc -> VisualChecks.crown(mc,true),0)
                    .command("item replace entity @p armor.head with air")
                    .command("item replace entity @p weapon.offhand with scarlet:vidal_flower[scarlet:rio_form=\"veiled\"]")
                    .then(mc -> {},10).then(mc -> VisualChecks.crown(mc,false),0)
                    .then(mc -> VisualChecks.bladeHand(mc,false),0)
                    .serverCheck(RoadShowcase::craftBlade).then(mc -> {},12)
                    .then(mc -> VisualChecks.bladeHand(mc,true),0).serverCheck(RoadShowcase::strikeWithBlade)
                    .look(2.7,42,3,1.05).shot("rio_equipped_blade",6)
                    .command("item replace entity @p weapon.mainhand with air")
                    .then(mc -> {},12).then(mc -> VisualChecks.bladeHand(mc,false),0);
            case "billy_and_road_costumes" -> {
                s.command("gamemode survival @p").command("difficulty peaceful").land().levelGround(6,6,6,6)
                        .command("execute at @p run fill ~-6 ~ ~-6 ~6 ~2 ~6 air replace short_grass")
                        .command("execute at @p run fill ~-6 ~ ~-6 ~6 ~2 ~6 air replace tall_grass")
                        .command("item replace entity @p weapon.mainhand with air")
                        .command("item replace entity @p weapon.offhand with air")
                        .command("item replace entity @p armor.head with air")
                        .serverCheck(p -> com.yashjit.scarlet.player.SuitUp.setSuited(p,false))
                        .then(mc -> {},35).look(3,10,3,1.05).shot("costume_player_base",4)
                        .command("item replace entity @p armor.head with scarlet:wiccan_crown")
                        .shot("costume_billy_crown",10).serverCheck(RoadShowcase::checkDemiurge);
                for (var focus : java.util.List.of("wu_amulet","kale_vial","calderu_deck","vidal_flower")) {
                    s.command("item replace entity @p weapon.offhand with scarlet:"+focus)
                            .look(3,10,3,1.05).shot("costume_"+focus,8);
                }
                s.command("item replace entity @p weapon.offhand with scarlet:calderu_deck")
                        .playerCamera().camera(CameraType.FIRST_PERSON).hideHud(false).shot("costume_lilia_hand",10);
            }
            case "salem_seven" -> s.command("gamemode creative @p").command("difficulty normal")
                    .command("time set midnight").command("weather clear").land().levelGround(12,12,12,14).anchor()
                    .serverCheck(SalemShowcase::eggs).serverCheck(SalemShowcase::encounter)
                    .then(mc -> {}, 105).serverCheck(SalemShowcase::verifyRegroup)
                    .command("execute at @p run fill ~-11 ~ ~-10 ~11 ~2 ~12 air replace short_grass")
                    .command("execute at @p run fill ~-11 ~ ~-10 ~11 ~2 ~12 air replace tall_grass")
                    .command("time set 8000").view(0.25,1.25,0.45,0,1.0,6).hideHud(true).shot("salem_seven",12)
                    .view(0.38,1.75,4.65,0,1.61,6).shot("salem_veil",6)
                    .view(0.68,1.38,8.75,0,1.06,6).shot("salem_back",6)
                    .view(2.8,1.28,0.9,0,1.0,4.5).serverCheck(SalemShowcase::release).shot("salem_hunt",16)
                    .then(mc -> {},49).serverCheck(SalemShowcase::verifyHunt)
                    .face(0,0).anchor().serverCheck(SalemShowcase::siphon).view(6,6.3,-7,0,0.9,0)
                    .shot("salem_siphon",25).then(mc -> {},94).serverCheck(SalemShowcase::verifySiphon)
                    .serverCheck(p -> {
                        p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, com.yashjit.scarlet.registry.ScarletItems.VIDAL_FLOWER.get().getDefaultInstance());
                        RoadShowcase.checkDeath(p);
                    });
            case "road_wardrobes" -> {
                s.command("gamemode creative @p").land().levelGround(6,6,6,8).anchor()
                        .command("item replace entity @p armor.head with air").command("time set noon").command("weather clear");
                for (var witch : com.yashjit.scarlet.magic.RoadWitch.values()) {
                    String item = switch (witch) {
                        case ALICE -> "wu_amulet";
                        case JEN -> "kale_vial";
                        case LILIA -> "calderu_deck";
                        case RIO -> "vidal_flower[scarlet:rio_form=\"veiled\"]";
                    };
                    boolean rio = witch == com.yashjit.scarlet.magic.RoadWitch.RIO;
                    s.command("item replace entity @p weapon.offhand with scarlet:" + item)
                            .then(mc -> KeyMapping.click(ScarletKeyMappings.SUIT_UP.getDefaultKey()), 8)
                            .serverCheck(p -> {
                                if (com.yashjit.scarlet.player.RoadAppearance.worn(p) != null) throw new IllegalStateException("G did not dismiss " + witch);
                            })
                            .then(mc -> {
                                mc.options.keyShift.setDown(true);
                                KeyMapping.click(ScarletKeyMappings.SUIT_UP.getDefaultKey());
                            }, 3).then(mc -> {
                                mc.options.keyShift.setDown(false);
                                var screen = mc.gui.screen();
                                if (!(screen instanceof com.yashjit.scarlet.client.costume.RoadWardrobe))
                                    throw new IllegalStateException("Expected " + witch + " wardrobe, got " + screen);
                            }, 2);
                    var looks = com.yashjit.scarlet.player.RoadAppearance.Outfit.choices(witch);
                    for (var look : looks) {
                        s.then(mc -> EyeAlignmentChecks.click(mc, "road.scarlet." + witch.id + ".outfit." + look.getSerializedName()), 6)
                                .serverCheck(p -> {
                                    var saved = com.yashjit.scarlet.player.RoadAppearance.of(p.getOffhandItem(), witch);
                                    if (saved.outfit() != look || saved.skull() != rio || com.yashjit.scarlet.player.RoadAppearance.worn(p) != null)
                                        throw new IllegalStateException("Wardrobe choice " + look + ": " + saved);
                                }).shot("wardrobe_road_" + look.getSerializedName(), 3);
                    }
                    if (rio) s.then(mc -> EyeAlignmentChecks.click(mc, "road.scarlet.rio.skull"), 5).shot("wardrobe_road_tailcoat_open", 3);
                    s.then(mc -> mc.gui.screen().onClose(), 2).then(mc -> KeyMapping.click(ScarletKeyMappings.SUIT_UP.getDefaultKey()), 8)
                            .serverCheck(p -> {
                                var expected = new com.yashjit.scarlet.player.RoadAppearance(looks.getLast(), false);
                                if (!expected.equals(com.yashjit.scarlet.player.RoadAppearance.worn(p)))
                                    throw new IllegalStateException("G did not restore " + expected);
                            }).hideHud(true).face(0,0).look(3.2,8,2,0.95).shot("road_worn_" + witch.id, 5).hideHud(false);
                }
            }
            case "road_witches" -> {
                s.command("gamemode creative @p").command("difficulty normal").command("gamerule minecraft:pvp true").land().levelGround(8,8,8,14).anchor()
                        .command("execute at @p run fill ~-8 ~ ~-8 ~8 ~ ~14 air replace short_grass")
                        .command("kill @e[tag=scarlet_road_study]").command("item replace entity @p armor.head with air");
                for (var witch : com.yashjit.scarlet.magic.RoadWitch.values()) {
                    s.serverCheck(p -> RoadShowcase.check(p,witch)).then(mc -> {},42).hideHud(true)
                            .view(2.1,1.53,1.35,0,1.02,4.6).shot("road_"+witch.id+"_look",5)
                            .playerCamera().hideHud(false).wheel(true).wheelCursor(0,-38).shot("road_"+witch.id+"_wheel",5).wheel(false)
                            .hideHud(true).view(2.4,1.55,0.85,0,0.95,4.8)
                            .serverCheck(p -> RoadShowcase.visual(p,witch))
                            .shot("road_"+witch.id+"_spell",witch==com.yashjit.scarlet.magic.RoadWitch.JEN ? 14 : 3)
                            .serverCheck(RoadShowcase::engage).then(mc -> {},42).serverCheck(p -> RoadShowcase.verifyCombat(p,witch));
                    if (witch == com.yashjit.scarlet.magic.RoadWitch.RIO) {
                        s.view(2.1,1.53,1.35,0,1.02,4.6).serverCheck(RoadShowcase::harvest)
                                .shot("road_rio_harvest",3);
                        for (var form : java.util.List.of("crowned","veiled")) {
                            s.serverCheck(p -> {
                                var outfit = form.equals("crowned") ? com.yashjit.scarlet.player.RoadAppearance.Outfit.CROWNED
                                        : com.yashjit.scarlet.player.RoadAppearance.Outfit.VEILED;
                                var look = new com.yashjit.scarlet.player.RoadAppearance(outfit, form.equals("veiled"));
                                new com.yashjit.scarlet.network.RoadOutfitPayload(look).apply(p);
                                if (!look.equals(com.yashjit.scarlet.player.RoadAppearance.worn(p))) throw new IllegalStateException("Rio wardrobe "+form);
                            }).look(3.2,12,3,1.05).shot("road_rio_"+form,9)
                                    .look(3.2,156,5,1.05).shot("road_rio_"+form+"_back",6);
                        }
                        s.playerCamera().hideHud(false).shot("road_rio_props",10);
                    }
                }
                s.command("kill @e[tag=scarlet_road_study]").serverCheck(RoadShowcase::checkDeath);
                s.hideHud(true).then(mc -> {},28).anchor()
                        .command("time set 8500")
                        .command("execute at @p run place feature minecraft:oak ~-6 ~ ~10")
                        .command("execute at @p run place feature minecraft:oak ~6 ~ ~11")
                        .command("execute at @p run place feature minecraft:oak ~ ~ ~13")
                        .command("execute at @p run fill ~-5 ~-1 ~2 ~5 ~-1 ~9 moss_block");
                for (var form : java.util.List.of("crowned","veiled")) {
                    s.command("execute at @p run summon scarlet:wandering_witch ~ ~ ~4 {RoadWitch:\"rio\",RioForm:\""+form+"\",NoAI:1b,Rotation:[180f,0f],Tags:[\"scarlet_road_study\"]}")
                            .serverCheck(p -> RoadShowcase.portrait(p,form))
                            .view(1,1.24,1.2,0,1.04,4).shot("road_death_npc_"+form,10)
                            .view(1.5,1.4,6.7,0,1.04,4).shot("road_death_npc_"+form+"_back",6)
                            .serverCheck(p -> RoadShowcase.actorForPortrait(p).discard());
                }
            }
            case "demiurge_cloth" -> s.command("gamemode creative @p").land()
                    .scout("plains", 8450, 4100).anchor()
                    .command("execute at @p run fill ~-6 ~ ~-6 ~6 ~1 ~7 air replace short_grass")
                    .command("execute at @p run fill ~-6 ~ ~-6 ~6 ~2 ~7 air replace tall_grass")
                    .command("execute at @p run kill @e[type=minecraft:item,distance=..25]")
                    .command("time set 10500").command("weather clear")
                    .command("item replace entity @p weapon.offhand with air")
                    .command("item replace entity @p weapon.mainhand with air")
                    .command("item replace entity @p armor.head with scarlet:wiccan_crown[scarlet:mastery=10000]")
                    .serverCheck(p -> Services.PLAYER_DATA.setMagic(p, com.yashjit.scarlet.magic.MagicState.DEFAULT))
                    .suited().face(0, 0).look(2.5, 136, 6, 1.02)
                    .then(mc -> Services.NETWORK.sendToServer(new CastPayload(true, Spell.DEMIURGE.ordinal())), 56)
                    .roll("demiurge_cloak").film(121)
                    .orbit(2.5, 136, 52, 6, 1.02, 68).walk(true).film(16).walk(false).film(54)
                    .cut().look(2.15, 155, 4, 1.03).shot("demiurge_cloak_detail", 4)
                    .look(2.4, -22, 5, 1.13).shot("demiurge_regalia", 5);
            case "visual_regressions" -> s.command("gamemode creative @p").land()
                    .command("item replace entity @p armor.head with minecraft:iron_helmet")
                    .command("item replace entity @p armor.chest with minecraft:iron_chestplate")
                    .command("item replace entity @p armor.legs with minecraft:iron_leggings")
                    .command("item replace entity @p armor.feet with minecraft:iron_boots")
                    .command("item replace entity @p weapon.offhand with scarlet:agatha_brooch[scarlet:agatha_form=finale]")
                    .face(0,0).look(2.8,18,4,1.02).shot("audit_agatha_armored",12)
                    .then(mc -> VisualChecks.equipment(mc,true,false),0).then(VisualChecks::spellDepth,0)
                    .then(VisualChecks::replacement,0)
                    .command("item replace entity @p armor.chest with minecraft:elytra")
                    .look(2.8,145,4,1.02).shot("audit_agatha_elytra",8).then(mc -> VisualChecks.equipment(mc,true,true),0)
                    .command("item replace entity @p armor.chest with minecraft:iron_chestplate")
                    .command("item replace entity @p weapon.offhand with air")
                    .look(2.8,18,4,1.02).shot("audit_restored_armor",8).then(mc -> VisualChecks.equipment(mc,false,false),0)
                    .command("item replace entity @p weapon.offhand with scarlet:kale_vial").then(mc -> {},12)
                    .then(VisualChecks::hand,0).playerCamera()
                    .then(VisualChecks::startPortalCast,0)
                    .command("execute in minecraft:the_nether run tp @p 0 120 0")
                    .until(mc -> mc.level != null && mc.level.dimension() == net.minecraft.world.level.Level.NETHER,200)
                    .then(VisualChecks::finishPortalCast,0)
                    .command("execute in minecraft:overworld run tp @p 0 8 0")
                    .until(mc -> mc.level != null && mc.level.dimension() == net.minecraft.world.level.Level.OVERWORLD,200)
                    .then(VisualChecks::spellDepth,0)
                    .command("item replace entity @p weapon.offhand with air")
                    .command("item replace entity @p armor.head with scarlet:wiccan_crown")
                    .serverCheck(p -> Services.PLAYER_DATA.setMagic(p, com.yashjit.scarlet.magic.MagicState.DEFAULT))
                    .ensureUnsuited().then(mc -> {},40).look(2.8,18,4,1.02)
                    .shot("audit_wiccan_base",6).then(mc -> VisualChecks.crown(mc,true),0)
                    .suited().then(mc -> {},40).shot("audit_wiccan_suited",6).then(mc -> VisualChecks.crown(mc,true),0);
            case "visual_overhaul" -> s.command("gamemode creative @p").land()
                    .command("tp @p 620.5 105 380.5").then(mc -> {}, 32)
                    .command("execute at @p positioned over motion_blocking_no_leaves run tp @p ~ ~ ~")
                    .levelGround(8, 8, 8, 10).anchor()
                    .command("execute at @p run fill ~-6 ~ ~-6 ~6 ~ ~7 air replace short_grass")
                    .command("gamerule spawn_mobs false").command("execute at @p run kill @e[type=!minecraft:player,distance=..12]")
                    .command("item replace entity @p weapon.offhand with air")
                    .command("item replace entity @p weapon.mainhand with air")
                    .command("time set 10500").command("weather clear")
                    .command("item replace entity @p armor.head with scarlet:witch_tiara[scarlet:mastery=10000]")
                    .serverCheck(p -> Services.PLAYER_DATA.setMagic(p, com.yashjit.scarlet.magic.MagicState.DEFAULT))
                    .ensureUnsuited().face(0, 0).look(2.15, 165, 7, 1.04).shot("overhaul_base_cape", 6)
                    .look(2.35, 12, 3, 1.05).suitUp().shot("overhaul_wanda_reveal", 13).then(mc -> {}, 28)
                    .look(2.65, 58, 5, 1.10).select(Spell.CHAOS_BOLT).hold(true).shot("overhaul_wanda_rings", 9).hold(false)
                    .look(2.65, -17, 4, 1.06).face(0, 18).select(Spell.RUNE_TRAP)
                    .then(mc -> Services.NETWORK.sendToServer(new CastPayload(true, Spell.RUNE_TRAP.ordinal())), 0)
                    .shot("overhaul_hex_rings", 7).face(0, 0)
                    .command("item replace entity @p armor.head with scarlet:wiccan_crown[scarlet:mastery=10000]")
                    .serverCheck(p -> Services.PLAYER_DATA.setMagic(p, com.yashjit.scarlet.magic.MagicState.DEFAULT))
                    .then(mc -> Services.NETWORK.sendToServer(new CastPayload(true, Spell.DEMIURGE.ordinal())), 0)
                    .shot("overhaul_billy_reveal", 15).then(mc -> {}, 48)
                    .look(2.10, 155, 4, 1.03).shot("overhaul_star_cloak", 8)
                    .look(2.50, -39, 6, 1.02).shot("overhaul_demiurge_suit", 5)
                    .select(Spell.ARC_BEAM).hold(true).shot("overhaul_demiurge", 11)
                    .playerCamera().camera(CameraType.FIRST_PERSON).hideHud(false)
                    .then(mc -> mc.gui.hud.getChat().clearMessages(false), 1).shot("overhaul_cuff", 4).hold(false)
                    .hideHud(true).face(0, 0).anchor()
                    .command("execute at @p run summon scarlet:wandering_witch ~ ~ ~6 {NoAI:1b,Silent:1b,Tags:[\"overhaul_beam\"]}")
                    .aimAtNearest("scarlet:wandering_witch").view(5.7, 2, 3, 0, 1.4, 3)
                    .then(mc -> {}, 24).hold(true).then(mc -> {}, 6)
                    .then(mc -> {
                        var p = mc.player;
                        var witches = mc.level.getEntitiesOfClass(com.yashjit.scarlet.entity.WanderingWitch.class,
                                p.getBoundingBox().inflate(10), w -> w.position().distanceToSqr(p.position().add(0, 0, 6)) < 2);
                        if (!witches.isEmpty()) com.yashjit.scarlet.client.fx.AgathaFx.receive(new com.yashjit.scarlet.network.WitchEffect(
                                witches.getFirst().getId(), p.getId(), com.yashjit.scarlet.network.WitchEffect.Kind.COVEN_BEAM,
                                p.getEyePosition().add(0, -0.16, 0), 16));
                    }, 0).shot("overhaul_beam_clash", 4).hold(false).command("kill @e[tag=overhaul_beam]");
            case "crown" -> s
                    .command("item replace entity @a armor.head with scarlet:witch_tiara").face(0, 0)
                    .look(3.4, 0, 8, 1.0).shot("witch_full", 30)
                    .look(1.25, 0, 6, 1.75).shot("witch_close_front", 6)
                    .look(1.35, 40, 12, 1.75).shot("witch_close_three_quarter", 6)
                    .look(1.35, 90, 8, 1.75).shot("witch_close_side", 6)
                    .look(1.45, 160, 18, 1.75).shot("witch_close_back", 6)
                    .command("item replace entity @a armor.head with scarlet:warlock_crown")
                    .look(1.25, 0, 6, 1.75).shot("warlock_close_front", 10)
                    .look(1.35, 40, 12, 1.75).shot("warlock_close_three_quarter", 6)
                    .look(1.35, 90, 8, 1.75).shot("warlock_close_side", 6)
                    .command("time set midnight").look(1.35, 30, 10, 1.75).shot("warlock_night", 20)
                    .command("item replace entity @a armor.head with scarlet:witch_tiara").shot("witch_night", 10)
                    .command("time set noon")
                    .command("item replace entity @a weapon.mainhand with scarlet:witch_tiara")
                    .look(2.2, 25, 10, 1.1).shot("held", 10)
                    .suitUp().look(3.4, 0, 8, 1.0).shot("suit_up", 6)
                    .playerCamera().inventory().shot("inventory", 15);
            case "tiara" -> s
                    .command("execute as @a at @s run tp @s ~ ~ ~ 180 0")
                    .command("execute at @a run summon minecraft:mannequin ~ ~ ~-3 {Rotation:[0f,0f]}")
                    .command("item replace entity @e[type=minecraft:mannequin] armor.head with scarlet:witch_tiara")
                    .subject()
                    .look(3.0, 0, 5, 1.0).shot("tiara_full", 20)
                    .look(1.1, 0, 0, 1.72).shot("tiara_front", 6)
                    .look(1.2, 35, 8, 1.75).shot("tiara_three_quarter", 6)
                    .look(1.2, 80, 5, 1.75).shot("tiara_side", 6)
                    .look(1.3, 25, 35, 1.8).shot("tiara_above", 6)
                    .command("item replace entity @e[type=minecraft:mannequin] armor.head with scarlet:warlock_crown")
                    .look(1.1, 0, 0, 1.72).shot("warlock_front", 10)
                    .look(1.2, 35, 8, 1.75).shot("warlock_three_quarter", 6)
                    .look(1.2, 80, 5, 1.75).shot("warlock_side", 6);
            case "coven_effects" -> s.command("gamemode creative @p").land().anchor().hideHud(true)
                    .command("time set noon").command("weather clear")
                    .command("execute at @p run fill ~-4 ~-1 ~2 ~4 ~-1 ~8 grass_block")
                    .command("execute at @p run fill ~-4 ~ ~2 ~4 ~3 ~8 air")
                    .command("kill @e[tag=scarlet_effect_study]")
                    .serverCheck(CovenShowcase::stageEffects)
                    .view(2.8,2.55,0.75,0,0.78,5)
                    .serverCheck(CovenShowcase::showOath).shot("coven_oath_thread",8).shot("coven_oath_clasp",9)
                    .then(mc -> {},24).view(1.2,1.65,1.6,0.35,1,5.1)
                    .serverCheck(CovenShowcase::showShield).shot("coven_shield_contact",1).shot("coven_shield_break",3)
                    .then(mc -> {},16).serverCheck(CovenShowcase::showRoots)
                    .shot("coven_root_growth",1).shot("coven_root_bind",10).shot("coven_root_release",11)
                    .view(5,2.5,1,0,1.6,6).serverCheck(CovenShowcase::showBolts).shot("coven_bolt_trails",3)
                    .serverCheck(CovenShowcase::wakeWitches).then(mc -> {},25)
                    .command("kill @e[tag=scarlet_effect_study]");
            case "coven_oath" -> s.command("gamemode creative @p").command("difficulty normal").land()
                    .levelGround(12,12,12,16).anchor().command("kill @e[tag=scarlet_oath_test]")
                    .command("item replace entity @p weapon.offhand with scarlet:agatha_brooch")
                    .command("item replace entity @p armor.head with air")
                    .serverCheck(CovenShowcase::recruit)
                    .then(mc -> {},30).serverCheck(CovenShowcase::combat)
                    .then(mc -> {},18).serverCheck(CovenShowcase::verify)
                    .command("kill @e[tag=scarlet_oath_test]");
            case "wandering_coven" -> s
                    .command("gamemode creative @p").command("difficulty normal").land().levelGround(9,9,9,16).anchor()
                    .command("kill @e[type=scarlet:wandering_witch]").command("execute at @p run fill ~-9 ~ ~-9 ~9 ~1 ~16 air replace short_grass")
                    .serverCheck(p -> {
                        var group=com.yashjit.scarlet.entity.WanderingCoven.visit(p.level(),p);
                        Scarlet.LOG.info("Coven Overworld visit size={} range={}",group.size(),group.isEmpty()?0:group.getFirst().distanceTo(p));
                        group.forEach(net.minecraft.world.entity.Entity::discard);
                        var display=com.yashjit.scarlet.entity.WanderingCoven.spawn(p.level(),p.blockPosition().offset(0,0,5),5);
                        for(int i=0;i<display.size();i++) {
                            var w=display.get(i);
                            w.join(p.getUUID(),1+i%3,i%2==1,0);
                            w.snapTo(p.position().add((i-2)*1.5,0,5+Math.abs(i-2)*0.45),180,0);
                            w.setYBodyRot(180); w.setYHeadRot(180);
                            w.setNoAi(true);
                        }
                        Scarlet.LOG.info("Coven showcase count={}",display.size());
                    })
                    .hideHud(true).view(0.4,1.5,0.8,0,1.02,5.3).shot("wandering_coven",15)
                    .view(-1.25,1.58,2.65,-0.7,1.39,5.0).shot("coven_faces",8)
                    .serverCheck(p -> p.level().getEntitiesOfClass(com.yashjit.scarlet.entity.WanderingWitch.class,p.getBoundingBox().inflate(18))
                            .forEach(net.minecraft.world.entity.Entity::discard)).command("item replace entity @p armor.head with air")
                    .command("item replace entity @p weapon.mainhand with air")
                    .command("item replace entity @p weapon.offhand with scarlet:agatha_brooch[scarlet:siphon_charge=86]")
                    .serverCheck(p -> {
                        p.setHealth(20);
                        Services.PLAYER_DATA.setMagic(p,com.yashjit.scarlet.magic.MagicState.DEFAULT);
                        Services.PLAYER_DATA.setCorruption(p,com.yashjit.scarlet.darkhold.Corruption.NONE);
                    })
                    .command("gamemode survival @p").command("effect clear @p").command("gamerule natural_health_regeneration false")
                    .command("execute at @p run summon scarlet:wandering_witch ~ ~ ~6 {Tier:2,Gold:1b,Health:16f}")
                    .serverCheck(p -> p.level().getEntitiesOfClass(com.yashjit.scarlet.entity.WanderingWitch.class,p.getBoundingBox().inflate(12),
                            w->w.isAlive()).forEach(w->w.setTarget(p)))
                    .view(6,2.5,3.5,0,1,3.5).shot("coven_beam",20)
                    .serverCheck(p -> Scarlet.LOG.info("Coven attack HP={} charge={}",p.getHealth(),com.yashjit.scarlet.magic.AgathaMagic.charge(p)))
                    .then(mc -> {},12).command("item replace entity @p weapon.mainhand with air")
                    .aimAtNearest("scarlet:wandering_witch").select(Spell.SIPHON).hold(true).shot("coven_siphon",27)
                    .then(mc -> {},28).logCovenDrain().then(mc -> {},30).logCovenDrain().then(mc -> {},45).hold(false)
                    .serverCheck(p -> Scarlet.LOG.info("Coven drain mastery={} beam={} HP={} charge={}",Mastery.xp(p.getOffhandItem()),
                            com.yashjit.scarlet.magic.AgathaMagic.stolen(p,Spell.ARC_BEAM),p.getHealth(),com.yashjit.scarlet.magic.AgathaMagic.charge(p)))
                    .command("execute at @e[type=scarlet:wandering_witch,limit=1] run tp @p ~ ~ ~-2")
                    .aimAtNearest("scarlet:wandering_witch").hold(true).then(mc -> {},40).hold(false)
                    .serverCheck(p -> Scarlet.LOG.info("Coven finishing siphon beam={} survivors={}",
                            com.yashjit.scarlet.magic.AgathaMagic.stolen(p,Spell.ARC_BEAM),
                            p.level().getEntitiesOfClass(com.yashjit.scarlet.entity.WanderingWitch.class,p.getBoundingBox().inflate(20),w->w.isAlive()).size()))
                    .command("gamemode creative @p").command("execute at @p run setblock ~2 ~ ~ chest")
                    .serverCheck(p -> {
                        var chest=(net.minecraft.world.level.block.entity.ChestBlockEntity)p.level().getBlockEntity(p.blockPosition().offset(2,0,0));
                        var key=net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                                net.minecraft.resources.Identifier.withDefaultNamespace("chests/stronghold_library"));
                        int books=0;
                        for(int seed=1;seed<=40;seed++) {
                            chest.clearContent(); chest.setLootTable(key,seed*0x6A09E667F3BCC909L); chest.unpackLootTable(p);
                            books+=chest.countItem(com.yashjit.scarlet.registry.ScarletItems.RUNE_GRIMOIRE.get());
                        }
                        Scarlet.LOG.info("Coven library books in 40 rolls={}",books);
                    }).command("execute at @p run setblock ~2 ~ ~ air").command("kill @e[type=scarlet:wandering_witch]");
            case "align_eyes" -> {
                var shifted = new com.yashjit.scarlet.config.EyeAlignment(0, 3, 6, 5, false);
                s.command("gamemode creative @p").land().levelGround(6, 6, 6, 8).anchor()
                        .command("time set 2000").command("weather clear").hideHud(true);
                for (String character : List.of("agatha", "wanda", "billy")) {
                    boolean agatha = character.equals("agatha"), wanda = character.equals("wanda");
                    s.command("item replace entity @p armor.head with " + (agatha ? "air" : (wanda
                            ? "scarlet:witch_tiara" : "scarlet:wiccan_crown") + "[scarlet:glowing_eyes=true]"))
                            .command("item replace entity @p weapon.offhand with " + (agatha ? "scarlet:agatha_brooch[scarlet:glowing_eyes=true]" : "air"))
                            .face(0,0).look(1.4,4,0,1.57).then(mc -> {
                                mc.options.keyShift.setDown(true);
                                KeyMapping.click(ScarletKeyMappings.SUIT_UP.getDefaultKey());
                            }, 3).then(mc -> {
                                mc.options.keyShift.setDown(false);
                                EyeAlignmentChecks.click(mc, "wardrobe.scarlet.align");
                            }, 2);
                    if (agatha) s.shot("align_editor", 3)
                            .then(mc -> EyeAlignmentChecks.drag(mc, true, -16, -16), 2)
                            .then(mc -> EyeAlignmentChecks.holdPreview(mc, true), 1).shot("align_preview", 3)
                            .then(mc -> {
                                EyeAlignmentChecks.holdPreview(mc, false);
                                EyeAlignmentChecks.click(mc, "wardrobe.scarlet.mirror");
                                EyeAlignmentChecks.drag(mc, false, 0, 32);
                                EyeAlignmentChecks.click(mc, "gui.done");
                                EyeAlignmentChecks.saved(mc, shifted);
                            }, 4);
                    else s.then(mc -> {
                        EyeAlignmentChecks.click(mc, "wardrobe.scarlet.reset_eyes");
                        mc.gui.screen().onClose();
                        EyeAlignmentChecks.saved(mc, shifted);
                    }, 4);
                    s.then(mc -> mc.gui.screen().onClose(), 3).face(0,0).look(1.4,4,0,1.57).shot("align_world_" + character, 8);
                }
                s.then(mc -> {
                    mc.gui.setScreen(new WiccanWardrobe(mc.player));
                    EyeAlignmentChecks.click(mc, "wardrobe.scarlet.align");
                    EyeAlignmentChecks.click(mc, "wardrobe.scarlet.mirror");
                    EyeAlignmentChecks.click(mc, "wardrobe.scarlet.reset_eyes");
                    EyeAlignmentChecks.click(mc, "gui.done");
                    EyeAlignmentChecks.saved(mc, com.yashjit.scarlet.config.EyeAlignment.DEFAULT);
                    mc.gui.screen().onClose();
                }, 4);
            }
            case "wardrobe_eyes" -> {
                s.command("gamemode creative @p").land().levelGround(6, 6, 6, 8).anchor()
                        .command("time set 2000").command("weather clear")
                        .command("item replace entity @p weapon.mainhand with air").hideHud(true);
                for (String character : List.of("agatha", "wanda", "billy")) {
                    boolean agatha = character.equals("agatha"), billy = character.equals("billy");
                    s.command("item replace entity @p armor.head with " + (agatha ? "air" : billy
                            ? "scarlet:wiccan_crown[scarlet:wiccan_outfit=starfield]" : "scarlet:witch_tiara"))
                            .command("item replace entity @p weapon.offhand with " + (agatha
                                    ? "scarlet:agatha_brooch[scarlet:agatha_hair=true]" : "air"))
                            .ensureUnsuited().face(0, 0).look(1.4, 4, 0, 1.57);
                    if (!agatha) s.suitUp().then(mc -> {}, 36);
                    if (billy) s.then(mc -> Services.NETWORK.sendToServer(new CastPayload(true, Spell.DEMIURGE.ordinal())), 40);
                    for (boolean enable : List.of(true, false)) {
                        s.then(mc -> {
                            mc.options.keyShift.setDown(true);
                            KeyMapping.click(ScarletKeyMappings.SUIT_UP.getDefaultKey());
                        }, 3).then(mc -> {
                            mc.options.keyShift.setDown(false);
                            var box = mc.gui.screen().children().stream().filter(Checkbox.class::isInstance).map(Checkbox.class::cast)
                                    .filter(c -> c.getMessage().equals(Component.translatable("wardrobe.scarlet.glowing_eyes")))
                                    .findFirst().orElseThrow();
                            if (box.selected() == enable) throw new IllegalStateException("Wrong saved eye setting for " + character);
                            box.onPress(new KeyEvent(32, 0, 0));
                        }, 7).serverCheck(p -> {
                            var focus = GlowingEyes.focus(p);
                            if (focus.isEmpty() || GlowingEyes.enabled(focus) != enable)
                                throw new IllegalStateException("Eye setting on " + character);
                            if (agatha && !com.yashjit.scarlet.player.AgathaForm.styledHair(p))
                                throw new IllegalStateException("Changing eyes cleared Agatha's hair");
                            if (billy && (!com.yashjit.scarlet.magic.WiccanSpells.ascended(p) || WiccanOutfit.of(p) != WiccanOutfit.STARFIELD))
                                throw new IllegalStateException("Changing eyes altered Billy's form");
                        }).shot("eyes_menu_" + character + (enable ? "_on" : "_off"), 2)
                                .then(mc -> mc.gui.setScreen(null), 2)
                                .face(0, 0).look(1.4, 4, 0, 1.57).shot("eyes_" + character + (enable ? "_on" : "_off"), 8);
                    }
                }
            }
            case "wiccan_wardrobe" -> {
                s.command("gamemode creative @p").land().levelGround(6, 6, 6, 8).anchor()
                        .command("execute at @p run fill ~-6 ~ ~-6 ~6 ~2 ~8 air replace short_grass")
                        .command("execute at @p run fill ~-6 ~ ~-6 ~6 ~2 ~8 air replace tall_grass")
                        .command("time set 2000").command("weather clear")
                        .command("item replace entity @p armor.head with scarlet:wiccan_crown")
                        .command("item replace entity @p weapon.mainhand with air").command("item replace entity @p weapon.offhand with air")
                        .serverCheck(p -> Services.PLAYER_DATA.setMagic(p, com.yashjit.scarlet.magic.MagicState.DEFAULT))
                        .ensureUnsuited().hideHud(true);
                for (var outfit : WiccanOutfit.values()) {
                    s.then(mc -> {
                        mc.options.keyShift.setDown(true);
                        KeyMapping.click(ScarletKeyMappings.SUIT_UP.getDefaultKey());
                    }, 3).then(mc -> {
                        mc.options.keyShift.setDown(false);
                        if (!(mc.gui.screen() instanceof WiccanWardrobe)) throw new IllegalStateException("Billy's wardrobe shortcut");
                    }, 2).clickAt(sc -> sc.width / 2 + 48, sc -> sc.height / 2 - 48 + 22 * outfit.ordinal());
                    if (outfit == WiccanOutfit.DEMIURGE) s.shot("billy_final_preview", 5);
                    s.clickAt(sc -> sc.width / 2 + 48, sc -> sc.height / 2 + 88).serverCheck(p -> {
                        var expected = outfit == WiccanOutfit.DEMIURGE ? WiccanOutfit.STARFIELD : outfit;
                        if (WiccanOutfit.of(p) != expected || com.yashjit.scarlet.magic.WiccanSpells.ascended(p))
                            throw new IllegalStateException("Billy's crown after previewing " + outfit);
                    });
                    if (outfit == WiccanOutfit.CLASSIC) s.suitUp();
                    if (outfit == WiccanOutfit.DEMIURGE)
                        s.then(mc -> Services.NETWORK.sendToServer(new CastPayload(true, Spell.DEMIURGE.ordinal())), 4)
                                .serverCheck(p -> {
                                    if (!com.yashjit.scarlet.magic.WiccanSpells.ascended(p)) throw new IllegalStateException("Demiurge cast");
                                });
                    s.face(0, 0).look(2.6, 14, 3, 1).shot("billy_kit_" + outfit.getSerializedName(), 44);
                    if (outfit == WiccanOutfit.STARFIELD) s.look(2.6, 151, 4, 1).walk(true).shot("billy_starfield_cloak", 6).walk(false)
                            .playerCamera().camera(CameraType.FIRST_PERSON).hideHud(false).shot("billy_starfield_sleeve", 5).hideHud(true);
                }
                s.then(mc -> Services.NETWORK.sendToServer(new CastPayload(true, Spell.DEMIURGE.ordinal())), 6)
                        .serverCheck(p -> {
                            if (com.yashjit.scarlet.magic.WiccanSpells.ascended(p) || WiccanOutfit.of(p) != WiccanOutfit.STARFIELD)
                                throw new IllegalStateException("Billy's saved look after dismissal");
                        }).shot("billy_return_to_starfield", 10);
            }
            case "speed_wardrobe" -> {
                s.command("gamemode creative @p").land().levelGround(6, 6, 6, 8).anchor()
                        .command("execute at @p run fill ~-6 ~ ~-6 ~6 ~2 ~8 air replace short_grass")
                        .command("execute at @p run fill ~-6 ~ ~-6 ~6 ~2 ~8 air replace tall_grass")
                        .command("time set 2000").command("weather clear")
                        .command("item replace entity @p armor.head with air").command("clear @p scarlet:speed_suit")
                        .command("item replace entity @p weapon.offhand with air").command("item replace entity @p weapon.mainhand with air")
                        .command("item replace entity @p armor.head with scarlet:speed_goggles")
                        .face(0, 0).look(2.55, 17, 3, 1).hideHud(true);
                for (var outfit : SpeedAppearance.Outfit.values()) {
                    s.then(mc -> {
                        mc.options.keyShift.setDown(true);
                        KeyMapping.click(ScarletKeyMappings.SUIT_UP.getDefaultKey());
                    }, 3).then(mc -> {
                        mc.options.keyShift.setDown(false);
                        if (!(mc.gui.screen() instanceof SpeedWardrobe)) throw new IllegalStateException("Speed wardrobe shortcut");
                    }, 2).clickAt(sc -> sc.width / 2 + 50, sc -> sc.height / 2 - 48 + outfit.ordinal() * 22);
                    if (outfit == SpeedAppearance.Outfit.RELAY) {
                        s.clickAt(sc -> sc.width / 2, sc -> sc.height / 2 + 39).shot("speed_wardrobe", 3);
                    }
                    s.clickAt(sc -> sc.width / 2 + 50, sc -> sc.height / 2 + 66)
                            .serverCheck(p -> {
                                var look = SpeedAppearance.of(p);
                                if (look.outfit() != outfit || look.hair() != (outfit == SpeedAppearance.Outfit.CLASSIC))
                                    throw new IllegalStateException("Speed appearance " + look);
                            });
                    if (outfit == SpeedAppearance.Outfit.CLASSIC) {
                        s.suitUp().then(mc -> {}, 16).serverCheck(p -> {
                            var data = Services.PLAYER_DATA.get(p);
                            if (!data.gogglesDown() || data.speedSuit()) throw new IllegalStateException("Speed suit inventory gate");
                        }).suitUp().command("item replace entity @p inventory.0 with scarlet:speed_suit")
                                .then(mc -> {}, 16).suitUp();
                    }
                    s.face(0, 0).look(2.55, 17, 3, 1).shot("speed_kit_" + outfit.getSerializedName(), 16);
                }
                s.look(2.55, 150, 4, 1).shot("speed_kit_bag", 5)
                        .then(mc -> mc.gui.setScreen(new SpeedWardrobe(mc.player)), 3)
                        .clickAt(sc -> sc.width / 2, sc -> sc.height / 2 + 39)
                        .clickAt(sc -> sc.width / 2 + 50, sc -> sc.height / 2 + 66)
                        .face(0, 0).look(2.55, 17, 3, 1).shot("speed_kit_hair", 6)
                        .serverCheck(p -> {
                            if (!Services.PLAYER_DATA.get(p).speedSuit()
                                    || !SpeedAppearance.of(p).equals(new SpeedAppearance(SpeedAppearance.Outfit.COURIER, true)))
                                throw new IllegalStateException("Speed hair toggle changed outfit or suit state");
                        }).playerCamera().camera(CameraType.FIRST_PERSON).hideHud(false).shot("speed_kit_sleeve", 6);
            }
            case "wanda_wardrobe" -> {
                s.command("gamemode creative @p").land().levelGround(6, 6, 6, 8).anchor()
                        .command("execute at @p run fill ~-6 ~ ~-6 ~6 ~2 ~8 air replace short_grass")
                        .command("execute at @p run fill ~-6 ~ ~-6 ~6 ~2 ~8 air replace tall_grass")
                        .command("time set 2000").command("weather clear")
                        .command("item replace entity @p armor.head with scarlet:witch_tiara")
                        .command("item replace entity @p weapon.mainhand with air")
                        .command("item replace entity @p weapon.offhand with air")
                        .ensureUnsuited().face(0, 0).look(2.65, 12, 4, 1.0).hideHud(true);
                for (var outfit : com.yashjit.scarlet.player.WandaAppearance.Outfit.values()) {
                    s.then(mc -> {
                        mc.options.keyShift.setDown(true);
                        KeyMapping.click(ScarletKeyMappings.SUIT_UP.getDefaultKey());
                    }, 3).then(mc -> {
                        mc.options.keyShift.setDown(false);
                        if (!(mc.gui.screen() instanceof com.yashjit.scarlet.client.costume.WandaWardrobe))
                            throw new IllegalStateException("Wanda wardrobe shortcut");
                    }, 2).clickAt(screen -> screen.width/2 + 50, screen -> screen.height/2 - 48 + outfit.ordinal()*22);
                    if (outfit == com.yashjit.scarlet.player.WandaAppearance.Outfit.SCARLET) {
                        s.clickAt(screen -> screen.width/2, screen -> screen.height/2 + 39).shot("wanda_preview_unsuited", 4);
                    }
                    s.clickAt(screen -> screen.width/2 + 50, screen -> screen.height/2 + 88)
                            .serverCheck(p -> {
                                var selected = com.yashjit.scarlet.player.WandaAppearance.of(p);
                                if (selected.outfit() != outfit || !selected.hair()) throw new IllegalStateException("Wanda selection " + selected);
                            });
                    if (outfit.ordinal() == 0) s.suitUp();
                    s.face(0, 0).look(2.55, 14, 3, 1.0).shot("wanda_" + outfit.getSerializedName(), 50);
                }
                s.look(2.6, 148, 2, 1.0).shot("wanda_train", 8)
                        .playerCamera().camera(CameraType.FIRST_PERSON).hideHud(false).shot("wanda_sleeve", 8)
                        .look(2.65, 12, 4, 1.0).hideHud(true)
                        .then(mc -> mc.gui.setScreen(new com.yashjit.scarlet.client.costume.WandaWardrobe(mc.player)), 3)
                        .shot("wanda_wardrobe", 5).clickAt(screen -> screen.width/2, screen -> screen.height/2 + 39)
                        .clickAt(screen -> screen.width/2 + 50, screen -> screen.height/2 + 88)
                        .serverCheck(p -> {
                            var selected = com.yashjit.scarlet.player.WandaAppearance.of(p);
                            if (selected.hair() || selected.outfit() != com.yashjit.scarlet.player.WandaAppearance.Outfit.WUNDAGORE)
                                throw new IllegalStateException("Wanda hair toggle changed outfit");
                        }).face(0, 0).look(2.55, 14, 3, 1.0).shot("wanda_skin_hair", 9);
            }
            case "agatha_atelier" -> s.command("gamemode creative @p").land()
                    .command("difficulty normal").command("time set 10000").command("weather clear")
                    .scout("plains", 8450, 4100).levelGround(6, 7, 6, 10).anchor()
                    .command("execute at @p run fill ~-5 ~ ~-4 ~5 ~1 ~8 air replace short_grass")
                    .command("execute at @p run kill @e[type=item,distance=..12]")
                    .command("item replace entity @p armor.head with air").command("item replace entity @p weapon.mainhand with air")
                    .command("item replace entity @p weapon.offhand with scarlet:agatha_brooch[scarlet:agatha_hair=true,scarlet:mastery=10000]")
                    .serverCheck(p -> Services.PLAYER_DATA.setMagic(p, com.yashjit.scarlet.magic.MagicState.DEFAULT))
                    .hideHud(true).face(0,0).look(2.55, 15, 4, 1.02).shot("atelier_travel", 15)
                    .roll("agatha_witchcraft").film(12)
                    .command("item replace entity @p weapon.offhand with scarlet:agatha_brooch[scarlet:agatha_form=agnes,scarlet:agatha_hair=true,scarlet:mastery=10000]")
                    .film(30).shot("atelier_agnes", 1)
                    .command("item replace entity @p weapon.offhand with scarlet:agatha_brooch[scarlet:agatha_form=finale,scarlet:agatha_hair=true,scarlet:mastery=10000,scarlet:siphon_charge=100]")
                    .film(31).shot("atelier_finale", 1).orbit(2.55, 15, 155, 4, 1.02, 32).film(34).shot("atelier_train", 1)
                    .holdFilm().command("execute at @p run summon witch ~ ~ ~5 {NoAI:1b,Tags:[\"agatha_atelier\"]}")
                    .aimAtNearest("minecraft:witch").view(4.8,1.65,2.6,0,1.02,2.5)
                    .select(Spell.VIOLET_BLAST).resumeFilm().hold(true).film(4).hold(false).film(15)
                    .view(2.2,1.65,6.7,0,1.00,5).select(Spell.BINDING).tap().film(10).shot("atelier_binding", 1).film(10)
                    .view(4.8,1.8,2.6,0,1.05,2.5).select(Spell.SIPHON).hold(true).film(25)
                    .shot("atelier_siphon", 1).film(22).hold(false).film(8).cut()
                    .command("kill @e[tag=agatha_atelier]");
            case "agatha_ward" -> s
                    .command("gamemode creative @p").command("difficulty normal").land().levelGround(9,9,9,14).anchor()
                    .command("execute at @p run fill ~-9 ~ ~-9 ~9 ~1 ~14 air replace short_grass")
                    .command("execute at @p run fill ~-9 ~ ~-9 ~9 ~1 ~14 air replace tall_grass")
                    .command("execute at @p run kill @e[type=item,distance=..18]").command("execute at @p run kill @e[type=experience_orb,distance=..18]")
                    .command("item replace entity @p armor.head with air").command("item replace entity @p weapon.mainhand with air")
                    .command("item replace entity @p weapon.offhand with scarlet:agatha_brooch[scarlet:agatha_form=finale]")
                    .serverCheck(p -> Services.PLAYER_DATA.setMagic(p, com.yashjit.scarlet.magic.MagicState.DEFAULT))
                    .face(0,0).look(2.9,14,5,1.0).hideHud(true).shot("agatha_own_hair",9)
                    .then(mc -> mc.gui.setScreen(new com.yashjit.scarlet.client.costume.AgathaWardrobe(mc.player)),6)
                    .shot("agatha_wardrobe",6)
                    .then(mc -> {
                        var box = mc.gui.screen().children().stream().filter(net.minecraft.client.gui.components.Checkbox.class::isInstance)
                                .map(net.minecraft.client.gui.components.Checkbox.class::cast).findFirst().orElseThrow();
                        box.onPress(new net.minecraft.client.input.KeyEvent(32, 0, 0));
                    },6)
                    .serverCheck(p -> Scarlet.LOG.info("Agatha wardrobe hair={} form={}", com.yashjit.scarlet.player.AgathaForm.styledHair(p), com.yashjit.scarlet.player.AgathaForm.of(p)))
                    .then(mc -> mc.gui.setScreen(null),3).shot("agatha_optional_hair",6)
                    .aimAt(0,-0.2,1.5).select(Spell.WITCH_RUNE).tap()
                    .view(2.5,9,7,0,0,1).shot("agatha_circle",27)
                    .view(5.4,2.2,6.8,0,0.8,1).shot("agatha_ward_ground",8)
                    .command("execute at @p run summon witch ~ ~ ~10 {NoAI:1b,Tags:[\"agatha_ward_test\"]}")
                    .command("gamemode survival @p").wardShot(false,false).wardShot(true,false).wardShot(false,true)
                    .command("gamemode creative @p").command("kill @e[tag=agatha_ward_test]");
            case "agatha_magic" -> s
                    .command("gamemode creative @p").command("difficulty normal").command("gamerule send_command_feedback false").land()
                    .command("item replace entity @p armor.head with air").command("item replace entity @p weapon.mainhand with air")
                    .command("item replace entity @p weapon.offhand with scarlet:agatha_brooch[scarlet:agatha_form=finale]")
                    .serverCheck(p -> {
                        Services.PLAYER_DATA.setMagic(p, com.yashjit.scarlet.magic.MagicState.DEFAULT);
                        Services.PLAYER_DATA.setCorruption(p, com.yashjit.scarlet.darkhold.Corruption.NONE);
                        p.setHealth(p.getMaxHealth());
                    })
                    .levelGround(8,8,8,16).command("execute at @p run fill ~-7 ~ ~-7 ~7 ~ ~14 air replace short_grass")
                    .anchor().playerCamera().camera(CameraType.FIRST_PERSON).face(0,8).then(mc -> mc.gui.hud.getChat().clearMessages(false), 2)
                    .hideHud(false).wheel(true).wheelCursor(30,-35).shot("agatha_wheel",15).wheel(false)
                    .then(mc -> mc.options.keyShift.setDown(true),2).wheel(true).wheelCursor(0,-42).shot("agatha_grimoire",12).wheel(false)
                    .then(mc -> mc.options.keyShift.setDown(false),2).hideHud(true)
                    .command("kill @e[tag=agatha_test]").command("execute at @p run summon witch ~ ~ ~6 {NoAI:1b,Tags:[\"agatha_test\"]}")
                    .logAgathaTarget("summoned").aimAtNearest("minecraft:witch").view(6,2.6,3,0,1.15,3)
                    .select(Spell.VIOLET_BLAST).hold(true).shot("agatha_blast",3).hold(false)
                    .view(2.2,1.7,7.7,0,1.15,6).select(Spell.BINDING).tap().shot("agatha_chains",9)
                    .view(5.8,2.2,3,0,1.15,3).select(Spell.SIPHON).hold(true).shot("agatha_partial",5).logAgathaTarget("partial")
                    .then(mc -> {},20).hold(false)
                    .serverCheck(p -> Scarlet.LOG.info("Agatha partial finished={} charge={}", !Magic.state(p).channeling(), com.yashjit.scarlet.magic.AgathaMagic.charge(p)))
                    .view(2.8,1.7,7.5,0,1.1,6).select(Spell.MALEDICTION).tap().shot("agatha_curse",4)
                    .select(Spell.NIGHTMARE).tap().shot("agatha_nightmare",6)
                    .view(3.7,1.8,2.2,0,0.9,0.3).select(Spell.FAMILIAR).tap().shot("agatha_familiar",8)
                    .select(Spell.DOUBLE).tap().shot("agatha_double",7)
                    .command("kill @e[tag=agatha_test]").command("kill @e[tag=scarlet_conjured]")
                    .command("effect clear @p").command("execute at @p run summon witch ~ ~ ~6 {NoAI:1b,Tags:[\"agatha_test\"]}")
                    .logAgathaTarget("second summon").command("gamemode survival @p")
                    .command("gamerule natural_health_regeneration false").command("effect give @p minecraft:resistance 100 0 true")
                    .command("item replace entity @p weapon.offhand with scarlet:agatha_brooch[scarlet:agatha_form=finale,scarlet:siphon_charge=98]")
                    .command("damage @p 2 minecraft:mob_attack by @e[tag=agatha_test,limit=1]")
                    .serverCheck(p -> Scarlet.LOG.info("Agatha incoming charge={} HP={}", com.yashjit.scarlet.magic.AgathaMagic.charge(p),p.getHealth()))
                    .then(mc -> {},20).command("item replace entity @p weapon.mainhand with air").aimAtNearest("minecraft:witch")
                    .view(6.2,2.4,2.5,0,1.15,2.5).select(Spell.SIPHON).logAgathaTarget("ready")
                    .hold(true).shot("agatha_siphon",14)
                    .logAgathaTarget("full siphon").view(2.7,1.7,7.7,0,1.1,6).shot("agatha_ashen",50)
                    .logAgathaTarget("exhaustion").view(6.2,2.4,2.5,0,1.15,2.5).shot("agatha_theft",27)
                    .then(mc -> {},45).hold(false)
                    .serverCheck(p -> Scarlet.LOG.info("Agatha drain result mastery={} stolen={} charge={} HP={}",
                            Mastery.xp(p.getOffhandItem()),p.getOffhandItem().get(com.yashjit.scarlet.registry.ScarletDataComponents.STOLEN_SPELLS.get()),
                            com.yashjit.scarlet.magic.AgathaMagic.charge(p),p.getHealth()))
                    .logAgathaTarget("after drain").command("gamemode creative @p").aimAt(0,-0.4,4).view(6,5.5,7,0,0.35,4)
                    .select(Spell.WITCH_RUNE).tap().shot("agatha_circle",14)
                    .command("execute at @p run summon witch ~ ~ ~5 {NoAI:1b,Tags:[\"agatha_test\"]}")
                    .aimAtNearest("minecraft:witch").command("gamemode survival @p")
                    .serverCheck(p -> {
                        p.setHealth(12);
                        Services.PLAYER_DATA.setCorruption(p, Services.PLAYER_DATA.corruption(p).withOpened());
                    }).select(Spell.VIOLET_BLAST).tap()
                    .logAgathaTarget("Darkhold blast")
                    .command("kill @e[tag=agatha_test]").command("gamemode creative @p");
            case "agatha" -> s
                    .command("gamemode creative @p")
                    .command("execute as @p at @s positioned over motion_blocking_no_leaves run tp @s ~ ~ ~")
                    .levelGround(7, 7, 7, 7)
                    .command("execute at @p run fill ~-7 ~ ~-7 ~7 ~ ~7 minecraft:air replace minecraft:short_grass")
                    .command("item replace entity @p armor.head with minecraft:air")
                    .command("item replace entity @p weapon.mainhand with minecraft:air")
                    .command("item replace entity @p weapon.offhand with scarlet:agatha_brooch")
                    .face(0, 0).look(2.5, 17, 5, 0.95).shot("agatha_front", 40)
                    .look(1.5, 12, 3, 1.44).shot("agatha_cameo", 8)
                    .look(2.5, 154, 6, 0.95).shot("agatha_back", 8)
                    .playerCamera().camera(CameraType.FIRST_PERSON).hideHud(false).shot("agatha_cuff", 12)
                    .hideHud(true).suitUp().look(2.5, 17, 5, 0.95).shot("agnes_front", 12)
                    .look(1.6, 38, 4, 1.49).shot("agnes_hair", 8)
                    .look(2.5, 154, 6, 0.95).shot("agnes_back", 8)
                    .suitUp().look(2.5, 17, 5, 0.95).shot("agatha_finale_front", 12)
                    .look(1.6, 38, 4, 1.49).shot("agatha_finale_hair", 8)
                    .look(2.5, 154, 6, 0.95).walk(true).shot("agatha_finale_train", 8).walk(false)
                    .playerCamera().camera(CameraType.FIRST_PERSON).hideHud(false).shot("agatha_finale_sleeve", 12)
                    .suitUp().hideHud(true).look(2.5, 17, 5, 0.95).shot("agatha_cycle", 12)
                    .command("item replace entity @p weapon.offhand with minecraft:air")
                    .hideHud(true).look(2.5, 17, 5, 0.95).shot("agatha_removed", 12);
            case "speed" -> ("film".equals(WORLD_GIVEN) ? s.filmSet("plains", 7500, 0, 9500) : s)
                    .levelGround(8, 8, 8, 24)
                    .command("execute at @a run fill ~-8 ~ ~-8 ~8 ~ ~24 minecraft:air replace minecraft:short_grass")
                    .command("item replace entity @a armor.head with minecraft:air")
                    .command("clear @a scarlet:speed_suit").command("item replace entity @a weapon.mainhand with minecraft:air")
                    .face(0, 0).look(2.6, 18, 4, 1.05).shot("speed_before", 15)
                    .command("item replace entity @a armor.head with scarlet:speed_goggles").shot("speed_raised", 15)
                    .suitUp().shot("speed_street", 18).suitUp().shot("speed_reset", 18)
                    .command("item replace entity @a inventory.9 with scarlet:speed_suit")
                    .suitUp().shot("speed_change", 6).shot("speed_front", 18)
                    .look(1.65, 22, 5, 1.48).shot("speed_detail", 8)
                    .look(2.7, 154, 5, 1.0).shot("speed_back", 8)
                    .playerCamera().camera(CameraType.FIRST_PERSON).hideHud(false).shot("speed_sleeve", 8)
                    .hideHud(true).camera(CameraType.THIRD_PERSON_FRONT).walk(true).sprint(true).shot("speed_sprint", 16)
                    .sprint(false).walk(false).look(2.6, 16, 4, 1.0)
                    .command("clear @a scarlet:speed_suit").shot("speed_suit_removed", 15)
                    .command("item replace entity @a armor.head with minecraft:air").shot("speed_done", 15);
            case "wiccan_constructs" -> s
                    .command("gamemode creative @a").land().anchor().place(0, 0, 32).anchor()
                    .serverCheck(p -> Services.PLAYER_DATA.setMagic(p, com.yashjit.scarlet.magic.MagicState.DEFAULT))
                    .command("item replace entity @a armor.head with scarlet:wiccan_crown")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .ensureUnsuited().suitUp().face(0, 0).hideHud(true)
                    .view(5, 3.5, 2, 0, 0.65, 1.8)
                    .then(mc -> Services.NETWORK.sendToServer(new CastPayload(true, Spell.WEAVE.ordinal())), 0)
                    .shot("billy_weave_tiles", 7)
                    .serverCheck(p -> Scarlet.LOG.info("Showcase Weave platform: {}", p.level().getBlockState(p.blockPosition().offset(0, 0, 2))))
                    .look(2.7, 24, 4, 0.95)
                    .then(mc -> Services.NETWORK.sendToServer(new CastPayload(true, Spell.AEGIS.ordinal())), 0)
                    .shot("billy_aegis", 14)
                    .serverCheck(p -> Scarlet.LOG.info("Showcase Aegis absorption: {}", p.getAbsorptionAmount()))
                    .command("execute at @p run setblock ~ ~1 ~4 minecraft:stone").aimAt(0.5, 1.5, 4.5)
                    .view(3.3, 2.3, 5.8, 0.5, 1.5, 4.5)
                    .then(mc -> Services.NETWORK.sendToServer(new CastPayload(true, Spell.TRANSMUTE.ordinal())), 0)
                    .shot("billy_transmute", 7)
                    .serverCheck(p -> Scarlet.LOG.info("Showcase Transmute result: {}", p.level().getBlockState(p.blockPosition().offset(0, 1, 4))))
                    .command("execute at @p run setblock ~ ~1 ~4 minecraft:air");
            case "wiccan_combat" -> s
                    .command("gamemode creative @a").land().anchor().place(0, 0, 20)
                    .serverCheck(p -> Services.PLAYER_DATA.setMagic(p, com.yashjit.scarlet.magic.MagicState.DEFAULT))
                    .command("item replace entity @a armor.head with scarlet:wiccan_crown")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .ensureUnsuited().suitUp().face(0, 0).hideHud(true)
                    .command("execute at @p run summon minecraft:iron_golem ~ ~ ~6 {NoAI:1b,Tags:[\"wiccan_focus\"]}")
                    .anchor().aimAtNearest("minecraft:iron_golem")
                    .view(7, 2.6, 2.8, 0, 1.15, 3).select(Spell.STARFIRE)
                    .then(mc -> Services.NETWORK.sendToServer(new CastPayload(true, Spell.STARFIRE.ordinal())), 0)
                    .shot("billy_starfire", 1).shot("billy_star_impact", 0)
                    .select(Spell.ARC_BEAM).hold(true).shot("billy_arc_beam", 14)
                    .playerCamera().camera(CameraType.FIRST_PERSON).hideHud(false).shot("billy_arc_first_person", 6).hold(false)
                    .hideHud(true).look(9.5, 42, 23, 0.85).select(Spell.SHOCKWAVE)
                    .then(mc -> Services.NETWORK.sendToServer(new CastPayload(true, Spell.SHOCKWAVE.ordinal())), 0)
                    .shot("billy_wave_gather", 3).shot("billy_wave_front", 4)
                    .shot("billy_wave_echo", 4).command("kill @e[tag=wiccan_focus]");
            case "witches_road_collision", "witches_road_hatch", "witches_road_summon", "witches_road_water", "witches_road_flood", "witches_road_coast_upgrade", "witches_road_protection", "witches_road_studio_upgrade", "witches_road_curse", "witches_road_spirit" -> {
                s.serverCheck(p -> {
                        if (com.yashjit.scarlet.magic.WitchesRoad.contains(p)) com.yashjit.scarlet.magic.WiccanMagic.leaveRoad(p);
                    }).command("gamemode creative @p").land()
                    .serverCheck(name.equals("witches_road_collision") || name.equals("witches_road_flood") || name.equals("witches_road_hatch") || name.equals("witches_road_spirit") ? WitchesRoadShowcase::floodTestGround : WitchesRoadShowcase::findGround)
                    .command("item replace entity @p armor.head with scarlet:wiccan_crown")
                    .command("item replace entity @p weapon.offhand with air").command("item replace entity @p weapon.mainhand with air")
                    .ensureUnsuited().suitUp().film(45)
                    .serverCheck(p -> {
                        Services.PLAYER_DATA.setMagic(p, com.yashjit.scarlet.magic.MagicState.DEFAULT);
                        {
                            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,net.minecraft.world.item.ItemStack.EMPTY);
                            p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,net.minecraft.world.item.ItemStack.EMPTY);
                            p.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,p.getBoundingBox().inflate(9))
                                    .forEach(net.minecraft.world.entity.Entity::discard);
                        }
                        var refusal = Magic.check(p, Spell.DEMIURGE, p.level().getGameTime());
                        if (refusal != Magic.Refusal.NONE) throw new IllegalStateException("Demiurge setup refused: " + refusal);
                        Magic.handleCast(p, true, Spell.DEMIURGE.ordinal());
                    }).film(12).anchor().view(4,8,6,0,0,0);
                if (name.equals("witches_road_summon")) s.command("weather clear").command("time set noon")
                    .serverCheck(WitchesRoadShowcase::placeLedge).shot("road_ledge_before",15);
                s.serverCheck(WitchesRoadShowcase::cast);
                if (name.equals("witches_road_collision")) {
                    s.film(50).serverCheck(WitchesRoadShowcase::open).serverCheck(WitchesRoadShowcase::changeTread)
                            .until(WitchesRoadShowcase::seesTread,400).serverCheck(WitchesRoadShowcase::restoreTread)
                            .until(WitchesRoadShowcase::seesRestoredTread,100).film(16)
                            .serverCheck(WitchesRoadShowcase::prepareMiningProbe).film(5)
                            .then(WitchesRoadShowcase::mineProbe,0).film(8).serverCheck(WitchesRoadShowcase::checkMiningProbe)
                            .playerCamera().walk(true).until(WitchesRoadShowcase::atFirstTread,250).walk(false)
                            .serverCheck(WitchesRoadShowcase::verifyArrival).film(30)
                            .walk(true).until(WitchesRoadShowcase::climbBack,250).walk(false)
                            .serverCheck(WitchesRoadShowcase::prepareMiningProbe).film(5)
                            .then(WitchesRoadShowcase::mineProbe,0).film(8).serverCheck(WitchesRoadShowcase::checkMiningProbe);
                    break;
                }
                if (name.equals("witches_road_flood")) s.serverCheck(WitchesRoadShowcase::setFloodBed);
                if (name.equals("witches_road_summon")) s.until(mc -> WitchesRoadShowcase.summonFrame(mc,false),80)
                    .shot("road_granite_dissolve",0);
                if (name.equals("witches_road_spirit"))
                    s.until(mc -> WitchesRoadShowcase.summonFrame(mc,true),100).film(32)
                        .serverCheck(WitchesRoadShowcase::open).film(30).serverCheck(WitchesRoadShowcase::beginTrialRoute);
                else s.until(mc -> WitchesRoadShowcase.summonFrame(mc,true),100).shot("road_hatch_blue",0)
                    .shot("road_hatch_closed",32)
                    .serverCheck(WitchesRoadShowcase::open).view(5,7,4,0,0,0).shot("road_hatch_open",20)
                    .view(4,5,-3,0,0,0).shot("road_hatch_open_side",5)
                    .serverCheck(WitchesRoadShowcase::changeTread).until(WitchesRoadShowcase::seesTread,400)
                    .then(mc -> { if (!WitchesRoadShowcase.seesTread(mc)) throw new IllegalStateException("Live Road tread did not update"); },0)
                    .shot("road_live_tread",8).serverCheck(WitchesRoadShowcase::restoreTread).until(WitchesRoadShowcase::seesRestoredTread,160)
                    .then(mc -> { if (!WitchesRoadShowcase.seesRestoredTread(mc)) throw new IllegalStateException("Remote tread did not restore"); },0)
                    .walk(true).until(WitchesRoadShowcase::atFirstTread,100).walk(false)
                    .shot("road_rim_walking",8).playerCamera().camera(CameraType.FIRST_PERSON);
                if (name.equals("witches_road_hatch")) s.serverCheck(WitchesRoadShowcase::pauseOnLanding)
                    .face(0,16).shot("road_lid_from_landing",32).serverCheck(WitchesRoadShowcase::resumeFromLanding);
                if (!name.equals("witches_road_spirit")) s.face(0,52).walk(true).until(WitchesRoadShowcase::halfway,380).walk(false)
                    .then(WitchesRoadShowcase::lookAtHatch,2).shot("road_hatch_from_below",8)
                    .face(0,52).walk(true).until(WitchesRoadShowcase::descend,1200).walk(false)
                    .shot("road_walk_arrival",0).serverCheck(name.equals("witches_road_flood") || name.equals("witches_road_spirit")
                            ? WitchesRoadShowcase::verifyArrival : WitchesRoadShowcase::verifyCrossing);
                if (name.equals("witches_road_studio_upgrade")) s.serverCheck(WitchesRoadShowcase::markOldStudio);
                s.serverCheck(WitchesRoadShowcase::stairView).settle().shot("road_spiral",12)
                    .serverCheck(WitchesRoadShowcase::forest).settle().shot("road_forest",8)
                    .serverCheck(WitchesRoadShowcase::stumpClearing).settle().shot("road_clearing",10);
                if (name.equals("witches_road_coast_upgrade")) s.serverCheck(WitchesRoadShowcase::approachHouse).film(14);
                s.serverCheck(WitchesRoadShowcase::woodlandBend).shot("road_ember_bend",14);
                if (name.equals("witches_road_protection")) s.serverCheck(WitchesRoadShowcase::checkOvenGate);
                if (name.equals("witches_road_flood")) s.serverCheck(WitchesRoadShowcase::approachHouse).film(16)
                    .serverCheck(WitchesRoadShowcase::houseFront).serverCheck(WitchesRoadShowcase::covenEntry).film(10)
                    .serverCheck(WitchesRoadShowcase::viewCoastalCoven).camera(CameraType.FIRST_PERSON)
                    .shot("coastal_coven",12).serverCheck(WitchesRoadShowcase::returnToWine)
                    .camera(CameraType.THIRD_PERSON_FRONT).face(180,0).shot("coastal_cricket_sweater",12).camera(CameraType.FIRST_PERSON)
                    .serverCheck(WitchesRoadShowcase::checkLatch).serverCheck(WitchesRoadShowcase::drinkWine)
                    .command("gamemode survival @p").command("gamerule keep_inventory false")
                    .command("difficulty normal").command("gamerule natural_health_regeneration false")
                    .command("item replace entity @p weapon.offhand with minecraft:diamond 7")
                    .serverCheck(WitchesRoadShowcase::nearFlood).film(110).shot("trial_window_surge",4)
                    .serverCheck(WitchesRoadShowcase::checkRush).film(12).serverCheck(WitchesRoadShowcase::fullFlood)
                    .until(WitchesRoadShowcase::atFloodBed,600).until(WitchesRoadShowcase::originalHatchLoaded,400)
                    .serverCheck(WitchesRoadShowcase::backAtHatch)
                    .face(0,52).walk(true).until(WitchesRoadShowcase::descend,1200).walk(false)
                    .serverCheck(WitchesRoadShowcase::verifyArrival).serverCheck(WitchesRoadShowcase::dryHouse)
                    .film(8).serverCheck(WitchesRoadShowcase::drinkWine)
                    .serverCheck(WitchesRoadShowcase::brewTrial).serverCheck(WitchesRoadShowcase::escapeTrial)
                    .film(24).serverCheck(WitchesRoadShowcase::trialComplete);
                if (name.equals("witches_road_spirit")) s.serverCheck(WitchesRoadShowcase::approachHouse)
                    .serverCheck(WitchesRoadShowcase::viewBeachFromWoods).settle().shot("coast_from_woods",8);
                if (name.equals("witches_road_water") || name.equals("witches_road_protection") || name.equals("witches_road_spirit")) s.serverCheck(WitchesRoadShowcase::approachHouse).film(12)
                    .serverCheck(WitchesRoadShowcase::houseFront).settle().shot("water_trial_house",12)
                    .serverCheck(WitchesRoadShowcase::enterHouse).film(8).serverCheck(WitchesRoadShowcase::drinkWine).settle().shot("water_trial_wine",12)
                    .serverCheck(WitchesRoadShowcase::brewTrial).settle().shot("water_trial_antidote",12)
                    .serverCheck(WitchesRoadShowcase::escapeTrial).film(24).serverCheck(WitchesRoadShowcase::trialComplete);
                if (name.equals("witches_road_coast_upgrade")) s.serverCheck(WitchesRoadShowcase::approachHouse).film(14)
                    .serverCheck(WitchesRoadShowcase::upgradedEstate).settle().shot("coastal_estate",12)
                    .serverCheck(WitchesRoadShowcase::escapeTrial).film(24).serverCheck(WitchesRoadShowcase::trialComplete);
                if (name.equals("witches_road_protection") || name.equals("witches_road_studio_upgrade"))
                    s.serverCheck(WitchesRoadShowcase::studioEntrance).settle()
                    .serverCheck(p -> WitchesRoadShowcase.checkStudioDecor(p,name.equals("witches_road_studio_upgrade")))
                    .settle().shot("studio_moon_door",10)
                    .serverCheck(WitchesRoadShowcase::studioLounge).settle().shot("studio_lounge",10)
                    .serverCheck(WitchesRoadShowcase::studioGallery).settle().shot("studio_gallery",10);
                if (name.equals("witches_road_curse")) s.serverCheck(WitchesRoadShowcase::findStudio)
                    .command("gamemode survival @p").command("gamerule natural_health_regeneration false")
                    .serverCheck(WitchesRoadShowcase::replayCurse).film(115)
                    .serverCheck(WitchesRoadShowcase::takeWard).film(150).serverCheck(WitchesRoadShowcase::safeInWard)
                    .shot("wu_family_curse",8);
                if (name.equals("witches_road_protection")) s.serverCheck(WitchesRoadShowcase::findStudio).settle().shot("studio_room",12)
                    .serverCheck(WitchesRoadShowcase::dropNeedle).film(2020).serverCheck(WitchesRoadShowcase::startPerformance)
                    .film(55);
                if (name.equals("witches_road_protection") || name.equals("witches_road_curse")) s
                    .serverCheck(WitchesRoadShowcase::wrongInstrument).film(55)
                    .serverCheck(p->WitchesRoadShowcase.playPhrase(p,0)).film(65)
                    .serverCheck(p->WitchesRoadShowcase.playPhrase(p,1)).film(28).shot("studio_curse",12).film(38)
                    .serverCheck(p->WitchesRoadShowcase.playPhrase(p,2)).serverCheck(WitchesRoadShowcase::stillSealed)
                    .film(40).serverCheck(WitchesRoadShowcase::walkStudioExit)
                    .film(12).serverCheck(WitchesRoadShowcase::backOnRoad);
                if (name.equals("witches_road_spirit")) s.serverCheck(WitchesRoadShowcase::enterStudio).film(12)
                    .serverCheck(WitchesRoadShowcase::checkStudioClosed)
                    .serverCheck(WitchesRoadShowcase::startPerformance).film(60)
                    .serverCheck(p->WitchesRoadShowcase.playPhrase(p,0)).film(70)
                    .serverCheck(p->WitchesRoadShowcase.playPhrase(p,1)).film(85)
                    .serverCheck(p->WitchesRoadShowcase.playPhrase(p,2)).film(50)
                    .serverCheck(WitchesRoadShowcase::pianoPassage).serverCheck(WitchesRoadShowcase::enterPiano)
                    .film(16).serverCheck(WitchesRoadShowcase::backFromPiano)
                    .serverCheck(WitchesRoadShowcase::spiritCamp).settle().shot("spirit_camp",8)
                    .serverCheck(WitchesRoadShowcase::cabinFront).settle().shot("spirit_porch",8)
                    .serverCheck(WitchesRoadShowcase::enterCabin).settle().shot("spirit_room",8)
                    .serverCheck(WitchesRoadShowcase::checkCabinClosed)
                    .serverCheck(WitchesRoadShowcase::startSeance).film(18).serverCheck(p->WitchesRoadShowcase.spiritLook(p,34,1,0,90,0))
                    .film(20).serverCheck(WitchesRoadShowcase::shareSeance).film(90).serverCheck(WitchesRoadShowcase::trueContact)
                    .film(65).serverCheck(WitchesRoadShowcase::resumeSeance).film(70).serverCheck(WitchesRoadShowcase::resumeSeance)
                    .film(75).serverCheck(WitchesRoadShowcase::revealMother).settle().shot("spirit_evanora",8)
                    .serverCheck(WitchesRoadShowcase::callAlice).film(20).shot("spirit_drain",8)
                    .serverCheck(WitchesRoadShowcase::readFloor).film(150).serverCheck(WitchesRoadShowcase::closeSeance)
                    .film(32).serverCheck(WitchesRoadShowcase::climbSpiritStairs)
                    .film(12).serverCheck(WitchesRoadShowcase::throughLoft).film(12).serverCheck(WitchesRoadShowcase::checkReturnLantern)
                    .serverCheck(WitchesRoadShowcase::castleApproach).playerCamera().settle().shot("divination_castle",10)
                    .serverCheck(WitchesRoadShowcase::castleInterior).settle().shot("divination_chamber",10)
                    .serverCheck(WitchesRoadShowcase::wrongTarot).film(52).serverCheck(WitchesRoadShowcase::solveTarot)
                    .shot("divination_reading",4);
                if (!name.equals("witches_road_spirit")) {
                    s.serverCheck(WitchesRoadShowcase::climbOut).until(WitchesRoadShowcase::originalHatchLoaded,400);
                    if (name.equals("witches_road_hatch")) s.serverCheck(WitchesRoadShowcase::stepAwayFromExit)
                        .film(24).serverCheck(WitchesRoadShowcase::checkWalkOut);
                    s.serverCheck(WitchesRoadShowcase::returned);
                }
            }
            case "wiccan_magic" -> s
                    .serverCheck(p -> {
                        if (p.level().dimension().identifier().equals(Scarlet.id("witches_road")))
                            com.yashjit.scarlet.magic.WiccanMagic.leaveRoad(p);
                    })
                    .then(mc -> {
                        var server = mc.getSingleplayerServer();
                        var id = mc.player.getUUID();
                        if (server != null) server.execute(() -> Services.PLAYER_DATA.setMagic(server.getPlayerList().getPlayer(id),
                                com.yashjit.scarlet.magic.MagicState.DEFAULT));
                    }, 3)
                    .command("gamerule send_command_feedback false")
                    .command("gamemode creative @a")
                    .command("item replace entity @a armor.head with scarlet:wiccan_crown")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .ensureUnsuited().suitUp().face(0,0).logMastery("Billy creative")
                    .then(mc -> mc.gui.hud.getChat().clearMessages(false),2)
                    .look(3.4,12,8,1.0).hideHud(false).wheel(true).wheelCursor(0,-45)
                    .shot("wiccan_power_wheel",18).wheel(false)
                    .then(mc -> mc.options.keyShift.setDown(true),2).wheel(true).wheelCursor(30,10)
                    .shot("wiccan_grimoire",12).wheel(false).then(mc -> mc.options.keyShift.setDown(false),2)
                    .then(mc -> Services.NETWORK.sendToServer(new CastPayload(true, Spell.DEMIURGE.ordinal())),4)
                    .wheel(true).wheelCursor(0,-45).shot("wiccan_divine_wheel",12).wheel(false).hideHud(true)
                    .then(mc -> Services.NETWORK.sendToServer(new CastPayload(true, Spell.RUNIC_DOMAIN.ordinal())),4)
                    .look(6.0,25,48,0.65).shot("wiccan_domain",12)
                    .then(mc -> Services.NETWORK.sendToServer(new CastPayload(true, Spell.ARC_BEAM.ordinal())),6)
                    .shot("wiccan_beam",4).then(mc -> Services.NETWORK.sendToServer(new CastPayload(false, Spell.ARC_BEAM.ordinal())),4)
                    .playerCamera().serverCheck(p -> {
                        Scarlet.LOG.info("Wiccan Road cast: {}", Magic.check(p, Spell.WITCHES_ROAD,p.level().getGameTime()));
                        Magic.handleCast(p,true,Spell.WITCHES_ROAD.ordinal());
                    })
                    .serverCheck(p -> Scarlet.LOG.info("Wiccan Road entry: {}", p.level().dimension().identifier()))
                    .command("item replace entity @a armor.head with minecraft:air")
                    .command("execute as @p at @s run wiccan return")
                    .serverCheck(p -> Scarlet.LOG.info("Wiccan crownless return: {} with {}", p.level().dimension().identifier(), p.getItemBySlot(EquipmentSlot.HEAD)))
                    .command("gamemode survival @a").command("item replace entity @a armor.head with scarlet:wiccan_crown")
                    .logMastery("Billy beginner")
                    .then(mc -> Services.NETWORK.sendToServer(new CastPayload(true, Spell.DEMIURGE.ordinal())),3)
                    .serverCheck(p -> Scarlet.LOG.info("Wiccan beginner ultimate: {}, form expires {}",
                            Magic.check(p,Spell.DEMIURGE,p.level().getGameTime()), Magic.state(p).demiurgeUntil()))
                    .command("advancement grant @a only scarlet:study/stone_leaf")
                    .command("gamemode creative @a")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara")
                    .hideHud(false).wheel(true).shot("wanda_wheel_after_billy",16).wheel(false);
            case "wiccan" -> ("film".equals(WORLD_GIVEN) ? s.filmSet("plains", 7500, 0, 9500) : s)
                    .land().anchor().place(0, 0, 20)
                    .serverCheck(p -> Services.PLAYER_DATA.setMagic(p, com.yashjit.scarlet.magic.MagicState.DEFAULT))
                    .command("item replace entity @a armor.head with scarlet:wiccan_crown")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .ensureUnsuited().face(0, 0).logMastery("Wiccan equipped")
                    .look(1.5, 18, 4, 1.7).shot("wiccan_crown", 12)
                    .look(2.6, 14, 4, 1.0).suitUp().shot("wiccan_weave", 14).shot("wiccan_front", 26)
                    .look(2.7, 155, 6, 1.0).shot("wiccan_cloak", 8)
                    .walk(true).shot("wiccan_cloak_walking", 12).walk(false)
                    .playerCamera().camera(CameraType.FIRST_PERSON).hideHud(false).shot("wiccan_sleeves", 8)
                    .command("gamemode creative @a")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .serverCheck(p -> Scarlet.LOG.info("Showcase Demiurge before cast: {}", Magic.check(p, Spell.DEMIURGE, p.level().getGameTime())))
                    .then(mc -> Services.NETWORK.sendToServer(new CastPayload(true, Spell.DEMIURGE.ordinal())), 4)
                    .serverCheck(p -> Scarlet.LOG.info("Showcase Demiurge active: {}", com.yashjit.scarlet.magic.WiccanSpells.ascended(p)))
                    .hideHud(true).look(2.6, 14, 4, 1.0).shot("wiccan_demiurge_front", 14)
                    .look(2.7, 155, 6, 1.0).shot("wiccan_demiurge_cloak", 8)
                    .playerCamera().camera(CameraType.FIRST_PERSON).hideHud(false).shot("wiccan_demiurge_sleeves", 8)
                    .hideHud(true).look(2.6, 14, 4, 1.0).suitUp().shot("wiccan_toggled_off", 40)
                    .suitUp().shot("wiccan_returned", 40).command("item replace entity @a armor.head with minecraft:air")
                    .shot("wiccan_dismiss", 12).shot("wiccan_dismissed", 30)
                    .command("item replace entity @a armor.head with scarlet:wiccan_crown")
                    .hideHud(false).select(Spell.ARC_BEAM).shot("wiccan_caption", 9).hideHud(true)
                    .then(mc -> Services.NETWORK.sendToServer(new CastPayload(true, Spell.LEVITATION.ordinal())), 15)
                    .look(3.0, 20, 15, 0.8).shot("wiccan_hover", 8).land()
                    .command("item replace entity @a armor.head with scarlet:witch_tiara")
                    .hideHud(false).select(Spell.TELEKINESIS).shot("wanda_caption", 9).hideHud(true)
                    .then(mc -> Services.NETWORK.sendToServer(new CastPayload(true, Spell.LEVITATION.ordinal())), 20)
                    .look(3.0, 20, 15, 0.8).shot("wanda_hover", 8).land();
            case "suit" -> s
                    .command("item replace entity @a armor.head with scarlet:witch_tiara")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .ensureUnsuited().face(0, 0)
                    .look(3.2, 25, 6, 1.0).shot("suit_before", 10)
                    .suitUp()
                    .shot("suit_a", 4).shot("suit_b", 4).shot("suit_c", 4).shot("suit_d", 4).shot("suit_e", 4).shot("suit_done", 14)
                    .look(1.8, 20, 4, 1.25).shot("suit_close", 6)
                    .look(2.8, 160, 10, 1.1).shot("suit_back", 6)
                    .look(2.8, 90, 4, 1.0).shot("suit_side", 6)
                    .command("item replace entity @a armor.head with scarlet:warlock_crown")
                    .look(3.2, 25, 6, 1.0).shot("warlock_suit", 10)
                    .look(2.8, 160, 10, 1.1).shot("warlock_back", 6)
                    .command("time set midnight").look(2.4, 30, 8, 1.1).shot("suit_night", 20)
                    .command("time set noon")
                    .playerCamera().hideHud(false).shot("first_person", 12).hideHud(true)
                    .look(3.2, 25, 6, 1.0).suitUp().shot("dismiss_a", 8).shot("dismiss_b", 8).shot("dismiss_done", 20);
            // films for the mod page and the trailer, made with -PshowcaseFilm: each on ground of its own, far from the
            // others, at film size, with the clock stepping a frame at a time while they roll
            case "film_suit" -> s
                    .filmSet("plains", 7500, 0, 11000)
                    .levelGround(6, 6, 6, 6)
                    .orbit(2.5, -40, -40, 2, 1.0, 1).film(20)
                    .roll("suit_up")
                    // drawing slowly in across the front as the threads spiral up and the crown flares
                    .orbit(2.5, 2.0, -40, 30, 2, 8, 1.0, 140)
                    .film(24).suitUp().film(116)
                    .orbit(2.0, 2.7, 30, 75, 8, 4, 1.05, 110)
                    .film(60).suitUp().film(50)
                    .cut();
            case "film_bolt" -> s
                    .filmSet("plains", 5000, 0, 6000)
                    .suited()
                    .command("gamemode survival @a")
                    .command("difficulty easy")
                    .select(Spell.CHAOS_BOLT)
                    // husks, as the sun never burns them, coming on from ahead
                    .command("execute at @a run summon minecraft:husk ~-1.5 ~ ~13 {PersistenceRequired:1b,Rotation:[180f,0f]}")
                    .command("execute at @a run summon minecraft:husk ~2 ~ ~15 {PersistenceRequired:1b,Rotation:[180f,0f]}")
                    .command("execute at @a run summon minecraft:husk ~-0.5 ~ ~17 {PersistenceRequired:1b,Rotation:[180f,0f]}")
                    // over her shoulder, the blasts flying off at what comes on
                    .orbit(3.6, 3.2, 152, 160, 7, 5, 1.55, 110).film(8)
                    .roll("chaos_bolt")
                    .film(14)
                    .aimAtNearest("minecraft:husk").tap().aimAtNearest("minecraft:husk").tap().aimAtNearest("minecraft:husk").tap()
                    .aimAtNearest("minecraft:husk").tap().aimAtNearest("minecraft:husk").tap().aimAtNearest("minecraft:husk").tap()
                    .film(10)
                    // and from in front, her hands throwing them
                    .orbit(4.2, 3.8, 62, 48, 4, 3, 1.25, 130)
                    .aimAtNearest("minecraft:husk").tap().aimAtNearest("minecraft:husk").tap().aimAtNearest("minecraft:husk").tap()
                    .aimAtNearest("minecraft:husk").tap().aimAtNearest("minecraft:husk").tap().aimAtNearest("minecraft:husk").tap()
                    .aimAtNearest("minecraft:husk").tap().aimAtNearest("minecraft:husk").tap()
                    .film(50)
                    .cut()
                    .command("gamemode creative @a");
            case "film_shield" -> s
                    .filmSet("plains", 5000, 0, 6000)
                    .suited()
                    .command("gamemode survival @a")
                    .command("difficulty easy")
                    .select(Spell.CHAOS_SHIELD)
                    .command("execute at @a run summon minecraft:skeleton ~-2 ~ ~10 {PersistenceRequired:1b,Rotation:[180f,0f],"
                            + "equipment:{head:{id:\"minecraft:iron_helmet\",count:1},mainhand:{id:\"minecraft:bow\",count:1}}}")
                    .command("execute at @a run summon minecraft:skeleton ~2.5 ~ ~11 {PersistenceRequired:1b,Rotation:[180f,0f],"
                            + "equipment:{head:{id:\"minecraft:iron_helmet\",count:1},mainhand:{id:\"minecraft:bow\",count:1}}}")
                    // raised before her, from the front
                    .orbit(3.6, 3.2, 25, 45, 6, 4, 1.3, 70).film(6)
                    .roll("chaos_shield")
                    .film(8).hold(true).film(56)
                    // over her shoulder, the arrows striking the disc and flung back
                    .orbit(3.4, 3.0, 148, 160, 8, 6, 1.5, 150)
                    .film(150).hold(false).film(14)
                    .cut()
                    .command("gamemode creative @a");
            case "film_levitate" -> s
                    .filmSet("plains", 7500, 0, 6000)
                    .levelGround(9, 9, 7, 12)
                    .suited()
                    .command("gamemode survival @a")
                    .select(Spell.CHAOS_BOLT)
                    // from low on the ground, looking up as she lifts away from it; a third press of jump inside the
                    // double tap's window would set her down again, so the climb waits
                    .glide(new Vec3(-2.2, 1.0, 3.4), new Vec3(0, 1.1, 0), new Vec3(-3.8, 1.3, 5.4), new Vec3(0, 5.4, 1), 70).film(4)
                    .roll("levitation")
                    .film(10).jumpTap().jumpTap().film(12)
                    .then(minecraft -> minecraft.options.keyJump.setDown(true), 10)
                    .then(minecraft -> minecraft.options.keyJump.setDown(false), 10)
                    // flying on, casting in the air, the camera going with her
                    .orbit(5.0, 4.4, 150, 118, 6, 2, 1.0, 130)
                    .walk(true).film(20).tap().tap().tap().tap().film(10).walk(false).film(46)
                    .cut()
                    .jumpTap().jumpTap().film(40)
                    .command("gamemode creative @a");
            case "film_telekinesis" -> s
                    .filmSet("plains", 7500, 0, 6000)
                    .suited()
                    .select(Spell.TELEKINESIS)
                    .command("execute at @a run summon minecraft:cow ~ ~ ~5 {PersistenceRequired:1b,Rotation:[90f,0f]}")
                    .film(10).aimAtNearest("minecraft:cow")
                    // from her right, the two of them in the shot as the cow goes up and is flung off
                    .glide(new Vec3(-7.0, 2.0, 0.8), new Vec3(0, 1.3, 2.6), new Vec3(-6.4, 3.2, 3.8), new Vec3(0.6, 2.8, 3.0), 190).film(4)
                    .roll("telekinesis")
                    .film(10).hold(true).film(24)
                    // up into the air, swung aside, and thrown
                    .sweep(0, -32, 26).film(16)
                    .sweep(-35, 0, 16)
                    .then(minecraft -> TelekinesisClient.attack(), 0).film(40)
                    .hold(false).film(20)
                    .cut();
            case "film_mist" -> s
                    .filmSet("plains", 7500, 0, 6000)
                    .levelGround(16, 4, 4, 12)
                    .suited()
                    .select(Spell.RED_MIST)
                    .face(90, 0)
                    // from the side, drifting along with her as she goes twelve blocks and back
                    .glide(new Vec3(-3.5, 2.0, 9.0), new Vec3(-6, 1.2, 0), new Vec3(-8.5, 2.4, 8.5), new Vec3(-6, 1.2, 0), 190)
                    .roll("red_mist")
                    .film(24).tap().film(50)
                    .sweep(180, 0, 14).film(16)
                    .tap().film(60)
                    .cut();
            case "film_shockwave" -> s
                    .filmSet("plains", 5000, 0, 6000)
                    .suited()
                    .command("gamemode survival @a")
                    .command("difficulty easy")
                    .select(Spell.SHOCKWAVE)
                    .command("execute at @a run summon minecraft:husk ~3.5 ~ ~0 {PersistenceRequired:1b,Rotation:[90f,0f]}")
                    .command("execute at @a run summon minecraft:husk ~2.5 ~ ~2.5 {PersistenceRequired:1b,Rotation:[135f,0f]}")
                    .command("execute at @a run summon minecraft:husk ~0 ~ ~3.5 {PersistenceRequired:1b,Rotation:[180f,0f]}")
                    .command("execute at @a run summon minecraft:husk ~-2.5 ~ ~2.5 {PersistenceRequired:1b,Rotation:[225f,0f]}")
                    .command("execute at @a run summon minecraft:husk ~-3.5 ~ ~0 {PersistenceRequired:1b,Rotation:[270f,0f]}")
                    .command("execute at @a run summon minecraft:husk ~-2.5 ~ ~-2.5 {PersistenceRequired:1b,Rotation:[315f,0f]}")
                    .command("execute at @a run summon minecraft:husk ~0 ~ ~-3.5 {PersistenceRequired:1b,Rotation:[0f,0f]}")
                    .command("execute at @a run summon minecraft:husk ~2.5 ~ ~-2.5 {PersistenceRequired:1b,Rotation:[45f,0f]}")
                    .orbit(9.5, 30, 30, 24, 1.0, 1).film(10)
                    .roll("shockwave")
                    .orbit(9.5, 8.0, 30, 75, 24, 16, 1.0, 120)
                    .film(26)
                    // the blast in slow motion
                    .filmSpeed(0.5F).tap().film(36)
                    .filmSpeed(1.0F).film(50)
                    .cut()
                    .command("gamemode creative @a");
            case "film_mind" -> s
                    .filmSet("plains", 5000, 0, 6000)
                    .suited()
                    .command("difficulty easy")
                    .select(Spell.MIND_CONTROL)
                    .command("execute at @a run summon minecraft:husk ~ ~ ~6 {PersistenceRequired:1b,Rotation:[180f,0f]}")
                    // from her right, both her and what she takes hold of in the shot
                    .lookAhead(3.0).orbit(6.5, 6.0, 78, 66, 8, 6, 1.5, 40).film(4)
                    .roll("mind_control")
                    .film(8)
                    // tendrils into its head, a crown of light, its eyes kindling
                    .hold(true).film(32)
                    // then out through its eyes, looking back at her; turned away, and walked off
                    .dreamCamera().film(30).turnHeld(180.0F).film(16)
                    .walk(true).film(30).walk(false)
                    // and from outside: the thread from brow to brow
                    .look(8.5, 120, 12, 1.3).film(50)
                    .hold(false).film(16)
                    .cut();
            case "film_rune" -> s
                    .filmSet("plains", 5000, 0, 6000)
                    .suited()
                    .command("gamemode survival @a")
                    .command("difficulty easy")
                    .select(Spell.RUNE_TRAP)
                    .face(0, 35)
                    // high over the ground ahead, sinking toward where the sigil is written
                    .glide(new Vec3(5, 5, 9), new Vec3(0, 0.3, 3), new Vec3(3, 2.8, 6.5), new Vec3(0, 0.8, 3), 230)
                    .roll("rune_trap")
                    .film(12).tap().film(46)
                    .command("execute at @a run summon minecraft:husk ~ ~ ~10 {PersistenceRequired:1b,Rotation:[180f,0f]}")
                    .film(150)
                    .cut()
                    .command("gamemode creative @a");
            // the Hex, one film after another in the same town: founded, built, through the eras, its townspeople, its
            // mending, its rewind, its remote, and its fall
            case "film_hex" -> s
                    .filmSet("plains", 22500, 0, 6000)
                    .command("execute as @a run scarlet hex build town")
                    .command("execute as @a run scarlet hex forget")
                    .suited()
                    .select(Spell.HEX).playerCamera()
                    // the home rising under the founding's own camera, and the Hex bursting out of her
                    .roll("hex_founding")
                    .film(10).tap().film(400)
                    .cut()
                    .whereLog("founded")
                    // high over it as she widens the Hex, the town building itself out across the land it takes in
                    .circle(Vec3.ZERO, 70, 96, 200, 250, 38, 40, 660)
                    .roll("hex_town")
                    .film(10).hold(true).film(70).hold(false)
                    .filmSpeed(3.0F).film(580)
                    .cut()
                    .whereLog("built")
                    .circle(new Vec3(0, 3, 0), 28, 25, 150, 215, 16, 12, 480)
                    .roll("hex_eras")
                    .film(40)
                    .command("execute as @a at @s run scarlet hex era 1960s").film(70)
                    .command("execute as @a at @s run scarlet hex era 1970s").film(80)
                    .command("execute as @a at @s run scarlet hex era 1980s").film(80)
                    .command("execute as @a at @s run scarlet hex era 2000s").film(80)
                    .command("execute as @a at @s run scarlet hex era present").film(90)
                    .cut()
                    // an episode's title card, through her own eyes
                    .place(0, 1.5, -15).land().face(0, 0).playerCamera().cleanHud(true)
                    .roll("hex_title_card")
                    .film(10)
                    .command("execute as @a at @s run scarlet hex era 1950s").film(120)
                    .cut()
                    .cleanHud(false)
                    // creatures of the night, rewritten as townspeople the moment they are inside, with her indoors and
                    // out of the shot
                    .command("execute as @a at @s run scarlet hex era 1970s").film(60)
                    .place(0, 1.2, 0).land()
                    .command("difficulty easy")
                    .circle(new Vec3(0, 1, -9), 10, 8, 165, 205, 15, 10, 230)
                    .roll("hex_residents")
                    .film(12)
                    .summonAt("minecraft:zombie", -2, 1, -9, "{PersistenceRequired:1b}")
                    .summonAt("minecraft:skeleton", 2, 1, -8, "{PersistenceRequired:1b}")
                    .summonAt("minecraft:creeper", 0, 1, -11, "{PersistenceRequired:1b}")
                    .summonAt("minecraft:witch", 4, 1, -10, "{PersistenceRequired:1b}")
                    .film(210)
                    .cut()
                    // a blast at the front of the home, mending itself
                    .command("execute at @a run kill @e[type=!minecraft:player,distance=..40]")
                    .view(-11, 6, -20, 0, 3, -3).film(10)
                    .roll("hex_mend")
                    .film(16)
                    .summonAt("minecraft:tnt", 0.5, 1, -4.5, "{fuse:30}")
                    .summonAt("minecraft:tnt", -1.5, 1, -4.5, "{fuse:30}")
                    .film(70)
                    .filmSpeed(2.5F).film(260).filmSpeed(1.0F)
                    .film(20)
                    .cut()
                    // in the eighties, the scene wound back like a tape
                    .command("execute as @a at @s run scarlet hex era 1980s").film(60)
                    .command("execute at @a run kill @e[type=minecraft:item,distance=..40]")
                    .summonAt("minecraft:cow", -3, 1, -8, "{PersistenceRequired:1b}")
                    .summonAt("minecraft:cow", 2.5, 1, -9, "{PersistenceRequired:1b}")
                    .summonAt("minecraft:cow", 0, 1, -6, "{PersistenceRequired:1b}")
                    .place(-4, 1.5, -13).land()
                    .select(Spell.CHAOS_BOLT).refill().film(30)
                    // from up the street, clear of the lamps: her, the cows and the front of the home
                    .view(-11, 5, -19, -1, 1.5, -8).cleanHud(true).film(10)
                    .roll("hex_rewind")
                    .film(16)
                    .aimAtNearest("minecraft:cow").tap().aimAtNearest("minecraft:cow").tap().aimAtNearest("minecraft:cow").tap()
                    .aimAtNearest("minecraft:cow").tap().aimAtNearest("minecraft:cow").tap().aimAtNearest("minecraft:cow").tap()
                    .summonAt("minecraft:tnt", -4, 1, -5, "{fuse:16}")
                    .film(40)
                    .remote(ShowrunnerPayload.REWIND, 1).film(100)
                    .remote(ShowrunnerPayload.REWIND, 0).film(40)
                    .cut()
                    .cleanHud(false)
                    // the remote beside her view as night falls, then a storm over the town, and dusk
                    .command("execute as @a at @s run scarlet hex era present").film(40)
                    .playerCamera().face(180, -8).cleanHud(true)
                    .roll("hex_remote")
                    .film(10).then(ShowrunnerScreen::open, 30)
                    .remote(ShowrunnerPayload.TIME, HexSky.Time.NIGHT.ordinal()).film(60)
                    .then(minecraft -> minecraft.gui.setScreen(null), 2).cleanHud(false)
                    .circle(new Vec3(0, 4, 0), 36, 32, 200, 240, 22, 16, 330)
                    .film(50)
                    .remote(ShowrunnerPayload.WEATHER, HexSky.Weather.STORM.ordinal()).film(120)
                    .remote(ShowrunnerPayload.WEATHER, HexSky.Weather.CLEAR.ordinal())
                    .remote(ShowrunnerPayload.TIME, HexSky.Time.DUSK.ordinal()).film(110)
                    .cut()
                    .remote(ShowrunnerPayload.TIME, HexSky.Time.WORLD.ordinal()).film(60)
                    // and when it falls, everything goes back the way it was
                    .circle(Vec3.ZERO, 64, 56, 230, 260, 32, 26, 800)
                    .roll("hex_fall").filmSpeed(3.0F)
                    .film(20)
                    .command("execute as @a run scarlet hex dispel")
                    .film(780)
                    .cut()
                    .command("difficulty peaceful")
                    .playerCamera();
            case "film_darkhold" -> s
                    .filmSet("plains", 5000, 0, 11600)
                    .command("item replace entity @a weapon.mainhand with scarlet:darkhold")
                    .suited()
                    .orbit(2.7, 25, 25, 8, 1.35, 1).film(16)
                    .roll("darkhold")
                    // it rises out of her hand to float open before her, turning its own pages, and darkens her magic
                    .orbit(2.7, 2.3, 25, 75, 8, 14, 1.4, 220)
                    .film(16).hold(true).film(80)
                    .command("scarlet corruption @p set 80")
                    .film(124)
                    // her own eyes, the veins creeping in at the edges
                    .playerCamera().cleanHud(true).film(80)
                    .hold(false).film(20)
                    .cut()
                    .cleanHud(false)
                    .command("scarlet corruption @p set 0")
                    .command("item replace entity @a weapon.mainhand with minecraft:air");
            case "film_dream" -> s
                    .filmSet("plains", 7500, 0, 6000)
                    .levelGround(7, 7, 7, 21)
                    .command("item replace entity @a hotbar.8 with scarlet:darkhold")
                    .suited()
                    .command("execute at @a run spawnpoint @a ~ ~ ~16")
                    .command("execute at @a run summon minecraft:cow ~ ~ ~16 {PersistenceRequired:1b,Rotation:[180f,0f]}")
                    // rooted where she would wake until her spirit is in it, rather than grazing off
                    .command("execute at @a run effect give @e[type=minecraft:cow,distance=..40] minecraft:slowness 120 9 true")
                    .select(Spell.DREAMWALK).playerCamera().cleanHud(true)
                    // choosing where to go
                    .roll("dreamwalk")
                    .film(6).tap().film(30)
                    .then(minecraft -> {
                        if (minecraft.gui.screen() != null) {
                            minecraft.gui.screen().keyPressed(new KeyEvent(InputConstants.KEY_1, 0, 0));
                        }
                    }, 0)
                    // sitting down cross-legged and rising, as the dark closes in
                    .cleanHud(false).orbit(3.4, 3.0, 30, 75, 6, 10, 0.9, 120)
                    .film(56)
                    // out through the eyes of the cow by where she would wake, looking back at the body she left
                    .dreamCamera().film(12)
                    .subjectBody().aimHeldAtSubject()
                    .command("effect clear @e[type=minecraft:cow]").film(14)
                    // running back to it, stopping short so the camera can come round her without passing through
                    .sprint(true).walk(true).film(34).walk(false).sprint(false)
                    .orbit(2.9, 2.5, 20, 80, 6, 12, 0.9, 110)
                    .film(110)
                    .cut()
                    .command("damage @e[type=scarlet:dream_body,limit=1] 1").film(40)
                    .command("item replace entity @a hotbar.8 with minecraft:air")
                    .select(Spell.CHAOS_BOLT);
            case "flare" -> s
                    .command("item replace entity @a armor.head with scarlet:witch_tiara")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .ensureUnsuited().face(0, 0)
                    .transparency(false)
                    .flare("flare_classic_front", 0).flare("flare_classic_left", 120).flare("flare_classic_right", 240)
                    .transparency(true)
                    .flare("flare_oit_front", 0).flare("flare_oit_left", 120)
                    .restoreTransparency();
            case "cast" -> s
                    .land()
                    .command("kill @e[type=minecraft:mannequin]")
                    .command("kill @e[type=minecraft:pig]")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .ensureUnsuited().face(0, 0)
                    .command("execute at @a run fill ~-3 ~ ~13 ~3 ~4 ~13 minecraft:polished_blackstone_bricks")
                    .command("execute at @a run summon minecraft:pig ~1 ~ ~8 {NoAI:1b,Rotation:[90f,0f]}")
                    .look(4.6, 62, 8, 1.3)
                    .hold(true).shot("cast_a", 2).shot("cast_b", 1).shot("cast_c", 1).shot("cast_d", 2).shot("cast_e", 3).hold(false)
                    .shot("cast_after", 10)
                    .look(2.3, 28, 2, 1.45).hold(true).shot("cast_close_a", 2).shot("cast_close_b", 1).shot("cast_close_c", 2).hold(false)
                    .look(3.4, -150, 10, 1.2).hold(true).shot("cast_back", 5).hold(false)
                    .suitUp().then(minecraft -> {
                    }, 40)
                    .look(4.6, 62, 8, 1.3).hold(true).shot("cast_suited_a", 3).shot("cast_suited_b", 2).hold(false)
                    .command("time set midnight").look(4.2, 48, 6, 1.3).hold(true).shot("cast_night", 6).hold(false).command("time set noon")
                    .playerCamera().hideHud(false).then(minecraft -> {
                    }, 30)
                    .hold(true).shot("first_person_a", 1).shot("first_person_b", 1).shot("first_person_c", 2).shot("first_person_d", 3).hold(false)
                    .shot("first_person_after", 14)
                    .wheel(true).wheelCursor(0, -40).shot("wheel_open", 6).wheelCursor(40, 34).shot("wheel_hover", 5).wheel(false)
                    .shot("wheel_closed", 6)
                    .hideHud(true);
            case "bolt" -> s
                    .land()
                    .command("kill @e[type=minecraft:mannequin]")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .ensureUnsuited().face(0, 0)
                    .look(5.0, 90, 4, 1.3)
                    .hold(true).shot("bolt_a", 3).shot("bolt_b", 2).shot("bolt_c", 2).hold(false).shot("bolt_after", 6)
                    .command("gamemode survival @a").playerCamera().hideHud(false).then(minecraft -> {
                    }, 10)
                    .hold(true).shot("hud_casting", 8).hold(false).shot("hud_after", 30)
                    .command("gamemode creative @a").hideHud(true);
            // where a blast leaves her when she casts on the ground and in the air, seen through the game's own third-person
            // views, as a player sees it
            case "levbolt" -> s
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=!minecraft:player]")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .command("gamemode survival @a")
                    .command("effect give @a minecraft:resistance 120 4 true")
                    .ensureUnsuited().face(90, 0).select(Spell.CHAOS_BOLT)
                    .camera(CameraType.THIRD_PERSON_BACK).then(minecraft -> {
                    }, 10)
                    .hold(true).shot("levbolt_ground_a", 1).shot("levbolt_ground_b", 0).shot("levbolt_ground_c", 0).hold(false).then(minecraft -> {
                    }, 10)
                    // up and climbing, then hovering
                    .jumpTap().jumpTap().then(minecraft -> {
                    }, 14)
                    .then(minecraft -> minecraft.options.keyJump.setDown(true), 20)
                    .then(minecraft -> minecraft.options.keyJump.setDown(false), 20)
                    .hold(true).shot("levbolt_air_a", 1).shot("levbolt_air_b", 0).shot("levbolt_air_c", 0).hold(false).then(minecraft -> {
                    }, 10)
                    .camera(CameraType.THIRD_PERSON_FRONT).then(minecraft -> {
                    }, 4)
                    .hold(true).shot("levbolt_air_front_a", 1).shot("levbolt_air_front_b", 0).shot("levbolt_air_front_c", 0).hold(false).then(minecraft -> {
                    }, 10)
                    // flying on
                    .camera(CameraType.THIRD_PERSON_BACK).walk(true).then(minecraft -> {
                    }, 12)
                    .hold(true).shot("levbolt_flying_a", 1).shot("levbolt_flying_b", 0).shot("levbolt_flying_c", 0).hold(false).walk(false).then(minecraft -> {
                    }, 10)
                    .jumpTap().jumpTap().then(minecraft -> {
                    }, 60)
                    .command("gamemode creative @a");
            case "gesture" -> s
                    .command("item replace entity @a armor.head with scarlet:witch_tiara")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .land().ensureUnsuited().playerCamera().hideHud(false)
                    .swing(0, 0, 0).face(0, 0).shot("gesture_rest", 20)
                    .swing(-0.6F, 0, 0).face(0, 0).shot("gesture_x_neg", 6)
                    .swing(0.6F, 0, 0).face(0, 0).shot("gesture_x_pos", 6)
                    .swing(0, 0.6F, 0).face(0, 0).shot("gesture_y_pos", 6)
                    .swing(0, -0.6F, 0).face(0, 0).shot("gesture_y_neg", 6)
                    .swing(0, 0, 0.6F).face(0, 0).shot("gesture_z_pos", 6)
                    .swing(0, 0, -0.6F).face(0, 0).shot("gesture_z_neg", 6)
                    .then(minecraft -> FirstPersonGestures.debugSwing = null, 2).hideHud(true);
            case "shield" -> s
                    .land()
                    .command("kill @e[type=minecraft:arrow]")
                    .command("kill @e[type=minecraft:mannequin]")
                    .command("kill @e[type=minecraft:pig]")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .command("effect give @a minecraft:resistance 120 4 true")
                    .ensureUnsuited().face(0, 0).select(Spell.CHAOS_SHIELD)
                    .look(3.4, 35, 6, 1.3)
                    .hold(true).shot("shield_raise", 1).shot("shield_open", 2).shot("shield_up", 12)
                    .transparency(true).shot("shield_oit", 4).transparency(false).shot("shield_classic", 4)
                    .look(3.0, 100, 4, 1.4).shot("shield_side", 4)
                    .look(2.6, 200, 6, 1.5).shot("shield_behind", 4)
                    .look(3.4, 35, 6, 1.3)
                    .command("execute at @a run summon minecraft:arrow ~0.3 ~1.4 ~7 {Motion:[0.0d,0.0d,-1.6d]}")
                    .shot("shield_deflect_a", 2).shot("shield_deflect_b", 1).shot("shield_deflect_c", 4)
                    .command("gamemode survival @a")
                    .command("execute at @a run damage @p 6 minecraft:mob_attack at ~ ~1.5 ~3")
                    .shot("shield_block_a", 0).shot("shield_block_b", 3)
                    .look(3.0, 160, 8, 1.3).shot("shield_back", 4)
                    .playerCamera().hideHud(false).shot("shield_first_person", 8)
                    .command("execute at @a run damage @p 6 minecraft:mob_attack at ~ ~1.5 ~3")
                    .shot("shield_first_person_hit", 0).hideHud(true)
                    .look(3.4, 35, 6, 1.3)
                    .command("execute at @a run damage @p 20 minecraft:mob_attack at ~ ~1.5 ~3")
                    .command("execute at @a run damage @p 20 minecraft:mob_attack at ~ ~1.5 ~3")
                    .command("execute at @a run damage @p 20 minecraft:mob_attack at ~ ~1.5 ~3")
                    .shot("shield_shatter_a", 0).shot("shield_shatter_b", 3).shot("shield_shatter_c", 5)
                    .hold(false)
                    .command("gamemode creative @a")
                    .command("effect give @a minecraft:instant_health 1 5 true")
                    .then(minecraft -> {
                    }, 70)
                    .suitUp().then(minecraft -> {
                    }, 40)
                    .look(3.4, 35, 6, 1.3).hold(true).shot("shield_suited", 12)
                    .command("time set midnight").shot("shield_night", 14).hold(false).command("time set noon")
                    .shot("shield_lowered", 8).restoreTransparency();
            case "levitate" -> s
                    .land()
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .command("gamemode survival @a")
                    .command("effect give @a minecraft:resistance 120 4 true")
                    .ensureUnsuited().face(0, 0)
                    .look(4.2, 40, 6, 1.2)
                    .jumpTap().jumpTap().shot("lift_a", 0).shot("lift_b", 3).shot("lift_c", 4)
                    .look(4.2, 40, 4, 1.4).shot("hover_a", 14).shot("hover_b", 10)
                    .look(3.2, 100, 2, 1.4).shot("hover_side", 6)
                    .walk(true).then(minecraft -> {
                    }, 10)
                    .look(4.6, 50, 4, 1.3).shot("lean", 0).walk(false)
                    .then(minecraft -> {
                    }, 14)
                    .playerCamera().hideHud(false).face(0, 55).shot("levitate_first_person", 8).face(0, 0).hideHud(true)
                    .jumpTap().jumpTap().look(4.2, 40, 6, 1.0).shot("descend", 10)
                    .then(minecraft -> {
                    }, 50)
                    .look(4.2, 40, 6, 1.0).shot("landed", 2)
                    .jumpTap().jumpTap().shot("double_tap_a", 3).shot("double_tap_b", 8)
                    .suitUp().then(minecraft -> {
                    }, 40)
                    .look(4.2, 40, 4, 1.4).shot("hover_suited", 8)
                    .command("time set midnight").shot("hover_night", 14).command("time set noon")
                    .sneak(true).then(minecraft -> {
                    }, 30)
                    .sneak(false).look(4.2, 40, 6, 1.0).shot("touch_down_a", 0).shot("touch_down_b", 4)
                    .command("gamemode creative @a");
            case "hex" -> s
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=!minecraft:player]")
                    .command("execute as @a run scarlet hex build nothing")
                    .command("time set noon")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    // cast from the middle of a block, with a line of gold under where the south wall will stand
                    .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5")
                    .command("execute at @a run fill ~-6 ~-1 ~24 ~6 ~-1 ~24 minecraft:gold_block")
                    .command("execute at @a run summon minecraft:pig ~3 ~ ~5 {NoAI:1b}")
                    .command("execute at @a run fill ~-4 ~ ~8 ~-1 ~3 ~8 minecraft:red_wool")
                    .command("execute at @a run fill ~1 ~ ~8 ~4 ~3 ~8 minecraft:lime_wool")
                    .command("execute at @a run fill ~-1 ~ ~-9 ~1 ~2 ~-9 minecraft:blue_wool")
                    .ensureUnsuited().face(0, 0).select(Spell.HEX)
                    .look(44, 25, 14, 1.0)
                    .tap().shot("hex_spread_a", 3).shot("hex_spread_b", 12).shot("hex_spread_c", 25)
                    .shot("hex_outside", 40)
                    .look(40, 70, 3, 2.0).shot("hex_outside_low", 4)
                    .look(75, 40, 58, 1.0).shot("hex_above", 4)
                    .look(95, 0, 4, 14.0).shot("hex_side_flat", 4)
                    .look(95, 90, 4, 14.0).shot("hex_side_corner", 4)
                    .look(160, 60, 10, 40.0).shot("hex_far", 4)
                    .look(14, 0, -60, 22.0).shot("hex_sky_inside", 4)
                    .look(5, 30, 10, 1.2).shot("hex_inside_third", 4)
                    .playerCamera().hideHud(false).shot("hex_inside", 8).hideHud(true)
                    // walking up to the wall from outside, view bobbing and all: its foot should stay on the gold line
                    .command("execute as @a at @s run tp @s ~ ~ ~31 180 30")
                    .then(minecraft -> {
                    }, 10)
                    .shot("hex_walk_still", 2)
                    .walk(true).shot("hex_walk_a", 4).shot("hex_walk_b", 3).shot("hex_walk_c", 3).shot("hex_walk_d", 3).walk(false)
                    .then(minecraft -> {
                    }, 10)
                    .command("execute as @a at @s run tp @s ~ ~ ~-28 0 0")
                    .hold(true).then(minecraft -> {
                    }, 40)
                    .hold(false).look(52, 25, 14, 1.0).shot("hex_grown", 20)
                    .command("item replace entity @a armor.head with minecraft:air")
                    .shot("hex_warning_a", 20).shot("hex_warning_b", 30)
                    .shot("hex_collapse_a", 55).shot("hex_collapse_b", 15).shot("hex_collapse_c", 15).shot("hex_gone", 30)
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]");
            // the chaos blast up close: in flight side on, three-quarters on and head on, as its caster sees it, bursting on a
            // wall and on a creature, the burn it leaves, and at night
            case "chaos" -> s
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=!minecraft:player]")
                    .command("time set noon")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                    .command("execute at @a run fill ~-7 ~ ~1 ~7 ~7 ~24 minecraft:air")
                    .command("execute at @a run fill ~-5 ~ ~16 ~5 ~5 ~16 minecraft:smooth_stone")
                    .ensureUnsuited().face(0, 0).select(Spell.CHAOS_BOLT).anchor()
                    .view(-5.0, 1.6, 4.5, 0.0, 1.4, 4.5)
                    .hold(true).shot("chaos_side_a", 2).shot("chaos_side_b", 1).shot("chaos_side_c", 1).hold(false).then(minecraft -> {
                    }, 30)
                    .view(-2.2, 2.3, -2.6, 0.0, 1.3, 7.0)
                    .hold(true).shot("chaos_three_quarter_a", 3).shot("chaos_three_quarter_b", 2).hold(false).then(minecraft -> {
                    }, 30)
                    // over the shoulder, as you usually see yourself: it leaves from the hand, never from behind
                    .playerCamera().camera(CameraType.THIRD_PERSON_BACK).hideHud(true)
                    .hold(true).shot("chaos_behind_a", 1).shot("chaos_behind_b", 1).shot("chaos_behind_c", 1).shot("chaos_behind_d", 1).hold(false)
                    .then(minecraft -> {
                    }, 30)
                    .view(0.6, 1.5, 10.0, 0.0, 1.4, 0.0)
                    .hold(true).shot("chaos_head_on_a", 3).shot("chaos_head_on_b", 1).shot("chaos_head_on_c", 1).hold(false).then(minecraft -> {
                    }, 30)
                    // bursting on the wall and burning it
                    .view(-3.2, 2.2, 12.0, 0.0, 1.4, 16.0)
                    .hold(true).then(minecraft -> {
                    }, 1).hold(false)
                    .shot("chaos_wall_a", 9).shot("chaos_wall_b", 1).shot("chaos_wall_c", 2).shot("chaos_wall_d", 3).shot("chaos_wall_e", 5)
                    .shot("chaos_wall_burn", 15).then(minecraft -> {
                    }, 30)
                    // and on a creature
                    .command("execute at @a run summon minecraft:pig ~ ~ ~7 {NoAI:1b,Invulnerable:1b}")
                    .view(-3.0, 1.8, 4.5, 0.0, 0.8, 7.0)
                    .hold(true).then(minecraft -> {
                    }, 1).hold(false)
                    .shot("chaos_creature_a", 4).shot("chaos_creature_b", 1).shot("chaos_creature_c", 2).shot("chaos_creature_d", 3)
                    .command("kill @e[type=minecraft:pig]")
                    // as its caster sees it
                    .playerCamera().hideHud(true)
                    .hold(true).shot("chaos_cast_a", 2).shot("chaos_cast_b", 1).shot("chaos_cast_c", 2).hold(false).then(minecraft -> {
                    }, 30)
                    // at night
                    .command("time set midnight")
                    .view(-5.0, 1.6, 4.5, 0.0, 1.4, 4.5)
                    .hold(true).shot("chaos_night_a", 2).shot("chaos_night_b", 2).hold(false).then(minecraft -> {
                    }, 30)
                    .command("time set noon")
                    .command("execute at @a run fill ~-5 ~ ~16 ~5 ~5 ~16 minecraft:air");
            // the Hex's wall: spreading, standing seen from far off, up close and edge-on, struck by a bolt, seen faintly from
            // inside, and flaring with static as the era changes
            case "wall" -> s
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=!minecraft:player]")
                    .command("execute as @a run scarlet hex build nothing")
                    .command("time set noon")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                    .ensureUnsuited().face(0, 0).select(Spell.HEX)
                    .look(44, 25, 14, 1.0)
                    .tap().shot("wall_spreading", 8).shot("wall_spreading_b", 14)
                    .shot("wall_outside", 60)
                    .look(80, 10, 8, 12.0).shot("wall_far", 4)
                    // out past the south wall, looking back at it from six blocks off, then from two, then along it
                    .command("execute as @a at @s run tp @s ~ ~ ~30 180 0")
                    .playerCamera().hideHud(true).shot("wall_close", 10)
                    .command("execute as @a at @s run tp @s ~ ~ ~-3.5")
                    .shot("wall_near", 8)
                    .face(250, 0).shot("wall_grazing", 6)
                    // a bolt through it
                    .face(180, 0).select(Spell.CHAOS_BOLT).tap().shot("wall_struck", 2).shot("wall_struck_after", 10)
                    // from inside, faint
                    .command("execute as @a at @s run tp @s ~ ~ ~-8 0 0")
                    .then(minecraft -> {
                    }, 40).shot("wall_inside", 4)
                    // back outside as the era changes: the whole wall flares with static
                    .command("execute as @a at @s run tp @s ~ ~ ~12 180 0")
                    .then(minecraft -> {
                    }, 40)
                    .remote(ShowrunnerPayload.ERA, 2).shot("wall_era_a", 1).shot("wall_era_b", 2)
                    .select(Spell.HEX)
                    .dispelHexes()
                    .command("execute as @a at @s run tp @s ~ ~ ~-30.5 0 0");
            case "mind" -> s
                    .land()
                    .dispelHexes()
                    .command("difficulty easy")
                    .command("kill @e[type=!minecraft:player]")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                    .command("execute at @a run fill ~-14 ~ ~-14 ~14 ~8 ~14 minecraft:air")
                    .ensureUnsuited().face(0, 0).select(Spell.MIND_CONTROL)
                    .look(7.5, 40, 12, 1.3)
                    // helmeted, so the sun doesn't set them alight, and summoned just before so they are still in front
                    .command("execute at @a run summon minecraft:zombie ~ ~ ~6 {PersistenceRequired:1b,Rotation:[180f,0f],"
                            + "equipment:{head:{id:\"minecraft:leather_helmet\",count:1}}}")
                    .command("execute at @a run summon minecraft:pig ~ ~ ~10 {PersistenceRequired:1b,NoAI:1b}")
                    // taking hold: tendrils into its head, a crown of light, its eyes kindling
                    .hold(true).shot("mind_reach", 4).shot("mind_seize", 6)
                    // the view dives in, looking back at your own body
                    .hideHud(false).then(minecraft -> {
                    }, 5).shot("mind_dive", 0).shot("mind_inside", 22)
                    .turnHeld(180.0F).shot("mind_turned", 4)
                    .walk(true).shot("mind_walk", 12).walk(false)
                    .attack().shot("mind_attack", 2).shot("mind_attack_after", 8)
                    // seen from outside while it is held: the thread from brow to brow
                    .look(9.0, 120, 14, 1.2).hideHud(true).shot("mind_held_outside", 6)
                    .hold(false).shot("mind_released", 2)
                    .look(4.5, 160, 10, 1.6).shot("mind_loyal", 20)
                    // a skeleton held looses its own arrows, once the spell has rested
                    .command("kill @e[type=!minecraft:player]").then(minecraft -> {
                    }, 180)
                    .playerCamera().face(0, 0)
                    .command("execute at @a run summon minecraft:skeleton ~ ~ ~5 {PersistenceRequired:1b,Rotation:[180f,0f],"
                            + "equipment:{head:{id:\"minecraft:iron_helmet\",count:1},mainhand:{id:\"minecraft:bow\",count:1}}}")
                    .hold(true).then(minecraft -> {
                    }, 22).turnHeld(180.0F).then(minecraft -> {
                    }, 4)
                    .attack().then(minecraft -> {
                    }, 2).look(6.0, 100, 10, 1.2).shot("mind_skeleton_shot", 3)
                    .hold(false).then(minecraft -> {
                    }, 10)
                    .command("kill @e[type=!minecraft:player]")
                    .command("difficulty peaceful");
            case "rune" -> s
                    .land()
                    .dispelHexes()
                    .command("difficulty easy")
                    .command("kill @e[type=!minecraft:player]")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                    .command("execute at @a run fill ~-14 ~ ~-14 ~14 ~8 ~14 minecraft:air")
                    .ensureUnsuited().face(0, 0).select(Spell.RUNE_TRAP)
                    // written onto the ground ahead, ring by ring and rune by rune
                    .face(0, 35).look(9.0, 35, 34, 0.0)
                    .tap().shot("rune_writing_a", 1).shot("rune_writing_b", 3).shot("rune_waiting", 14)
                    .look(4.0, 70, 22, 0.0).shot("rune_waiting_near", 2)
                    // something walks onto it, and it springs
                    .command("execute at @a run summon minecraft:zombie ~ ~ ~3 {PersistenceRequired:1b,"
                            + "equipment:{head:{id:\"minecraft:leather_helmet\",count:1}}}")
                    .look(7.0, 40, 16, 0.6).shot("rune_sprung", 2).shot("rune_binding", 8).shot("rune_held", 30)
                    .shot("rune_gone", 70)
                    // cast at a creature, it springs beneath it at once
                    .command("kill @e[type=!minecraft:player]")
                    // the player's own camera, so their new aim reaches the server
                    .playerCamera().face(0, 8).then(minecraft -> {
                    }, 90)
                    .command("execute at @a run summon minecraft:skeleton ~ ~ ~7 {PersistenceRequired:1b,Rotation:[180f,0f],"
                            + "equipment:{head:{id:\"minecraft:iron_helmet\",count:1}}}")
                    .look(8.0, 140, 18, 0.8).tap().shot("rune_snap_a", 4).shot("rune_snap_b", 6)
                    .command("kill @e[type=!minecraft:player]")
                    .command("difficulty peaceful");
            case "eject" -> s
                    .land()
                    .dispelHexes()
                    .command("difficulty easy")
                    .command("kill @e[type=!minecraft:player]")
                    .command("execute as @a run scarlet hex build nothing")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                    .command("execute at @a run fill ~-30 ~ ~-30 ~30 ~10 ~30 minecraft:air")
                    .ensureUnsuited().face(0, 0).select(Spell.HEX)
                    .tap().then(minecraft -> {
                    }, 90)
                    .command("execute at @a run summon minecraft:zombie ~ ~ ~6 {PersistenceRequired:1b,Rotation:[180f,0f],"
                            + "equipment:{head:{id:\"minecraft:leather_helmet\",count:1}}}")
                    // held up in scarlet light, then flung out through the wall
                    .look(9.0, 60, 12, 1.4)
                    .hold(true).shot("eject_lift", 4).shot("eject_held", 14)
                    .hold(false).shot("eject_flung", 3)
                    // the same again watched from outside the wall, once the view has settled out there
                    .command("execute at @a run summon minecraft:zombie ~ ~ ~6 {PersistenceRequired:1b,Rotation:[180f,0f],"
                            + "equipment:{head:{id:\"minecraft:leather_helmet\",count:1}}}")
                    .look(44.0, 75, 16, 4.0).then(minecraft -> {
                    }, 60)
                    .hold(true).shot("eject_outside_held", 14)
                    .hold(false).shot("eject_arc_a", 3).shot("eject_arc_b", 3).shot("eject_crossing", 2).shot("eject_after", 3).shot("eject_landed", 16)
                    .command("execute as @a run scarlet hex dispel").then(minecraft -> {
                    }, 90)
                    .command("kill @e[type=!minecraft:player]")
                    .command("difficulty peaceful");
            case "ejectcrash" -> s
                    .land()
                    .dispelHexes()
                    .command("difficulty easy")
                    .command("kill @e[type=!minecraft:player]")
                    .command("execute as @a run scarlet hex build nothing")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                    .command("execute at @a run fill ~-30 ~ ~-30 ~30 ~10 ~30 minecraft:air")
                    .ensureUnsuited().face(0, 0).select(Spell.HEX)
                    .tap().then(minecraft -> {
                    }, 90)
                    // someone in a room of planks open toward the caster, and a wall of stone bricks beyond it
                    .anchor()
                    .command("execute at @a run fill ~-3 ~ ~4 ~3 ~4 ~9 minecraft:oak_planks hollow")
                    .command("execute at @a run fill ~-2 ~1 ~4 ~2 ~3 ~4 minecraft:air")
                    .command("execute at @a run fill ~-5 ~ ~13 ~5 ~9 ~14 minecraft:stone_bricks")
                    .command("execute at @a run summon minecraft:zombie ~ ~1 ~6.5 {PersistenceRequired:1b,Rotation:[180f,0f],"
                            + "equipment:{head:{id:\"minecraft:leather_helmet\",count:1}}}")
                    .view(15.0, 5.0, 8.0, 0.0, 3.0, 10.0).logStanding("built").shot("crash_before", 6)
                    .hold(true).shot("crash_held", 14)
                    // flung out, through the back of the room and the wall beyond
                    .hold(false).shot("crash_a", 1).shot("crash_b", 2).shot("crash_c", 2).shot("crash_d", 3).shot("crash_e", 6)
                    .logStanding("thrown through")
                    // the Hex mends it all, from the edges in
                    .shot("crash_mending", 60).shot("crash_mended", 200)
                    .logStanding("mended")
                    .command("execute as @a run scarlet hex dispel").then(minecraft -> {
                    }, 90)
                    .command("kill @e[type=!minecraft:player]")
                    .command("difficulty peaceful");
            // out of a Hex and back in through where its caster parted the wall, which is no crossing over at all; from
            // outside, the rest of the wall seen from within through the opening; then out through the wall itself
            case "gate" -> s
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=!minecraft:player]")
                    .command("execute as @a run scarlet hex build nothing")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                    .command("execute at @a run fill ~-34 ~ ~-34 ~34 ~12 ~34 minecraft:air")
                    .command("execute at @a run fill ~-34 ~-1 ~-34 ~34 ~-1 ~34 minecraft:grass_block")
                    .ensureUnsuited().face(0, 0).select(Spell.HEX)
                    .tap().then(minecraft -> {
                    }, 90)
                    .anchor()
                    // up to the north wall, parted wide
                    .command("execute as @a at @s run tp @s ~ ~ ~-19 180 0")
                    .playerCamera().hideHud(true).then(minecraft -> {
                    }, 10)
                    .hold(true).then(minecraft -> {
                    }, 45)
                    .hold(false).shot("gate_parted", 4)
                    // out through it
                    .walk(true).shot("gate_out_a", 20).shot("gate_out_b", 5).shot("gate_out_c", 5).shot("gate_out_d", 10).walk(false)
                    // outside, looking back in through it
                    .face(0, 0).shot("gate_view_in", 10)
                    .view(0.0, 4.0, -42.0, 0.0, 3.0, 0.0).shot("gate_outside", 6)
                    .view(10.0, 3.0, -34.0, 0.0, 3.0, 0.0).shot("gate_outside_angle", 4)
                    .view(-14.0, 6.0, -46.0, 2.0, 2.0, 0.0).shot("gate_outside_far", 4)
                    // and back in through it
                    .playerCamera().shot("gate_back", 4)
                    .walk(true).shot("gate_in_a", 18).shot("gate_in_b", 5).shot("gate_in_c", 5).shot("gate_in_d", 10).walk(false)
                    // out through the wall itself, which is crossing over as ever
                    .place(0.0, 0.0, 19.0).face(0, 0).shot("wall_before", 6)
                    .walk(true).shot("wall_out_a", 22).shot("wall_out_b", 5).shot("wall_out_c", 5).shot("wall_out_d", 10).walk(false)
                    .command("execute as @a run scarlet hex dispel").then(minecraft -> {
                    }, 90);
            // a town raised in a desert and let fall the way a caster lets it, the crown taken off, then the home left
            // standing taken apart: what of the desert is not as it was, at each stage
            case "desert" -> s
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=!minecraft:player]")
                    .command("execute as @a run scarlet hex build town")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                    .command("execute at @a run fill ~-44 ~ ~-44 ~0 ~14 ~0 minecraft:air")
                    .command("execute at @a run fill ~1 ~ ~-44 ~44 ~14 ~0 minecraft:air")
                    .command("execute at @a run fill ~-44 ~ ~1 ~0 ~14 ~44 minecraft:air")
                    .command("execute at @a run fill ~1 ~ ~1 ~44 ~14 ~44 minecraft:air")
                    .command("execute at @a run fill ~-44 ~-4 ~-44 ~44 ~-2 ~44 minecraft:sandstone")
                    .command("execute at @a run fill ~-44 ~-1 ~-44 ~44 ~-1 ~44 minecraft:sand")
                    .command("execute at @a run fillbiome ~-48 ~-8 ~-48 ~48 ~24 ~48 minecraft:desert")
                    // dunes of loose sand, and a pit, for the town to cut down and fill in
                    .command("execute at @a run fill ~-20 ~ ~-20 ~-8 ~2 ~-8 minecraft:sand")
                    .command("execute at @a run fill ~-17 ~3 ~-17 ~-11 ~4 ~-11 minecraft:sand")
                    .command("execute at @a run fill ~5 ~ ~6 ~18 ~1 ~16 minecraft:sand")
                    .command("execute at @a run fill ~-6 ~ ~12 ~4 ~3 ~22 minecraft:sand")
                    .command("execute at @a run fill ~10 ~-3 ~-18 ~20 ~-1 ~-10 minecraft:air")
                    .command("execute at @a run fill ~-26 ~ ~4 ~-14 ~1 ~10 minecraft:sand")
                    .then(minecraft -> {
                    }, 40)
                    .anchor().snapshotGround()
                    .view(0.0, 70.0, 0.5, 0.0, 0.0, 0.0).shot("desert_before", 10)
                    .playerCamera().ensureUnsuited().face(0, 0).select(Spell.HEX)
                    .tap().then(minecraft -> {
                    }, 1400)
                    .logGround("built").view(0.0, 70.0, 0.5, 0.0, 0.0, 0.0).shot("desert_built", 10)
                    // the crown taken off: a warning, then the fall
                    .playerCamera().command("item replace entity @a armor.head with minecraft:air").then(minecraft -> {
                    }, 300)
                    .logGround("fallen").view(0.0, 70.0, 0.5, 0.0, 0.0, 0.0).shot("desert_fallen", 10)
                    .then(minecraft -> {
                    }, 640)
                    .logGround("home gone").view(0.0, 70.0, 0.5, 0.0, 0.0, 0.0).shot("desert_after", 10)
                    .view(20.0, 12.0, -30.0, 0.0, 0.0, 0.0).shot("desert_after_low", 6)
                    .playerCamera();
            // a caster's home raised in four places far apart, none of them remembered, the towns before them kept in
            // mind: each a different house from the last few
            case "newhomes" -> {
                s.land().dispelHexes()
                        .command("kill @e[type=!minecraft:player]")
                        .command("execute as @a run scarlet hex build home")
                        .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                        .command("item replace entity @a weapon.mainhand with minecraft:air")
                        .ensureUnsuited().face(0, 0).select(Spell.HEX);
                for (int i = 0; i < 4; i++) {
                    // ground of its own each time, wherever that is
                    s.command("execute as @a at @s run tp @s ~ 6 ~400 0 0").then(minecraft -> {
                            }, 20)
                            .command("execute at @a run fill ~-18 1 ~-18 ~18 3 ~18 minecraft:dirt")
                            .command("execute at @a run fill ~-18 4 ~-18 ~18 4 ~18 minecraft:grass_block")
                            .command("execute at @a run fill ~-18 5 ~-18 ~18 20 ~18 minecraft:air")
                            .command("execute as @a at @s align xz run tp @s ~0.5 5 ~0.5 0 0").then(minecraft -> {
                            }, 40)
                            .anchor().tap().then(minecraft -> {
                            }, 420)
                            .view(16.0, 9.0, -18.0, 0.0, 4.0, 0.0).shot("home_" + i, 6).playerCamera()
                            .dispelHexes().then(minecraft -> {
                            }, 20);
                }
            }
            // a town raised on a hillside: where a street climbs from one stretch to the next, steps of the road's own
            // colors, which change with the era like the rest of it
            case "slope" -> {
                s.land().dispelHexes()
                        .command("kill @e[type=!minecraft:player]")
                        .elsewhere()
                        .command("execute as @a run scarlet hex build town")
                        .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                        .command("item replace entity @a weapon.mainhand with minecraft:air")
                        .command("time set noon")
                        .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 90 0");
                for (int x = -44; x <= 44; x += 11) {
                    s.command("execute at @a run fill ~" + x + " ~ ~-44 ~" + Math.min(44, x + 10) + " ~30 ~44 minecraft:air");
                }
                // rising a block every four along z, from the north edge to the south, which the main street runs up
                for (int i = 1; i < 22; i++) {
                    int z0 = -44 + 4 * i;
                    s.command("execute at @a run fill ~-44 ~ ~" + z0 + " ~44 ~" + (i - 1) + " ~" + (z0 + 3) + " minecraft:grass_block");
                }
                s.command("execute as @a at @s run tp @s ~ ~11 ~ 90 0").then(minecraft -> {
                        }, 20)
                        .anchor().ensureUnsuited().select(Spell.HEX).playerCamera()
                        .tap().then(minecraft -> {
                        }, 1400)
                        .logSteps("built")
                        .view(-34.0, 26.0, 0.0, 6.0, 0.0, 0.0).shot("slope_side", 40)
                        .view(10.0, 6.0, -30.0, 10.0, 0.0, 6.0).shot("slope_street", 40)
                        .view(10.0, 14.0, 28.0, 10.0, 4.0, -6.0).shot("slope_street_down", 40)
                        .command("execute as @a run scarlet hex era present").then(minecraft -> {
                        }, 260)
                        .logSteps("present").view(10.0, 6.0, -30.0, 10.0, 0.0, 6.0).shot("slope_present", 40)
                        .playerCamera()
                        .dispelHexes().then(minecraft -> {
                        }, 20);
            }
            // mobs inside a Hex, rewritten as townspeople, and the names over their heads
            case "names" -> s
                    .land()
                    .dispelHexes()
                    .command("gamemode creative @a")
                    .command("difficulty easy")
                    .command("kill @e[type=!minecraft:player]")
                    .command("execute as @a run scarlet hex build nothing")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                    .command("execute at @a run fill ~-8 ~ ~-8 ~8 ~6 ~8 minecraft:air")
                    .ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera().hideHud(false)
                    .tap().then(minecraft -> {
                    }, 90)
                    .command("execute at @a run summon minecraft:creeper ~-2 ~ ~5 {PersistenceRequired:1b,NoAI:1b,Rotation:[180f,0f]}")
                    .command("execute at @a run summon minecraft:zombie ~0 ~ ~5 {PersistenceRequired:1b,NoAI:1b,Rotation:[180f,0f]}")
                    .command("execute at @a run summon minecraft:skeleton ~2 ~ ~5 {PersistenceRequired:1b,NoAI:1b,Rotation:[180f,0f]}")
                    .command("execute at @a run summon minecraft:zombie ~4 ~ ~5 {PersistenceRequired:1b,NoAI:1b,Rotation:[180f,0f],"
                            + "CustomName:\"Mr. Named\"}")
                    .then(minecraft -> {
                    }, 80)
                    .then(minecraft -> {
                        if (minecraft.level == null || minecraft.player == null) {
                            return;
                        }
                        for (Entity entity : minecraft.level.getEntities(minecraft.player, minecraft.player.getBoundingBox().inflate(12.0))) {
                            if (entity instanceof Mob) {
                                Scarlet.LOG.info("Showcase: the {} goes by {}, {}", BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath(),
                                        com.yashjit.scarlet.client.hex.ResidentsClient.nameOf(entity).getString(),
                                        com.yashjit.scarlet.client.hex.ResidentsClient.isResident(entity) ? "a townsperson" : "not a townsperson");
                            }
                        }
                    }, 2)
                    .face(0, 8).shot("names", 6)
                    .command("execute as @a run scarlet hex dispel").then(minecraft -> {
                    }, 20)
                    .command("kill @e[type=!minecraft:player]")
                    .command("difficulty peaceful");
            // in survival in their own Hex, Set Dressing beside the inventory: a television and a car taken from it with
            // clicks, for a little chaos energy each; then outside the Hex, where it is gone
            case "props" -> s
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=!minecraft:player]")
                    .command("gamemode survival @a")
                    .command("clear @a")
                    .command("execute as @a run scarlet hex build nothing")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera().hideHud(false)
                    .tap().then(minecraft -> {
                    }, 120)
                    .logCarried("before")
                    .inventory().then(minecraft -> {
                    }, 10).shot("props_panel", 4)
                    .clickProp(0).then(minecraft -> {
                    }, 20)
                    .clickProp(12).then(minecraft -> {
                    }, 20)
                    .logCarried("after a television and a car").shot("props_taken", 4)
                    .then(minecraft -> minecraft.gui.setScreen(null), 4)
                    .command("execute as @a at @s run tp @s ~ ~ ~40").then(minecraft -> {
                    }, 30)
                    .inventory().then(minecraft -> {
                    }, 10).shot("props_outside", 4)
                    .clickProp(0).then(minecraft -> {
                    }, 20)
                    .logCarried("after a click outside the Hex")
                    .then(minecraft -> minecraft.gui.setScreen(null), 4)
                    .command("gamemode creative @a")
                    .command("execute as @a run scarlet hex dispel").then(minecraft -> {
                    }, 20);
            // what a caster takes out of thin air in their Hex: carried out past its wall and back in before it goes;
            // carried out and kept out until it goes; dropped outside it; and a refrigerator put down inside, then
            // broken, and another left standing as the Hex falls
            case "hexmade" -> s
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=!minecraft:player]")
                    .command("gamemode survival @a")
                    .command("clear @a")
                    .command("execute as @a run scarlet hex build nothing")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                    .command("execute at @a run fill ~-4 ~ ~-4 ~4 ~4 ~6 minecraft:air")
                    .command("execute at @a run fill ~-4 ~-1 ~-4 ~4 ~-1 ~6 minecraft:stone")
                    .anchor()
                    .ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera().hideHud(false)
                    .tap().then(minecraft -> {
                    }, 120)
                    .inventory().then(minecraft -> {
                    }, 10)
                    .clickProp(0).then(minecraft -> {
                    }, 10)
                    .clickProp(0).then(minecraft -> {
                    }, 10)
                    .logHexMade("two televisions taken").shot("hexmade_inside", 4)
                    .then(minecraft -> minecraft.gui.setScreen(null), 4)
                    .command("execute as @a at @s run tp @s ~ ~ ~100").then(minecraft -> {
                    }, 12)
                    .logHexMade("a moment past the wall").shot("hexmade_glitching", 1)
                    .command("execute as @a at @s run tp @s ~ ~ ~-100").then(minecraft -> {
                    }, 20)
                    .logHexMade("back inside in time")
                    .command("execute as @a at @s run tp @s ~ ~ ~100").then(minecraft -> {
                    }, 60)
                    .logHexMade("kept outside")
                    .command("execute as @a at @s run tp @s ~ ~ ~-100").then(minecraft -> {
                    }, 10)
                    // one thrown down outside the wall
                    .inventory().then(minecraft -> {
                    }, 10)
                    .clickProp(0).then(minecraft -> {
                    }, 10)
                    .then(minecraft -> minecraft.gui.setScreen(null), 4)
                    .command("execute as @a at @s run tp @s ~ ~ ~100").then(minecraft -> {
                    }, 2)
                    .dropHeld().then(minecraft -> {
                    }, 4)
                    .logHexMade("thrown down outside")
                    .then(minecraft -> {
                    }, 20)
                    .logHexMade("a moment after")
                    .command("execute as @a at @s run tp @s ~ ~ ~-100").then(minecraft -> {
                    }, 10)
                    // a refrigerator put down inside and broken, then another put down and left as the Hex falls
                    .inventory().then(minecraft -> {
                    }, 10)
                    .clickProp(6).then(minecraft -> {
                    }, 10)
                    .clickProp(6).then(minecraft -> {
                    }, 10)
                    .then(minecraft -> minecraft.gui.setScreen(null), 4)
                    .face(0, 30).useBlock(0, -1, 3).then(minecraft -> {
                    }, 10)
                    .logHexMade("a refrigerator put down")
                    .command("execute at @a run setblock ~ ~ ~3 minecraft:air destroy").then(minecraft -> {
                    }, 10)
                    .logHexMade("that refrigerator broken")
                    .command("kill @e[type=minecraft:item]")
                    .useBlock(0, -1, 3).then(minecraft -> {
                    }, 10)
                    .command("execute as @a run scarlet hex dispel").then(minecraft -> {
                    }, 260)
                    .logHexMade("the Hex fallen")
                    .command("gamemode creative @a");
            // a refrigerator that keeps things and spills them when broken, a range that cooks, a clock that tells the
            // time, and a car driven off over a step and round, then got out of
            case "appliances" -> s
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=!minecraft:player]")
                    .command("gamemode survival @a")
                    .command("clear @a")
                    .command("time set 13000")
                    .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                    .command("execute at @a run fill ~-8 ~ ~-3 ~8 ~5 ~30 minecraft:air")
                    .command("execute at @a run fill ~-8 ~-1 ~-3 ~8 ~-1 ~30 minecraft:oak_planks")
                    .anchor()
                    .command("execute at @a run setblock ~-2 ~ ~3 scarlet:refrigerator[half=lower,facing=north]")
                    .command("execute at @a run setblock ~-2 ~1 ~3 scarlet:refrigerator[half=upper,facing=north]")
                    .command("execute at @a run setblock ~0 ~ ~3 scarlet:stove[facing=north]")
                    .command("execute at @a run setblock ~2 ~1 ~4 minecraft:stone_bricks")
                    .command("execute at @a run setblock ~2 ~1 ~3 scarlet:wall_clock[facing=north]")
                    .command("execute at @a run item replace block ~-2 ~ ~3 container.0 with minecraft:apple 5")
                    .command("execute at @a run item replace block ~-2 ~ ~3 container.4 with minecraft:milk_bucket")
                    .face(0, 25).then(minecraft -> {
                    }, 10)
                    .useBlock(-2, 0, 3).then(minecraft -> {
                    }, 10).shot("fridge_open", 4)
                    .then(minecraft -> minecraft.gui.setScreen(null), 4)
                    // the range turned on with an empty hand, then raw beef held to it
                    .useBlock(0, 0, 3).then(minecraft -> {
                    }, 6)
                    .command("item replace entity @a weapon.mainhand with minecraft:beef 3")
                    .useBlock(0, 0, 3).then(minecraft -> {
                    }, 6)
                    .useBlock(0, 0, 3).then(minecraft -> {
                    }, 6)
                    .logCarried("after cooking").shot("stove_cooking", 2)
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .useBlock(2, 1, 3).then(minecraft -> {
                    }, 4).shot("clock_time", 4)
                    .command("kill @e[type=minecraft:item]").then(minecraft -> {
                    }, 4)
                    .command("execute at @a run setblock ~-2 ~ ~3 minecraft:air destroy").then(minecraft -> {
                    }, 20)
                    .logDropped("the refrigerator broken")
                    .command("kill @e[type=minecraft:item]")
                    // the car, a step across its way
                    .command("execute at @a run fill ~-4 ~ ~15 ~4 ~ ~16 minecraft:stone_bricks")
                    .command("execute at @a run summon scarlet:parked_car ~ ~ ~7 {Rotation:[0f,0f]}").then(minecraft -> {
                    }, 10)
                    .face(0, 10).getInCar().then(minecraft -> {
                    }, 10).logCar("got in")
                    .view(-4.5, 2.0, 7.0, 0.0, 0.9, 7.0).shot("car_seated", 4).playerCamera().shot("car_seated_view", 4)
                    .walk(true).then(minecraft -> {
                    }, 30).logCar("driving off").shot("car_driving", 2)
                    .then(minecraft -> {
                    }, 25).logCar("over the step")
                    .then(minecraft -> minecraft.options.keyLeft.setDown(true), 30).logCar("turning left")
                    .then(minecraft -> minecraft.options.keyLeft.setDown(false), 0).walk(false).then(minecraft -> {
                    }, 40).logCar("rolled to a stop")
                    .view(-8.0, 6.0, 0.0, 0.0, 1.0, 14.0).shot("car_parked_again", 4).playerCamera()
                    .then(minecraft -> minecraft.options.keyShift.setDown(true), 4).then(minecraft -> minecraft.options.keyShift.setDown(false), 10)
                    .logCar("got out")
                    .command("gamemode creative @a")
                    .command("time set noon");
            // where a caster's home rises: not a house along the street from them but the one they stand in; around them
            // on open land; around them again on the ground that town stood on, away from its home; that new home back
            // when cast at again; and the first one back when cast a few steps from it
            case "homefeet" -> {
                s.land().dispelHexes()
                        .command("kill @e[type=!minecraft:player]")
                        .elsewhere()
                        .command("execute as @a run scarlet hex forget")
                        .command("execute as @a run scarlet hex build town")
                        .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                        .command("item replace entity @a weapon.mainhand with minecraft:air")
                        .command("time set noon")
                        .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0");
                for (int x = -48; x <= 48; x += 12) {
                    s.command("execute at @a run fill ~" + x + " ~ ~-48 ~" + Math.min(48, x + 11) + " ~14 ~48 minecraft:air");
                }
                s.command("execute at @a run fill ~-48 ~-1 ~-48 ~48 ~-1 ~48 minecraft:grass_block")
                        // a little house of planks along the street from them, its door toward them
                        .command("execute at @a run fill ~-14 ~ ~6 ~-8 ~4 ~12 minecraft:oak_planks hollow")
                        .command("execute at @a run fill ~-8 ~ ~9 ~-8 ~1 ~9 minecraft:air")
                        .ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera()
                        .anchor().tap().then(minecraft -> {
                        }, 120).logHome("a house along the street from them")
                        .dispelHexes().then(minecraft -> {
                        }, 40)
                        .command("execute as @a run scarlet hex forget")
                        .place(-11.0, 0.0, 9.0).face(90, 0).then(minecraft -> {
                        }, 20)
                        .anchor().tap().then(minecraft -> {
                        }, 120).logHome("standing in that house")
                        .dispelHexes().then(minecraft -> {
                        }, 40)
                        .command("execute as @a run scarlet hex forget")
                        .command("execute at @a run fill ~-14 ~ ~6 ~-8 ~4 ~12 minecraft:air")
                        // open land, then twenty blocks along on the ground that town stood on
                        .place(11.0, 0.0, -9.0).face(0, 0).then(minecraft -> {
                        }, 20)
                        .anchor().tap().then(minecraft -> {
                        }, 120).logHome("on open land").then(minecraft -> {
                        }, 340)
                        .dispelHexes().then(minecraft -> {
                        }, 40)
                        .place(20.0, 0.0, 0.0).face(0, 0).then(minecraft -> {
                        }, 20)
                        .anchor().tap().then(minecraft -> {
                        }, 120).logHome("on that town's ground, twenty blocks from its home").then(minecraft -> {
                        }, 340)
                        .dispelHexes().then(minecraft -> {
                        }, 40)
                        .place(0.0, 0.0, 0.0).face(0, 0).then(minecraft -> {
                        }, 20)
                        .tap().then(minecraft -> {
                        }, 120).logHome("there again").then(minecraft -> {
                        }, 340)
                        .dispelHexes().then(minecraft -> {
                        }, 40)
                        .place(-17.0, 0.0, 0.0).face(0, 0).then(minecraft -> {
                        }, 20)
                        .anchor().tap().then(minecraft -> {
                        }, 120).logHome("three steps from the first home")
                        .dispelHexes().then(minecraft -> {
                        }, 40)
                        .command("execute as @a run scarlet hex forget");
            }
            // a Hex cast at its new size, grown by holding the cast, then taken to its largest and let fall: how big it is,
            // how much of its town stands, and how long the server's ticks take all the while
            case "bighex" -> {
                s.land().dispelHexes()
                        .command("kill @e[type=!minecraft:player]")
                        .elsewhere()
                        .command("execute as @a run scarlet hex forget")
                        .command("execute as @a run scarlet hex build town")
                        .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                        .command("item replace entity @a weapon.mainhand with minecraft:air")
                        .command("time set noon")
                        .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0");
                for (int x = -90; x <= 90; x += 19) {
                    s.command("execute at @a run fill ~" + x + " ~ ~-90 ~" + Math.min(90, x + 18) + " ~9 ~90 minecraft:air");
                }
                s.command("execute at @a run fill ~-90 ~-1 ~-90 ~90 ~-1 ~90 minecraft:grass_block")
                        .command("execute at @a run fill ~-90 ~-2 ~-90 ~90 ~-2 ~90 minecraft:dirt")
                        .anchor().ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera().hideHud(false)
                        .tap().then(minecraft -> {
                        }, 520).logHexSize("cast")
                        .view(0.0, 120.0, 1.0, 0.0, 0.0, 0.0).shot("bighex_cast", 40).playerCamera()
                        .hold(true).then(minecraft -> {
                        }, 60).hold(false).logHexSize("grown by holding the cast for three seconds")
                        .command("execute as @a run scarlet hex size 576").then(minecraft -> {
                        }, 200).logHexSize("at its largest")
                        .then(minecraft -> {
                        }, 400).logHexSize("its town going up").shot("bighex_hud", 4)
                        .view(0.0, 220.0, 1.0, 0.0, 0.0, 0.0).shot("bighex_largest", 40).playerCamera()
                        .command("execute as @a run scarlet hex dispel").then(minecraft -> {
                        }, 240).logHexSize("falling")
                        .then(minecraft -> {
                        }, 240).logHexSize("falling further")
                        .then(minecraft -> {
                        }, 300).logHexSize("fallen")
                        .then(minecraft -> {
                        }, 700).logHexSize("its home gone too")
                        .command("execute as @a run scarlet hex forget");
            }
            // a caster working their Hex as players do: cast, grown to its full size by holding the cast, drawn in by holding
            // it crouched, and let fall; how fast its town goes up and comes down meanwhile, and how its wall moves
            case "realtime" -> {
                s.land().dispelHexes()
                        .command("kill @e[type=!minecraft:player]")
                        .elsewhere()
                        .command("execute as @a run scarlet hex forget")
                        .command("execute as @a run scarlet hex build town")
                        .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                        .command("item replace entity @a weapon.mainhand with minecraft:air")
                        .command("time set noon")
                        .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                        .anchor().ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera().hideHud(false)
                        .tap().then(minecraft -> {
                        }, 40)
                        // its home up and the Hex burst out of it, for holding the cast again to grow it
                        .until(minecraft -> {
                            IntegratedServer server = minecraft.getSingleplayerServer();
                            if (server == null || minecraft.player == null) {
                                return true;
                            }
                            Hex hex = HexData.of(server.overworld()).byCaster(minecraft.player.getUUID());
                            return hex == null || hex.phase() != Hex.Phase.FOUNDING;
                        }, 1200).then(minecraft -> {
                        }, 40).logHexSize("cast, its home up").startProfile().hold(true);
                for (int k = 1; k <= 12; k++) {
                    s.then(minecraft -> {
                    }, 20).logHexSize("growing, " + k + " s on");
                }
                s.hold(false);
                for (int k = 1; k <= 30; k++) {
                    s.then(minecraft -> {
                    }, 20).logHexSize("grown, " + k + " s on");
                }
                s.shot(name + "_grown", 2).sneak(true).hold(true);
                for (int k = 1; k <= 12; k++) {
                    s.then(minecraft -> {
                    }, 20).logHexSize("drawn in for " + k + " s");
                }
                s.hold(false).sneak(false);
                for (int k = 1; k <= 10; k++) {
                    s.then(minecraft -> {
                    }, 20).logHexSize("let go, " + k + " s on");
                }
                s.command("execute as @a run scarlet hex dispel");
                for (int k = 1; k <= 30; k++) {
                    s.then(minecraft -> {
                    }, 20).logHexSize("falling, " + k + " s on");
                }
                s.saveProfile("sw_town").command("execute as @a run scarlet hex forget");
            }
            // the Hex drawn in through its caster's home, in a town and in an orchard: the home let go to step back through
            // the eras on its own and come apart, none of it raised again while the wall stands across its lot, and the
            // home back up once the Hex is grown back over it, whether it had all gone or still stood
            case "shrinkhome", "shrinkorchard" -> {
                s.land().dispelHexes()
                        .command("kill @e[type=!minecraft:player]")
                        .elsewhere()
                        .command("execute as @a run scarlet hex forget")
                        .command("execute as @a run scarlet hex build " + (name.equals("shrinkorchard") ? "orchard" : "town"))
                        .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                        .command("item replace entity @a weapon.mainhand with minecraft:air")
                        .command("time set noon")
                        .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0");
                for (int x = -48; x <= 48; x += 12) {
                    s.command("execute at @a run fill ~" + x + " ~ ~-48 ~" + Math.min(48, x + 11) + " ~14 ~48 minecraft:air");
                }
                s.command("execute at @a run fill ~-48 ~-1 ~-48 ~48 ~-1 ~48 minecraft:grass_block")
                        .anchor().ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera().hideHud(false)
                        .tap().then(minecraft -> {
                        }, 520).logRemnants("cast")
                        .view(-17.0, 10.0, -17.0, 0.0, 3.0, 0.0).shot(name + "_cast", 10).playerCamera()
                        // magic in the Hex, in its era like everything else
                        .select(Spell.CHAOS_SHIELD).look(3.4, 35, 6, 1.3).hold(true).shot(name + "_magic", 14).hold(false).playerCamera()
                        .select(Spell.HEX)
                        .command("execute as @a run scarlet hex size 10").then(minecraft -> {
                        }, 40).logRemnants("drawn in through its home")
                        .view(-17.0, 10.0, -17.0, 0.0, 3.0, 0.0).shot(name + "_let_go", 10).shot(name + "_eras_a", 40).shot(name + "_eras_b", 40)
                        .shot(name + "_eras_c", 40).then(minecraft -> {
                        }, 60).logRemnants("the wall settled across its lot")
                        .shot(name + "_going", 60).then(minecraft -> {
                        }, 160).logRemnants("going part by part").shot(name + "_gone", 140).logRemnants("gone")
                        .playerCamera()
                        .command("execute as @a run scarlet hex size 72").then(minecraft -> {
                        }, 120).logRemnants("grown back over its lot")
                        .then(minecraft -> {
                        }, 400).logRemnants("its home back up")
                        .view(-17.0, 10.0, -17.0, 0.0, 3.0, 0.0).shot(name + "_back", 10).playerCamera()
                        // drawn in over it again, then grown back over it before it has gone
                        .command("execute as @a run scarlet hex size 10").then(minecraft -> {
                        }, 120).logRemnants("drawn in again")
                        .command("execute as @a run scarlet hex size 72").then(minecraft -> {
                        }, 60).logRemnants("grown back while it still stood")
                        .then(minecraft -> {
                        }, 400).logRemnants("up again")
                        .dispelHexes()
                        .command("execute as @a run scarlet hex forget");
            }
            // a town, and then an orchard, on land with a cliff up to a plateau to the north and a river to the south: its
            // streets laid along the land, climbing the cliff and bridging the river
            case "bridges", "bridgelanes" -> {
                s.land().dispelHexes()
                        .command("kill @e[type=!minecraft:player]")
                        .elsewhere()
                        .command("execute as @a run scarlet hex forget")
                        .command("execute as @a run scarlet hex build " + (name.equals("bridgelanes") ? "orchard" : "town"))
                        .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                        .command("item replace entity @a weapon.mainhand with minecraft:air")
                        .command("time set noon")
                        .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0");
                for (int x = -64; x <= 64; x += 8) {
                    int x1 = Math.min(64, x + 7);
                    s.command("execute at @a run fill ~" + x + " ~ ~-64 ~" + x1 + " ~24 ~64 minecraft:air")
                            .command("execute at @a run fill ~" + x + " ~-6 ~-64 ~" + x1 + " ~-2 ~64 minecraft:dirt")
                            .command("execute at @a run fill ~" + x + " ~-1 ~-64 ~" + x1 + " ~-1 ~64 minecraft:grass_block")
                            // the plateau, its cliff facing south
                            .command("execute at @a run fill ~" + x + " ~ ~-64 ~" + x1 + " ~10 ~-26 minecraft:stone")
                            .command("execute at @a run fill ~" + x + " ~11 ~-64 ~" + x1 + " ~11 ~-26 minecraft:grass_block")
                            // the river, east to west
                            .command("execute at @a run fill ~" + x + " ~-5 ~16 ~" + x1 + " ~-1 ~24 minecraft:water");
                }
                s.anchor().ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera().hideHud(false)
                        .tap().then(minecraft -> {
                        }, 700).logHexSize("built").logSteps("its streets")
                        .command("execute as @a run scarlet hex era 1980s").then(minecraft -> {
                        }, 200)
                        .view(0.0, 80.0, 1.0, 0.0, 0.0, 0.0).shot(name + "_above", 40)
                        .view(24.0, 9.0, 36.0, 0.0, -1.0, 20.0).shot(name + "_river", 20)
                        .view(26.0, 14.0, -4.0, 0.0, 6.0, -26.0).shot(name + "_cliff", 20)
                        // along the river, low, at a bridge either side
                        .view(46.0, 1.5, 20.0, 29.0, 0.0, 20.0).shot(name + "_bridge_east", 20)
                        .view(-46.0, 1.5, 20.0, -29.0, 0.0, 20.0).shot(name + "_bridge_west", 20)
                        .playerCamera()
                        .dispelHexes()
                        .command("execute as @a run scarlet hex forget");
            }
            // a town on land with a ridge of rock across it to the north, a canyon to the south, a lake to the east and a
            // pit in the middle: its streets going through the ridge in tunnels, over the canyon and the lake on bridges,
            // and over the pit on ground capped over it
            case "tunnels" -> {
                s.land().dispelHexes()
                        .command("kill @e[type=!minecraft:player]")
                        .elsewhere()
                        .command("execute as @a run scarlet hex forget")
                        .command("execute as @a run scarlet hex build town")
                        .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                        .command("item replace entity @a weapon.mainhand with minecraft:air")
                        .command("time set noon")
                        .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0");
                for (int x = -72; x <= 72; x += 8) {
                    int x1 = Math.min(72, x + 7);
                    s.command("execute at @a run fill ~" + x + " ~ ~-72 ~" + x1 + " ~30 ~72 minecraft:air")
                            .command("execute at @a run fill ~" + x + " ~-24 ~-72 ~" + x1 + " ~-7 ~72 minecraft:stone")
                            .command("execute at @a run fill ~" + x + " ~-6 ~-72 ~" + x1 + " ~-2 ~72 minecraft:dirt")
                            .command("execute at @a run fill ~" + x + " ~-1 ~-72 ~" + x1 + " ~-1 ~72 minecraft:grass_block")
                            // the ridge, east to west
                            .command("execute at @a run fill ~" + x + " ~ ~-44 ~" + x1 + " ~16 ~-22 minecraft:stone")
                            .command("execute at @a run fill ~" + x + " ~17 ~-44 ~" + x1 + " ~17 ~-22 minecraft:grass_block")
                            // the canyon, east to west
                            .command("execute at @a run fill ~" + x + " ~-20 ~26 ~" + x1 + " ~-1 ~40 minecraft:air");
                }
                // the lake to the east, and the pit in the middle of a block
                s.command("execute at @a run fill ~40 ~-4 ~-12 ~72 ~-1 ~16 minecraft:water")
                        .command("execute at @a run fill ~10 ~-14 ~6 ~15 ~-1 ~11 minecraft:air");
                s.anchor().ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera().hideHud(false)
                        .tap().then(minecraft -> {
                        }, 900).logHexSize("built").logSteps("its streets")
                        .command("execute as @a run scarlet hex era 1980s").then(minecraft -> {
                        }, 200)
                        .view(0.0, 95.0, 1.0, 0.0, 0.0, 0.0).shot(name + "_above", 40)
                        .view(29.0, 3.0, -8.0, 29.0, 2.0, -40.0).shot(name + "_ridge", 20)
                        .view(29.0, 2.5, -20.0, 29.0, 2.0, -40.0).shot(name + "_inside", 20)
                        .view(54.0, -12.0, 33.0, 29.0, -6.0, 33.0).shot(name + "_canyon", 20)
                        .view(54.0, 6.0, 30.0, 40.0, 0.0, 2.0).shot(name + "_lake", 20)
                        .view(4.0, 14.0, 24.0, 12.0, 0.0, 8.0).shot(name + "_pit", 20)
                        .playerCamera()
                        .dispelHexes()
                        .command("execute as @a run scarlet hex forget");
            }
            // a big town on land with a pond to the east, a cliff falling away to the west and a steep slope up to the
            // north: what it makes of the lots there that won't take a house, and the courts, groves and filling stations
            // here and there among the houses
            case "grounds" -> {
                s.land().dispelHexes()
                        .command("kill @e[type=!minecraft:player]")
                        .elsewhere()
                        .command("execute as @a run scarlet hex forget")
                        .command("execute as @a run scarlet hex build town")
                        .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                        .command("item replace entity @a weapon.mainhand with minecraft:air")
                        .command("time set noon")
                        .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0");
                for (int x = -104; x <= 104; x += 8) {
                    int x1 = Math.min(104, x + 7);
                    for (int[] z : new int[][] {{-104, 0}, {1, 104}}) {
                        s.command("execute at @a run fill ~" + x + " ~ ~" + z[0] + " ~" + x1 + " ~30 ~" + z[1] + " minecraft:air")
                                .command("execute at @a run fill ~" + x + " ~-6 ~" + z[0] + " ~" + x1 + " ~-2 ~" + z[1] + " minecraft:dirt")
                                .command("execute at @a run fill ~" + x + " ~-1 ~" + z[0] + " ~" + x1 + " ~-1 ~" + z[1] + " minecraft:grass_block");
                    }
                }
                // the slope, a block up for every block north, and level again at its top
                for (int z = -34; z >= -104; z--) {
                    int rise = Math.min(22, -34 - z);
                    s.command("execute at @a run fill ~-104 ~ ~" + z + " ~104 ~" + (rise - 1) + " ~" + z + " minecraft:dirt")
                            .command("execute at @a run fill ~-104 ~" + rise + " ~" + z + " ~104 ~" + rise + " ~" + z + " minecraft:grass_block");
                }
                // the cliff, and the pond
                for (int z = -30; z <= 104; z += 8) {
                    int z1 = Math.min(104, z + 7);
                    s.command("execute at @a run fill ~-104 ~-24 ~" + z + " ~-40 ~-1 ~" + z1 + " minecraft:air");
                }
                s.command("execute at @a run fill ~28 ~-4 ~16 ~44 ~-1 ~34 minecraft:water");
                s.anchor().ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera().hideHud(false)
                        .tap().then(minecraft -> {
                        }, 600).logHexSize("cast")
                        .command("execute as @a run scarlet hex size 100");
                for (int k = 1; k <= 10; k++) {
                    s.then(minecraft -> {
                    }, 100).logHexSize("grown, " + 5 * k + " s on");
                }
                s.logLots("its lots")
                        .command("execute as @a run scarlet hex era 1970s").then(minecraft -> {
                        }, 200)
                        .hideHud(true)
                        .view(0.0, 150.0, 1.0, 0.0, 0.0, 0.0).shot(name + "_above", 60)
                        .view(36.0, 18.0, 52.0, 36.0, 0.0, 25.0).shot(name + "_pond", 30)
                        .view(-20.0, 16.0, 30.0, -44.0, -4.0, 10.0).shot(name + "_cliff", 30)
                        .view(10.0, 18.0, -14.0, 10.0, 12.0, -50.0).shot(name + "_slope", 30);
                for (String use : new String[] {"pond", "lookout", "terraces", "court", "grove", "gas_station", "garden"}) {
                    s.shotLot(use, 0, name + "_" + use);
                }
                s.shotLot("terraces", 1, name + "_terraces_b").shotLot("court", 5, name + "_court_b").shotLot("grove", 2, name + "_grove_b")
                        .hideHud(false)
                        .playerCamera()
                        .dispelHexes()
                        .command("execute as @a run scarlet hex forget");
            }
            // an orchard raised on clear land, for its plots to be the greenhouses, coops, pumpkin patches and beehives
            // that now and then go up in place of fruit trees
            case "orchardplots" -> {
                s.land().dispelHexes()
                        .command("kill @e[type=!minecraft:player]")
                        .elsewhere()
                        .command("execute as @a run scarlet hex forget")
                        .command("execute as @a run scarlet hex build orchard")
                        .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                        .command("item replace entity @a weapon.mainhand with minecraft:air")
                        .command("time set noon")
                        .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0");
                for (int x = -72; x <= 72; x += 8) {
                    int x1 = Math.min(72, x + 7);
                    for (int[] z : new int[][] {{-72, 0}, {1, 72}}) {
                        s.command("execute at @a run fill ~" + x + " ~ ~" + z[0] + " ~" + x1 + " ~30 ~" + z[1] + " minecraft:air")
                                .command("execute at @a run fill ~" + x + " ~-6 ~" + z[0] + " ~" + x1 + " ~-2 ~" + z[1] + " minecraft:dirt")
                                .command("execute at @a run fill ~" + x + " ~-1 ~" + z[0] + " ~" + x1 + " ~-1 ~" + z[1] + " minecraft:grass_block");
                    }
                }
                s.anchor().ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera().hideHud(false)
                        .tap().then(minecraft -> {
                        }, 400)
                        .command("execute as @a run scarlet hex size 70").then(minecraft -> {
                        }, 900).logHexSize("grown")
                        .command("execute as @a run scarlet hex era 1970s").then(minecraft -> {
                        }, 200)
                        .hideHud(true)
                        .view(0.0, 110.0, 1.0, 0.0, 0.0, 0.0).shot(name + "_above", 60)
                        .view(45.0, 30.0, 45.0, 0.0, 0.0, 0.0).shot(name + "_southeast", 30)
                        .view(-45.0, 30.0, 45.0, 0.0, 0.0, 0.0).shot(name + "_southwest", 30)
                        .view(45.0, 30.0, -45.0, 0.0, 0.0, 0.0).shot(name + "_northeast", 30)
                        .view(-45.0, 30.0, -45.0, 0.0, 0.0, 0.0).shot(name + "_northwest", 30)
                        .hideHud(false)
                        .playerCamera()
                        .dispelHexes()
                        .command("execute as @a run scarlet hex forget");
            }
            // townspeople turning up about a town by day, at home and out on its streets and lawns, a few about anyone at
            // most; and as night falls, nothing coming out of the dark onto its roofs
            case "arrivals" -> {
                s.land().dispelHexes()
                        .command("kill @e[type=!minecraft:player]")
                        .elsewhere()
                        .command("execute as @a run scarlet hex forget")
                        .command("execute as @a run scarlet hex build town")
                        .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                        .command("item replace entity @a weapon.mainhand with minecraft:air")
                        .command("time set noon")
                        .command("difficulty normal")
                        .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0");
                for (int x = -72; x <= 72; x += 8) {
                    int x1 = Math.min(72, x + 7);
                    for (int[] z : new int[][] {{-72, 0}, {1, 72}}) {
                        s.command("execute at @a run fill ~" + x + " ~ ~" + z[0] + " ~" + x1 + " ~30 ~" + z[1] + " minecraft:air")
                                .command("execute at @a run fill ~" + x + " ~-1 ~" + z[0] + " ~" + x1 + " ~-1 ~" + z[1] + " minecraft:grass_block");
                    }
                }
                s.anchor().ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera().hideHud(false)
                        .tap().then(minecraft -> {
                        }, 400)
                        .command("execute as @a run scarlet hex size 70").then(minecraft -> {
                        }, 700).logHexSize("built")
                        .command("kill @e[type=!minecraft:player]");
                for (int k = 1; k <= 9; k++) {
                    s.then(minecraft -> {
                    }, 200).logMobs("by day, " + 10 * k + " s on");
                }
                s.command("time set midnight");
                for (int k = 1; k <= 6; k++) {
                    s.then(minecraft -> {
                    }, 200).logMobs("by night, " + 10 * k + " s on");
                }
                s.command("difficulty peaceful").dispelHexes().command("execute as @a run scarlet hex forget");
            }
            // townspeople out past where the Hex's caster can see standing stock still, and picking up again once they
            // can; and the stopped show as it looks to someone standing out there
            case "outskirts" -> {
                s.land().dispelHexes()
                        .command("kill @e[type=!minecraft:player]")
                        .elsewhere()
                        .command("execute as @a run scarlet hex forget")
                        .command("execute as @a run scarlet hex build town")
                        .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                        .command("item replace entity @a weapon.mainhand with minecraft:air")
                        .command("time set noon")
                        .command("difficulty normal")
                        .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                        .anchor().ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera().hideHud(false)
                        .tap().then(minecraft -> {
                        }, 600);
                for (int[] at : new int[][] {{8, 0}, {-8, 0}, {44, 0}, {-44, 0}, {0, 44}, {0, -44}}) {
                    s.command("execute at @a run summon minecraft:zombie ~" + at[0] + " ~ ~" + at[1]);
                }
                s.command("effect give @e[type=minecraft:zombie] minecraft:fire_resistance 600 0 true")
                        .then(minecraft -> {
                        }, 100).logMobs("seen")
                        .then(minecraft -> {
                            minecraft.options.renderDistance().set(2);
                            minecraft.options.broadcastOptions();
                        }, 100).logMobs("its caster seeing two chunks out")
                        .then(minecraft -> {
                        }, 60).logMobs("still, 3 s on")
                        .then(minecraft -> {
                            minecraft.options.renderDistance().set(12);
                            minecraft.options.broadcastOptions();
                        }, 100).logMobs("seeing again")
                        .command("execute as @a run scarlet hex era 1980s").then(minecraft -> {
                        }, 120)
                        .hideHud(true)
                        .view(0.0, 14.0, 26.0, 0.0, 2.0, 0.0).shot(name + "_watched", 20)
                        .then(minecraft -> com.yashjit.scarlet.client.hex.ResidentsClient.showUnwatched(true), 60)
                        .shot(name + "_unwatched", 2)
                        .then(minecraft -> com.yashjit.scarlet.client.hex.ResidentsClient.showUnwatched(false), 40)
                        .hideHud(false)
                        .playerCamera()
                        .command("kill @e[type=!minecraft:player]")
                        .command("difficulty peaceful").dispelHexes().command("execute as @a run scarlet hex forget");
            }
            // a big Hex seen from out past where the world is drawn, where its wall is not to be seen, and from within it
            case "walldistance" -> {
                s.land().dispelHexes()
                        .elsewhere()
                        .command("execute as @a run scarlet hex forget")
                        .command("execute as @a run scarlet hex build nothing")
                        .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                        .command("item replace entity @a weapon.mainhand with minecraft:air")
                        .command("time set noon")
                        .anchor().ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera().hideHud(false)
                        .tap().then(minecraft -> {
                        }, 300)
                        .command("execute as @a run scarlet hex size 120").then(minecraft -> {
                        }, 200)
                        .then(minecraft -> {
                            minecraft.options.renderDistance().set(6);
                            minecraft.options.broadcastOptions();
                        }, 60)
                        .hideHud(true)
                        .view(0.0, 30.0, 300.0, 0.0, 10.0, 0.0).shot(name + "_beyond", 60)
                        .then(minecraft -> {
                            minecraft.options.renderDistance().set(16);
                            minecraft.options.broadcastOptions();
                        }, 60)
                        .view(0.0, 30.0, 220.0, 0.0, 10.0, 0.0).shot(name + "_within", 80)
                        .then(minecraft -> {
                            minecraft.options.renderDistance().set(12);
                            minecraft.options.broadcastOptions();
                        }, 20)
                        .hideHud(false)
                        .playerCamera()
                        .dispelHexes().command("execute as @a run scarlet hex forget");
            }
            // townspeople and one of them woken: with the player out of reach, in creative, it goes after the
            // townspeople, each it hurts waking and joining it; back in survival, every one of them goes after the player
            case "hunt" -> {
                s.land().dispelHexes()
                        .command("kill @e[type=!minecraft:player]")
                        .command("execute as @a run scarlet hex build home")
                        .command("time set noon")
                        .command("difficulty normal")
                        .command("execute at @a run fill ~-24 ~ ~-24 ~24 ~12 ~24 minecraft:air")
                        .command("execute at @a run fill ~-64 ~-1 ~-64 ~64 ~-1 ~64 minecraft:grass_block")
                        .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                        .command("item replace entity @a weapon.mainhand with minecraft:air")
                        .anchor().ensureUnsuited().face(0, 0).select(Spell.HEX)
                        .tap().then(minecraft -> {
                        }, 200)
                        .command("gamemode creative @a");
                for (int k = 0; k < 6; k++) {
                    s.command("execute at @a run summon minecraft:zombie ~" + (k * 3 - 8) + " ~ ~6");
                }
                s.command("execute at @a run summon minecraft:skeleton ~-6 ~ ~10")
                        .command("execute at @a run summon minecraft:skeleton ~6 ~ ~10")
                        .command("effect give @e[type=!minecraft:player] minecraft:fire_resistance 600 0 true")
                        .then(minecraft -> {
                        }, 200).logMobs("rewritten")
                        .command("execute at @a run damage @e[type=minecraft:zombie,limit=1,sort=nearest] 1 minecraft:player_attack by @p")
                        .then(minecraft -> {
                        }, 20).logMobs("one struck, the player in creative");
                for (int k = 1; k <= 8; k++) {
                    s.then(minecraft -> {
                    }, 60).logMobs(3 * k + " s on");
                }
                s.command("gamemode survival @a")
                        .command("effect give @a minecraft:resistance 60 4 true")
                        .then(minecraft -> {
                        }, 30).logMobs("the player back in survival")
                        .then(minecraft -> {
                        }, 60).logMobs("3 s later")
                        .command("kill @e[type=!minecraft:player]")
                        .command("difficulty peaceful")
                        .dispelHexes();
            }
            // a town raised on ordinary land among hills, where someone cast theirs, in a world from their own seed
            // (-PshowcaseSeed=<seed>), grown out over the hills around: whether its streets keep connected, and its houses
            // can be come to from them
            case "hills" -> {
                s.command("gamerule doDaylightCycle false").command("time set noon").command("weather clear")
                        .command("tp @a 141 220 66").then(minecraft -> {
                        }, 200)
                        .command("execute as @a positioned 141 0 66 positioned over motion_blocking_no_leaves run tp @s ~0.5 ~ ~0.5 0 0")
                        .then(minecraft -> {
                        }, 40)
                        .command("execute as @a run scarlet hex forget")
                        .command("execute as @a run scarlet hex build town")
                        .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                        .command("item replace entity @a weapon.mainhand with minecraft:air");
                s.anchor().ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera().hideHud(false)
                        .tap().then(minecraft -> {
                        }, 700).logHexSize("cast")
                        .command("execute as @a run scarlet hex size 130");
                for (int k = 1; k <= 8; k++) {
                    s.then(minecraft -> {
                    }, 100).logHexSize("grown, " + 5 * k + " s on");
                }
                s.logSteps("its streets")
                        .command("execute as @a run scarlet hex era 1980s").then(minecraft -> {
                        }, 200)
                        .view(0.0, 140.0, 1.0, 0.0, 0.0, 0.0).shot(name + "_above", 60)
                        .view(60.0, 45.0, 60.0, 0.0, 0.0, 0.0).shot(name + "_southeast", 30)
                        .view(-60.0, 45.0, 60.0, 0.0, 0.0, 0.0).shot(name + "_southwest", 30)
                        .view(60.0, 45.0, -60.0, 0.0, 0.0, 0.0).shot(name + "_northeast", 30)
                        .view(-60.0, 45.0, -60.0, 0.0, 0.0, 0.0).shot(name + "_northwest", 30)
                        // along the main street at the height of a walk up to a front door, and across it at the homes
                        .view(-34.0, 7.0, -13.0, 30.0, 0.0, -13.0).shot(name + "_street", 30)
                        .view(10.0, 9.0, -30.0, 10.0, 0.0, 0.0).shot(name + "_fronts", 30)
                        .playerCamera()
                        .dispelHexes()
                        .command("execute as @a run scarlet hex forget");
            }
            // a copy of a world someone played: what a town before left where no one is going back by itself, and then a
            // Hex cast and grown far out past where anyone is, its town built out there, let fall, and whether any of it
            // is left standing out there rather than coming down with the wall
            case "replayfar" -> {
                s.then(minecraft -> {
                }, 200).hideHud(false).logHexSize("loaded");
                for (int k = 1; k <= 15; k++) {
                    s.then(minecraft -> {
                    }, 80).logHexSize("before casting, " + 4 * k + " s on");
                }
                s.command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                        .command("item replace entity @a weapon.mainhand with minecraft:air")
                        .command("execute as @a run scarlet hex build town")
                        .anchor().ensureUnsuited().select(Spell.HEX).tap();
                for (int k = 1; k <= 8; k++) {
                    s.then(minecraft -> {
                    }, 80).logHexSize("cast, " + 4 * k + " s on");
                }
                s.command("execute as @a run scarlet hex size 360");
                for (int k = 1; k <= 30; k++) {
                    s.then(minecraft -> {
                    }, 80).logHexSize("grown to 360, " + 4 * k + " s on");
                }
                s.command("execute as @a run scarlet hex dispel");
                for (int k = 1; k <= 40; k++) {
                    s.then(minecraft -> {
                    }, 40).logHexSize("falling, " + 2 * k + " s on");
                }
            }
            // the caster paints the ground of a Hex that builds nothing, goes far off and lets it fall: the paint, out where
            // no one is, changes back without anyone going there
            case "farpaint" -> {
                Vec3[] cast = new Vec3[1];
                s.land().dispelHexes()
                        .command("kill @e[type=!minecraft:player]")
                        .elsewhere()
                        .command("execute as @a run scarlet hex forget")
                        .command("execute as @a run scarlet hex build nothing")
                        .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                        .command("item replace entity @a weapon.mainhand with minecraft:air")
                        .command("item replace entity @a weapon.offhand with minecraft:air")
                        .command("time set noon")
                        .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                        .anchor().ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera().hideHud(false)
                        .tap().then(minecraft -> {
                        }, 300)
                        .command("item replace entity @a weapon.offhand with minecraft:bricks").then(minecraft -> {
                        }, 10)
                        .face(0, 55).hold(true).turn(-50, 0, 10).turn(100, 10, 24).turn(-100, 0, 24).hold(false)
                        .command("item replace entity @a weapon.offhand with minecraft:air").then(minecraft -> {
                        }, 10)
                        .logPaint("painted", cast)
                        .command("execute as @a at @s run tp @s ~ ~ ~900").then(minecraft -> {
                        }, 400).land()
                        .logPaint("far off", cast)
                        .command("execute as @a run scarlet hex dispel");
                for (int k = 1; k <= 15; k++) {
                    s.then(minecraft -> {
                    }, 40).logPaint("falling, " + 2 * k + " s on", cast);
                }
                s.command("execute as @a at @s run tp @s ~ ~ ~-900").then(minecraft -> {
                        }, 200).logPaint("back", cast)
                        .command("execute as @a run scarlet hex forget");
            }
            // a copy of a world someone played, with no Hex standing in it: a new one cast where they stood, grown, drawn
            // in and let fall, and how well its town keeps up with its wall all the while, going up and coming down
            case "replaytown" -> {
                s.then(minecraft -> {
                }, 200).hideHud(false).logHexSize("loaded");
                for (int k = 1; k <= 5; k++) {
                    s.then(minecraft -> {
                    }, 40).logHexSize("before casting, " + 2 * k + " s on");
                }
                s.command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                        .command("item replace entity @a weapon.mainhand with minecraft:air")
                        .command("execute as @a run scarlet hex build town")
                        .anchor().ensureUnsuited().select(Spell.HEX).tap();
                for (int k = 1; k <= 15; k++) {
                    s.then(minecraft -> {
                    }, 40).logHexSize("cast, " + 2 * k + " s on");
                }
                s.command("execute as @a run scarlet hex size 200");
                for (int k = 1; k <= 30; k++) {
                    s.then(minecraft -> {
                    }, 40).logHexSize("grown to 200, " + 2 * k + " s on");
                }
                s.shot(name + "_grown", 2).sneak(true).hold(true);
                for (int k = 1; k <= 8; k++) {
                    s.then(minecraft -> {
                    }, 40).logHexSize("drawn in for " + 2 * k + " s");
                }
                s.hold(false).sneak(false);
                for (int k = 1; k <= 8; k++) {
                    s.then(minecraft -> {
                    }, 40).logHexSize("let go, " + 2 * k + " s on");
                }
                s.command("execute as @a run scarlet hex dispel");
                for (int k = 1; k <= 20; k++) {
                    s.then(minecraft -> {
                    }, 40).logHexSize("falling, " + 2 * k + " s on");
                }
                // and out where the town before it was let fall with no one there, to see what it left go back
                s.then(minecraft -> {
                    IntegratedServer server = minecraft.getSingleplayerServer();
                    if (server != null) {
                        server.execute(() -> {
                            BlockPos middle = HexData.of(server.overworld()).leftoverMiddle();
                            if (middle != null) {
                                Scarlet.LOG.info("Showcase: going to what was left, about {} {}", middle.getX(), middle.getZ());
                                server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "gamemode spectator @a");
                                server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),
                                        "tp @a " + middle.getX() + " 120 " + middle.getZ());
                            }
                        });
                    }
                }, 2);
                for (int k = 1; k <= 20; k++) {
                    s.then(minecraft -> {
                    }, 40).logHexSize("among what was left, " + 2 * k + " s on");
                }
            }
            // a copy of a world someone played, as they left it (-PshowcaseWorld=<folder> -PshowcaseAs=<name>:<uuid>): how
            // long the server's ticks take while their Hex stands, and then while it is drawn in, or falls from its
            // full size
            case "replay", "replayfall" -> {
                s.then(minecraft -> {
                }, 200).hideHud(false).logHexSize("loaded");
                for (int k = 1; k <= 10; k++) {
                    s.then(minecraft -> {
                    }, 40).logHexSize("standing, " + 2 * k + " s on");
                }
                s.shot(name + "_standing", 2)
                        .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                        .command("item replace entity @a weapon.mainhand with minecraft:air")
                        .select(Spell.HEX);
                if (name.equals("replayfall")) {
                    s.command("execute as @a run scarlet hex dispel");
                    for (int k = 1; k <= 25; k++) {
                        s.then(minecraft -> {
                        }, 40).logHexSize("falling, " + 2 * k + " s on");
                    }
                } else {
                    s.sneak(true).hold(true);
                    for (int k = 1; k <= 12; k++) {
                        s.then(minecraft -> {
                        }, 40).logHexSize("drawn in for " + 2 * k + " s");
                    }
                    s.hold(false).sneak(false);
                    for (int k = 1; k <= 10; k++) {
                        s.then(minecraft -> {
                        }, 40).logHexSize("let go, " + 2 * k + " s on");
                    }
                }
                s.shot(name + "_after", 2);
            }
            // a standing Hex made over from its remote: a town into an orchard, then just its home, then nothing, and a
            // town again
            case "livemode" -> {
                s.land().dispelHexes()
                        .command("kill @e[type=!minecraft:player]")
                        .elsewhere()
                        .command("execute as @a run scarlet hex forget")
                        .command("execute as @a run scarlet hex build town")
                        .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                        .command("item replace entity @a weapon.mainhand with minecraft:air")
                        .command("time set noon")
                        .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0");
                for (int x = -48; x <= 48; x += 12) {
                    s.command("execute at @a run fill ~" + x + " ~ ~-48 ~" + Math.min(48, x + 11) + " ~14 ~48 minecraft:air");
                }
                s.command("execute at @a run fill ~-48 ~-1 ~-48 ~48 ~-1 ~48 minecraft:grass_block")
                        .anchor().ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera().hideHud(false)
                        .tap().then(minecraft -> {
                        }, 520).logHexSize("a town")
                        .view(0.0, 62.0, 1.0, 0.0, 0.0, 0.0).shot("livemode_town", 30).playerCamera()
                        .remote(ShowrunnerPayload.BUILD, HexBuild.ORCHARD.ordinal()).then(minecraft -> {
                        }, 420).logHexSize("made over into an orchard").logRemnants("its home through it")
                        .view(0.0, 62.0, 1.0, 0.0, 0.0, 0.0).shot("livemode_orchard", 30).playerCamera()
                        .remote(ShowrunnerPayload.BUILD, HexBuild.HOME.ordinal()).then(minecraft -> {
                        }, 300).logHexSize("just its home")
                        .view(0.0, 62.0, 1.0, 0.0, 0.0, 0.0).shot("livemode_home", 30).playerCamera()
                        .remote(ShowrunnerPayload.BUILD, HexBuild.NOTHING.ordinal()).then(minecraft -> {
                        }, 240).logHexSize("nothing")
                        .remote(ShowrunnerPayload.BUILD, HexBuild.TOWN.ordinal()).then(minecraft -> {
                        }, 560).logHexSize("a town again")
                        .view(0.0, 62.0, 1.0, 0.0, 0.0, 0.0).shot("livemode_town_again", 30).playerCamera()
                        .dispelHexes()
                        .command("execute as @a run scarlet hex forget");
            }
            // chaos bolts: one struck on the ground a step from a husk, one on a wall with a husk close behind it, one at
            // the caster's own feet, and one fired off over open land, as far as it flies
            case "boltsplash" -> {
                s.land().dispelHexes()
                        .command("kill @e[type=!minecraft:player]")
                        .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                        .command("item replace entity @a weapon.mainhand with minecraft:air")
                        .command("difficulty easy")
                        .command("time set noon")
                        .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                        .command("execute at @a run fill ~-10 ~ ~-4 ~10 ~8 ~16 minecraft:air")
                        .command("execute at @a run fill ~-10 ~-1 ~-4 ~10 ~-1 ~16 minecraft:stone")
                        .command("execute at @a run fill ~3 ~ ~12 ~7 ~2 ~12 minecraft:stone_bricks")
                        .anchor().ensureUnsuited().face(0, 0).select(Spell.CHAOS_BOLT).command("gamemode survival @a")
                        .summonAt("minecraft:husk", 0.0, 0.0, 6.0, "{NoAI:1b,PersistenceRequired:1b,Silent:1b}")
                        .summonAt("minecraft:husk", 5.0, 0.0, 13.3, "{NoAI:1b,PersistenceRequired:1b,Silent:1b}")
                        .then(minecraft -> {
                        }, 10).logHealth("before")
                        .aimAt(1.1, 0.0, 6.0).tap().then(minecraft -> {
                        }, 20).logHealth("struck on the ground a step from the first")
                        .aimAt(5.0, 0.6, 12.0).tap().then(minecraft -> {
                        }, 20).logHealth("struck on the wall before the second")
                        .face(0, 90).tap().then(minecraft -> {
                        }, 20).logHealth("struck at the caster's own feet")
                        .command("kill @e[type=minecraft:husk]")
                        .face(180, -8).tap().logBolts("fired off");
                for (int t = 20; t <= 220; t += 20) {
                    s.then(minecraft -> {
                    }, 20).logBolts(t + " ticks after");
                }
                s.command("gamemode creative @a");
            }
            // a refrigerator broken from below and another from above: what each leaves lying, piece by piece
            case "fridgebreak" -> s
                    .land()
                    .command("kill @e[type=!minecraft:player]")
                    .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                    .command("execute at @a run fill ~-4 ~ ~2 ~4 ~3 ~6 minecraft:air")
                    .anchor()
                    .command("execute at @a run setblock ~-2 ~ ~4 scarlet:refrigerator[half=lower,facing=north]")
                    .command("execute at @a run setblock ~-2 ~1 ~4 scarlet:refrigerator[half=upper,facing=north]")
                    .command("execute at @a run setblock ~2 ~ ~4 scarlet:refrigerator[half=lower,facing=north]")
                    .command("execute at @a run setblock ~2 ~1 ~4 scarlet:refrigerator[half=upper,facing=north]").then(minecraft -> {
                    }, 10)
                    .command("kill @e[type=minecraft:item]").then(minecraft -> {
                    }, 4)
                    .then(minecraft -> {
                        IntegratedServer server = minecraft.getSingleplayerServer();
                        if (server != null) {
                            BlockPos origin = BlockPos.containing(anchor);
                            server.execute(() -> Scarlet.LOG.info("Showcase: the first stands as {} under {}",
                                    server.overworld().getBlockState(origin.offset(-2, 0, 4)), server.overworld().getBlockState(origin.offset(-2, 1, 4))));
                        }
                    }, 2)
                    .command("execute at @a run setblock ~-2 ~ ~4 minecraft:air destroy").then(minecraft -> {
                    }, 1)
                    .logDropped("the first, the moment it is broken from below").then(minecraft -> {
                    }, 20)
                    .logDropped("the first broken from below")
                    .command("kill @e[type=minecraft:item]").then(minecraft -> {
                    }, 4)
                    .command("execute at @a run setblock ~2 ~1 ~4 minecraft:air destroy").then(minecraft -> {
                    }, 20)
                    .logDropped("the second broken from above");
            // Compare the same dim room before casting and in each film era, with the present as a lighting reference.
            case "hexlight" -> s
                    .land().dispelHexes().elsewhere()
                    .command("execute as @a run scarlet hex build nothing")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                    .command("execute at @a run fill ~-5 ~-1 ~-5 ~5 ~5 ~7 minecraft:stone_bricks hollow")
                    .command("execute at @a run fill ~-3 ~ ~6 ~-2 ~3 ~6 minecraft:red_wool")
                    .command("execute at @a run fill ~1 ~ ~6 ~2 ~3 ~6 minecraft:lime_wool")
                    .command("execute at @a run setblock ~-4 ~ ~-4 minecraft:redstone_torch")
                    .ensureUnsuited().select(Spell.HEX).playerCamera().face(0, 0).hideHud(true)
                    .shot("hex_light_world", 60).tap().shot("hex_light_50s", 150)
                    .then(ShowrunnerScreen::open, 12).clickRemote(6 + 26 + 12, 60 + 8)
                    .then(minecraft -> minecraft.gui.setScreen(null), 2).shot("hex_light_60s", 115)
                    .then(ShowrunnerScreen::open, 12).clickRemote(6 + 2 * 26 + 12, 60 + 8)
                    .then(minecraft -> minecraft.gui.setScreen(null), 2).shot("hex_light_70s", 115)
                    .then(ShowrunnerScreen::open, 12).clickRemote(6 + 5 * 26 + 12, 60 + 8)
                    .then(minecraft -> minecraft.gui.setScreen(null), 2).shot("hex_light_present", 115)
                    .command("execute as @a run scarlet hex dispel");
            // the remote clicked the way a player clicks it, the cursor put on each button through the mouse handler
            case "remoteclick" -> s
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=!minecraft:player]")
                    .command("execute as @a run scarlet hex build nothing")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera().hideHud(false)
                    .tap().then(minecraft -> {
                    }, 120)
                    .then(ShowrunnerScreen::open, 12).logRemote("opened").shot("remote_open", 2)
                    // the third channel, night, a storm, episodes on, and the next Hex a town
                    .clickRemote(6 + 2 * 26 + 12, 60 + 8).then(minecraft -> {
                    }, 30).logRemote("third channel clicked")
                    .clickRemote(6 + 4 * 31 + 14, 127 + 7).then(minecraft -> {
                    }, 30).logRemote("night clicked")
                    .clickRemote(6 + 3 * 39 + 18, 156 + 7).then(minecraft -> {
                    }, 30).logRemote("storm clicked")
                    .clickRemote(168 - 50 + 22, 79 + 7).then(minecraft -> {
                    }, 30).logRemote("episodes clicked")
                    .clickRemote(6 + 18, 185 + 7).then(minecraft -> {
                    }, 30).logRemote("town clicked")
                    .shot("remote_clicked", 2)
                    .then(minecraft -> minecraft.gui.setScreen(null), 2)
                    .command("execute as @a run scarlet hex dispel").then(minecraft -> {
                    }, 90);
            case "paint" -> s
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=!minecraft:player]")
                    .command("execute as @a run scarlet hex build home")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .command("item replace entity @a weapon.offhand with minecraft:air")
                    .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                    .command("execute at @a run fill ~-30 ~ ~-30 ~30 ~12 ~30 minecraft:air")
                    .ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera()
                    .tap().then(minecraft -> {
                    }, 420)
                    .command("execute as @a run scarlet hex era present").then(minecraft -> {
                    }, 120)
                    // back out from the house, facing it, with bricks in the off hand
                    .command("execute as @a at @s run tp @s ^ ^ ^7 ~180 -8")
                    .command("item replace entity @a weapon.offhand with minecraft:bricks").then(minecraft -> {
                    }, 10)
                    .look(6.0, 150, 12, 1.6).shot("paint_before", 4)
                    .hold(true).turn(-22, 0, 4).shot("paint_stroke_a", 0).turn(44, -8, 14).shot("paint_stroke_b", 0)
                    .look(5.0, 60, 10, 1.4).shot("paint_stroke_side", 2)
                    .look(6.0, 150, 12, 1.6).turn(-44, -8, 14).shot("paint_stroke_c", 0).hold(false).shot("paint_wall", 18)
                    // through their own eyes
                    .playerCamera().hideHud(false).hold(true).shot("paint_first_person", 8).turn(0, 40, 8).shot("paint_first_person_low", 2)
                    .turn(0, -40, 8).hold(false).hideHud(true).then(minecraft -> {
                    }, 10)
                    // the ground at their feet, in moss
                    .command("item replace entity @a weapon.offhand with minecraft:moss_block")
                    .turn(22, 55, 6).look(5.0, 120, 22, 1.0).hold(true).shot("paint_feet_a", 8).look(4.5, 70, 8, 1.0).shot("paint_feet_side", 2)
                    .look(5.0, 120, 22, 1.0).turn(-30, 0, 10).turn(30, 6, 10).hold(false)
                    .look(5.0, 120, 40, 0.0).shot("paint_ground", 16)
                    // the Hex falls: its paint goes back as the wall comes in over it, and the town with it
                    .look(34.0, 170, 22, 2.0).then(minecraft -> {
                    }, 10)
                    .command("execute as @a run scarlet hex dispel").shot("paint_fall_a", 40).shot("paint_fall_b", 30).shot("paint_after", 80)
                    .command("item replace entity @a weapon.offhand with minecraft:air");
            case "home" -> s
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=!minecraft:player]")
                    .command("execute as @a run scarlet hex build home")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .command("item replace entity @a weapon.offhand with minecraft:air")
                    .command("time set noon")
                    .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                    .command("execute at @a run fill ~-44 ~ ~-44 ~44 ~14 ~44 minecraft:air")
                    .ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera().anchor()
                    .tap().then(minecraft -> {
                    }, 420)
                    .command("execute as @a run scarlet hex era present")
                    .command("execute as @a at @s run scarlet hex size 40").then(minecraft -> {
                    }, 80)
                    // up over the Hex, looking out at open land to raise the home again on, from the remote
                    .fly().place(4, 12, -22).then(minecraft -> {
                    }, 10)
                    .aimAt(20, -0.5, -4).hideHud(false)
                    .then(HomePlacement::begin, 2).shot("home_aim", 12)
                    .then(minecraft -> HomePlacement.scroll(-1.0), 2).shot("home_turned", 6)
                    .then(minecraft -> HomePlacement.scroll(1.0), 2)
                    .aimAt(70, -0.5, -4).shot("home_outside", 6)
                    .aimAt(20, -0.5, -4).shot("home_aim_back", 6)
                    .then(HomePlacement::use, 2).hideHud(true)
                    // the old home dissolves, and the new one goes up where it was raised
                    .view(-2, 18, -30, 10, 2, -2).shot("home_raise_a", 4).shot("home_raise_b", 14).shot("home_raise_c", 30)
                    .shot("home_raise_d", 60).shot("home_raise_e", 80).shot("home_raise_f", 100).shot("home_raise_g", 120)
                    .view(20, 7, -24, 20, 3, -4).shot("home_raised", 20)
                    // the Hex falls and takes it down, remembering where it stood
                    .view(-2, 18, -30, 10, 2, -2).command("execute as @a run scarlet hex dispel").shot("home_fall_a", 40).shot("home_fall_b", 60)
                    .shot("home_after", 560)
                    // cast again by where it stood: it rises there around its caster
                    .place(20, 1, 6).land().face(180, 0).playerCamera().then(minecraft -> {
                    }, 20)
                    .tap().view(4, 14, -26, 20, 3, -4).shot("home_recall_a", 30).shot("home_recall_b", 120).shot("home_recall_c", 200)
                    .playerCamera();
            case "heights" -> s
                    .land()
                    .dispelHexes()
                    .elsewhere()
                    .command("kill @e[type=!minecraft:player]")
                    .command("execute as @a run scarlet hex build home")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .command("item replace entity @a weapon.offhand with minecraft:air")
                    .command("time set noon")
                    .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                    .command("execute at @a run fill ~-30 ~ ~-30 ~30 ~16 ~30 minecraft:air")
                    // cast standing on a pillar of dirt four blocks high
                    .command("execute at @a run fill ~ ~ ~ ~ ~3 ~ minecraft:dirt")
                    .command("execute as @a at @s run tp @s ~ ~4 ~").then(minecraft -> {
                    }, 10)
                    .ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera()
                    .tap().then(minecraft -> {
                    }, 520)
                    .columnLog("pillar").face(0, -90).shot("heights_pillar_up", 4).face(0, 90).shot("heights_pillar_down", 4)
                    .look(16.0, 150, 20, 4.0).shot("heights_pillar_house", 4).playerCamera()
                    // and standing in a dip a block deep, on fresh ground
                    .dispelHexes()
                    .elsewhere()
                    .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                    .command("execute at @a run fill ~-30 ~ ~-30 ~30 ~16 ~30 minecraft:air")
                    .command("execute at @a run setblock ~ ~-1 ~ minecraft:air")
                    .command("execute as @a at @s run tp @s ~ ~-1 ~").then(minecraft -> {
                    }, 10)
                    .face(0, 0).playerCamera()
                    .tap().then(minecraft -> {
                    }, 520)
                    .columnLog("dip").face(0, -90).shot("heights_dip_up", 4).face(0, 90).shot("heights_dip_down", 4)
                    .look(16.0, 150, 20, 4.0).shot("heights_dip_house", 4).playerCamera()
                    .dispelHexes();
            case "rewind" -> s
                    .land()
                    .dispelHexes()
                    .elsewhere()
                    .command("kill @e[type=!minecraft:player]")
                    .command("gamemode survival @a")
                    .command("clear @a")
                    .command("execute as @a run scarlet hex build nothing")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .command("item replace entity @a weapon.offhand with minecraft:air")
                    .command("time set noon")
                    .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                    .command("execute at @a run fill ~-12 ~ ~-12 ~12 ~6 ~12 minecraft:air")
                    .anchor()
                    // what stands before the tape begins: a cow to walk off, one to be killed, one to be hurt, a chest of
                    // apples and a block of dirt to mine
                    .command("execute at @a run summon minecraft:cow ~4 ~ ~2 {Tags:[\"rw_walker\"],NoAI:1b}")
                    .command("execute at @a run summon minecraft:cow ~-4 ~ ~2 {Tags:[\"rw_victim\"],NoAI:1b}")
                    .command("execute at @a run summon minecraft:cow ~ ~ ~5 {Tags:[\"rw_hurt\"],NoAI:1b}")
                    .command("execute at @a run setblock ~2 ~ ~-3 minecraft:chest{Items:[{Slot:0b,id:\"minecraft:apple\",count:5}]}")
                    .command("execute at @a run setblock ~-2 ~ ~-3 minecraft:dirt")
                    .ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera()
                    .tap().then(minecraft -> {
                    }, 110)
                    .rewindLog("rewind_before")
                    // the scene plays: the cow walks off, one is hurt and one killed, the chest is smashed open, a pig and an
                    // arrow appear
                    .command("execute as @e[tag=rw_walker] at @s run tp @s ~3 ~ ~").then(minecraft -> {
                    }, 10)
                    .command("execute as @e[tag=rw_walker] at @s run tp @s ~3 ~ ~1").then(minecraft -> {
                    }, 10)
                    .command("damage @e[tag=rw_hurt,limit=1] 4")
                    .command("kill @e[tag=rw_victim]")
                    .command("execute at @a run setblock ~2 ~ ~-3 minecraft:air destroy")
                    .command("execute at @a run setblock ~ ~ ~-4 minecraft:stone")
                    .command("execute at @a run summon minecraft:pig ~ ~ ~3 {Tags:[\"rw_newborn\"],NoAI:1b}")
                    .command("execute at @a run summon minecraft:trident ~ ~1 ~2 {Motion:[0.0,0.3,0.7],Tags:[\"rw_thrown\"]}")
                    // and by hand: the dirt mined, planks put down and a snowball thrown
                    .command("item replace entity @a weapon.mainhand with minecraft:oak_planks 4")
                    .aimAt(-2, 0.5, -3).then(minecraft -> minecraft.options.keyAttack.setDown(true), 30)
                    .then(minecraft -> minecraft.options.keyAttack.setDown(false), 4)
                    .aimAt(1, -0.5, -2).tap()
                    .command("item replace entity @a hotbar.1 with minecraft:snowball 2")
                    .then(minecraft -> {
                        if (minecraft.player != null) {
                            minecraft.player.getInventory().setSelectedSlot(1);
                        }
                    }, 4)
                    .aimAt(0, 3, 10).tap().then(minecraft -> {
                        if (minecraft.player != null) {
                            minecraft.player.getInventory().setSelectedSlot(0);
                        }
                    }, 10)
                    .rewindLog("rewind_played").shot("rewind_played", 2)
                    // the caster winds it all back
                    .remote(ShowrunnerPayload.REWIND, 1).shot("rewind_winding", 20).then(minecraft -> {
                    }, 80)
                    .remote(ShowrunnerPayload.REWIND, 0).then(minecraft -> {
                    }, 10)
                    .rewindLog("rewind_after").shot("rewind_after", 2)
                    .command("gamemode creative @a")
                    .dispelHexes();
            case "rewind_eras" -> s
                    .land()
                    .dispelHexes()
                    .elsewhere()
                    .command("kill @e[type=!minecraft:player]")
                    .command("execute as @a run scarlet hex build nothing")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .command("item replace entity @a weapon.offhand with minecraft:air")
                    .command("time set noon")
                    .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                    .command("execute at @a run fill ~-12 ~ ~-12 ~12 ~6 ~12 minecraft:air")
                    .anchor()
                    .command("execute at @a run summon minecraft:cow ~ ~ ~6 {Tags:[\"rw_walker\"],NoAI:1b}")
                    .command("execute at @a run setblock ~2 ~ ~4 minecraft:oak_log")
                    .command("execute at @a run setblock ~-2 ~ ~4 minecraft:red_wool")
                    .ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera().hideHud(false)
                    .tap().then(minecraft -> {
                    }, 110)
                    // the remote, its rewind key in the corner
                    .then(com.yashjit.scarlet.client.hex.ShowrunnerScreen::open, 12).shot("rewind_remote", 2)
                    .then(minecraft -> minecraft.gui.setScreen(null), 4)
                    .rewindIn("1950s", "rewind_1950s", false)
                    .rewindIn("1960s", "rewind_1960s", false)
                    .rewindIn("1970s", "rewind_1970s", false)
                    .rewindIn("1980s", "rewind_1980s", true)
                    .rewindIn("2000s", "rewind_2000s", false)
                    .rewindIn("present", "rewind_present", false)
                    // from outside, only the wall shows it, burning as the scene winds back
                    .place(0, 0, -36).aimAt(0, 3, 0).then(minecraft -> {
                    }, 20)
                    .rewindIn("1950s", "rewind_outside", false)
                    .hideHud(true)
                    .dispelHexes();
            case "hometown" -> s
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=!minecraft:player]")
                    .command("execute as @a run scarlet hex build town")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .command("item replace entity @a weapon.offhand with minecraft:air")
                    .command("time set noon")
                    .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                    .command("execute at @a run fill ~-48 ~ ~-48 ~48 ~16 ~48 minecraft:air")
                    .ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera().anchor()
                    .tap().then(minecraft -> {
                    }, 420)
                    .command("execute as @a run scarlet hex era present")
                    .command("execute as @a at @s run scarlet hex size 36").then(minecraft -> {
                    }, 420)
                    .fly().view(0, 46, -30, 0, 0, 2).shot("hometown_before", 10)
                    // over the houses and the main street off to one side of the home
                    .place(-10, 12, -26).then(minecraft -> {
                    }, 10)
                    .aimAt(16, -0.5, -10).hideHud(false)
                    .then(HomePlacement::begin, 2).shot("hometown_aim", 14)
                    .then(HomePlacement::use, 2).hideHud(true)
                    .view(0, 46, -30, 0, 0, 2).shot("hometown_way_a", 8).shot("hometown_way_b", 16).shot("hometown_rise_a", 40)
                    .shot("hometown_rise_b", 120).shot("hometown_rise_c", 160)
                    // and the lot it stood on, a house like any other once the home has gone up
                    .shot("hometown_settled", 200).view(16, 8, -26, 16, 3, -8).shot("hometown_home", 4)
                    .command("execute as @a run scarlet hex dispel").view(0, 46, -30, 0, 0, 2).shot("hometown_fall", 60).shot("hometown_after", 640)
                    .playerCamera();
            case "homes" -> {
                s.land()
                        .dispelHexes()
                        .command("kill @e[type=!minecraft:player]")
                        .elsewhere()
                        .command("execute as @a run scarlet hex build home")
                        .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                        .command("item replace entity @a weapon.mainhand with minecraft:air")
                        .command("item replace entity @a weapon.offhand with minecraft:air")
                        .command("time set noon")
                        .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                        .command("execute at @a run fill ~-30 ~ ~-30 ~30 ~16 ~30 minecraft:air")
                        .ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera().anchor();
                // the same open ground cast on again and again, its town forgotten each time: a home of its own every time
                for (int cast = 0; cast < 5; cast++) {
                    s.command("execute as @a run scarlet hex forget")
                            .place(0, 0.1, 0).land().face(0, 0).playerCamera()
                            .tap().then(minecraft -> {
                            }, 430)
                            .command("execute as @a run scarlet hex era present").then(minecraft -> {
                            }, 150)
                            .view(-12, 8, -19, 0, 6, 1).shot("homes_" + cast, 6)
                            .dispelHexes();
                }
                s.playerCamera();
            }
            // every era decoration in a row against a wall, era by era: the kitchen, the living room, what hangs on the wall
            case "decor" -> {
                s.land()
                        .dispelHexes()
                        .command("kill @e[type=!minecraft:player]")
                        .elsewhere()
                        .command("time set noon")
                        .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                        .command("execute at @a run fill ~-16 ~ ~-10 ~16 ~8 ~10 minecraft:air")
                        .command("execute at @a run fill ~-14 ~-1 ~-4 ~14 ~-1 ~8 minecraft:oak_planks")
                        .command("execute at @a run fill ~-14 ~ ~7 ~14 ~4 ~7 minecraft:smooth_quartz")
                        .anchor();
                for (String era : new String[] {"1950s", "1960s", "1970s", "1980s", "2000s", "present"}) {
                    for (String command : decorRow(era)) {
                        s.command(command);
                    }
                    s.view(0, 5, -8, 0, 1, 6).shot("decor_" + era, 20)
                            .view(-8.5, 2.6, 1.8, -8.5, 1, 6).shot("decor_" + era + "_kitchen", 6)
                            .view(-1.5, 2.4, 1.8, -1.5, 0.8, 6).shot("decor_" + era + "_living", 6)
                            .view(8, 2.6, 1.8, 8, 1.2, 6).shot("decor_" + era + "_wall", 6);
                }
                s.command("time set midnight").view(-2, 3, -2, -2, 1, 6).shot("decor_night", 30).command("time set noon").playerCamera();
            }
            // cars parked inside a Hex that builds nothing, the Hex taken through every era: a new car each time
            case "cars" -> {
                s.land()
                        .dispelHexes()
                        .command("kill @e[type=!minecraft:player]")
                        .elsewhere()
                        .command("execute as @a run scarlet hex build nothing")
                        .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                        .command("item replace entity @a weapon.mainhand with minecraft:air")
                        .command("item replace entity @a weapon.offhand with minecraft:air")
                        .command("time set noon")
                        .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                        .command("execute at @a run fill ~-16 ~ ~-6 ~16 ~6 ~16 minecraft:air")
                        .command("execute at @a run fill ~-16 ~-1 ~-6 ~16 ~-1 ~16 minecraft:smooth_stone")
                        .ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera().anchor()
                        .tap().then(minecraft -> {
                        }, 120)
                        .command("execute at @a run summon scarlet:parked_car ~-7 ~ ~9 {Rotation:[90f,0f],paint:0}")
                        .command("execute at @a run summon scarlet:parked_car ~0 ~ ~9 {Rotation:[90f,0f],paint:1}")
                        .command("execute at @a run summon scarlet:parked_car ~7 ~ ~9 {Rotation:[90f,0f],paint:2}");
                for (String era : new String[] {"1950s", "1960s", "1970s", "1980s", "2000s", "present"}) {
                    s.command("execute as @a run scarlet hex era " + era).then(minecraft -> {
                            }, 140)
                            .view(0, 4, 0, 0, 0.8, 9).shot("cars_" + era, 4)
                            .view(-5, 2.2, 4.5, 0, 0.8, 9).shot("cars_" + era + "_near", 4);
                }
                s.view(4, 2.5, 13.5, 0, 0.8, 9).shot("cars_back", 4).playerCamera().inventory().shot("cars_inventory", 15);
            }
            // sat in the driver's seat of a car of four eras, in a Hex: ahead over the hood and out to the side
            case "carseats" -> {
                s.then(minecraft -> minecraft.gui.setScreen(null), 2)
                        .land()
                        .dispelHexes()
                        .command("kill @e[type=!minecraft:player]")
                        .elsewhere()
                        .command("execute as @a run scarlet hex build nothing")
                        .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                        .command("item replace entity @a weapon.mainhand with minecraft:air")
                        .command("time set noon")
                        .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                        .command("execute at @a run fill ~-16 ~ ~-6 ~16 ~6 ~16 minecraft:air")
                        .command("execute at @a run fill ~-16 ~-1 ~-6 ~16 ~-1 ~16 minecraft:grass_block")
                        .ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera().anchor()
                        .tap().then(minecraft -> {
                        }, 120)
                        .command("execute at @a run summon scarlet:parked_car ~ ~ ~5 {Rotation:[0f,0f],paint:1}");
                for (String era : new String[] {"1950s", "1970s", "1980s", "present"}) {
                    s.command("execute as @a run scarlet hex era " + era).then(minecraft -> {
                            }, 140)
                            .face(0, 10).getInCar().then(minecraft -> {
                            }, 10)
                            .playerCamera().camera(CameraType.FIRST_PERSON).hideHud(true).face(0, 4).shot("carseat_" + era, 4)
                            .face(-65, 8).shot("carseat_" + era + "_side", 4)
                            .then(minecraft -> minecraft.options.keyShift.setDown(true), 4).then(minecraft -> minecraft.options.keyShift.setDown(false), 10);
                }
            }
            // a car from the driver's seat and around it as it is driven: ahead, to each side, back and down at the dash from
            // the seat, then from behind as it drives off and turns
            case "carride" -> s
                    .then(minecraft -> minecraft.gui.setScreen(null), 2)
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=!minecraft:player]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .command("time set noon")
                    .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                    .command("execute at @a run fill ~-12 ~ ~-4 ~12 ~6 ~40 minecraft:air")
                    .command("execute at @a run fill ~-12 ~-1 ~-4 ~12 ~-1 ~40 minecraft:smooth_stone")
                    .anchor()
                    .command("execute at @a run summon scarlet:parked_car ~ ~ ~4 {Rotation:[0f,0f],paint:1}").then(minecraft -> {
                    }, 10)
                    .face(0, 10).getInCar().then(minecraft -> {
                    }, 10).logCar("got in")
                    .playerCamera().camera(CameraType.FIRST_PERSON).hideHud(false).face(0, 5).shot("carride_ahead", 4)
                    .face(-70, 5).shot("carride_left", 4).face(70, 5).shot("carride_right", 4).face(170, 5).shot("carride_back", 4)
                    .face(0, 40).shot("carride_dash", 4)
                    .face(0, 5).camera(CameraType.THIRD_PERSON_BACK).shot("carride_third", 4)
                    .view(-5.0, 2.4, 1.0, 0.0, 0.9, 4.0).shot("carride_outside", 4).playerCamera().camera(CameraType.THIRD_PERSON_BACK)
                    .walk(true).then(minecraft -> {
                    }, 40).logCar("driving").shot("carride_driving", 2)
                    .then(minecraft -> minecraft.options.keyLeft.setDown(true), 20).logCar("turning").shot("carride_turning", 2)
                    .then(minecraft -> minecraft.options.keyLeft.setDown(false), 0).walk(false).then(minecraft -> {
                    }, 40).logCar("stopped")
                    .camera(CameraType.FIRST_PERSON)
                    .then(minecraft -> minecraft.options.keyShift.setDown(true), 4).then(minecraft -> minecraft.options.keyShift.setDown(false), 10)
                    .logCar("got out");
            // the couch and the armchair of four eras sat on, seen from in front and from the side
            case "sitting" -> {
                s.then(minecraft -> minecraft.gui.setScreen(null), 2)
                        .land()
                        .dispelHexes()
                        .command("kill @e[type=!minecraft:player]")
                        .elsewhere()
                        .command("time set noon")
                        .command("gamemode survival @a")
                        .command("item replace entity @a weapon.mainhand with minecraft:air")
                        .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                        .command("execute at @a run fill ~-8 ~ ~-4 ~8 ~5 ~10 minecraft:air")
                        .command("execute at @a run fill ~-8 ~-1 ~-4 ~8 ~-1 ~10 minecraft:oak_planks")
                        .command("execute at @a run fill ~-8 ~ ~6 ~8 ~4 ~6 minecraft:smooth_quartz")
                        .anchor().then(minecraft -> {
                        }, 100);
                for (String era : new String[] {"1950s", "1970s", "1980s", "present"}) {
                    s.command("execute at @a run setblock ~-2 ~ ~5 scarlet:couch[facing=north,era=" + era + "]")
                            .command("execute at @a run setblock ~-1 ~ ~5 scarlet:couch[facing=north,era=" + era + "]")
                            .command("execute at @a run setblock ~ ~ ~5 scarlet:couch[facing=north,era=" + era + "]")
                            .command("execute at @a run setblock ~3 ~ ~5 scarlet:armchair[facing=north,era=" + era + "]").then(minecraft -> {
                            }, 6)
                            .useBlock(-1, 0, 5).then(minecraft -> {
                            }, 10)
                            .view(-1, 1.5, 1.4, -1, 0.7, 5).shot("sitting_couch_" + era, 4)
                            .view(2.4, 1.2, 4.4, -1, 0.7, 5).shot("sitting_couch_" + era + "_side", 4)
                            .playerCamera()
                            .then(minecraft -> minecraft.options.keyShift.setDown(true), 4).then(minecraft -> minecraft.options.keyShift.setDown(false), 10)
                            .useBlock(3, 0, 5).then(minecraft -> {
                            }, 10)
                            .view(3, 1.5, 1.6, 3, 0.7, 5).shot("sitting_armchair_" + era, 4)
                            .view(5.8, 1.2, 4.2, 3, 0.7, 5).shot("sitting_armchair_" + era + "_side", 4)
                            .playerCamera()
                            .then(minecraft -> minecraft.options.keyShift.setDown(true), 4).then(minecraft -> minecraft.options.keyShift.setDown(false), 10);
                }
                s.command("gamemode creative @a");
            }
            // bread toasted, popping up as toast; a telephone ringing and answered, then picked up to dial out; a television
            // switched on to its show
            case "kitchen" -> {
                s.then(minecraft -> minecraft.gui.setScreen(null), 2)
                        .land()
                        .dispelHexes()
                        .command("kill @e[type=!minecraft:player]")
                        .elsewhere()
                        .command("time set noon")
                        .command("gamemode survival @a")
                        .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                        .command("execute at @a run fill ~-6 ~ ~-3 ~6 ~5 ~8 minecraft:air")
                        .command("execute at @a run fill ~-6 ~-1 ~-3 ~6 ~-1 ~8 minecraft:oak_planks")
                        .command("execute at @a run fill ~-6 ~ ~5 ~6 ~ ~5 minecraft:smooth_quartz")
                        .anchor()
                        .command("execute at @a run setblock ~-1 ~1 ~5 scarlet:toaster[facing=north]")
                        .command("execute at @a run setblock ~2 ~1 ~5 scarlet:telephone[facing=north]")
                        .command("execute at @a run setblock ~-4 ~ ~4 scarlet:television[facing=north]")
                        .command("item replace entity @a weapon.mainhand with minecraft:bread 3").face(0, 30).then(minecraft -> {
                        }, 6)
                        .useBlock(-1, 1, 5).then(minecraft -> {
                        }, 20)
                        .view(-1, 2.3, 3.4, -1, 1.2, 5).shot("kitchen_toasting", 4)
                        .then(minecraft -> {
                        }, 100).shot("kitchen_toast_popped", 3).logDropped("popped")
                        .command("item replace entity @a weapon.mainhand with minecraft:air")
                        .ring(2, 1, 5).then(minecraft -> {
                        }, 30)
                        .view(2, 2.3, 3.4, 2, 1.2, 5).shot("kitchen_ringing", 4)
                        .playerCamera().hideHud(false).face(28, 32).useBlock(2, 1, 5).then(minecraft -> {
                        }, 6).shot("kitchen_answered", 4)
                        .then(minecraft -> {
                        }, 60).useBlock(2, 1, 5).then(minecraft -> {
                        }, 6).shot("kitchen_dialed", 4).hideHud(true)
                        .useBlock(-4, 0, 4).then(minecraft -> {
                        }, 100).logLiving("with the television on")
                        // a range switched on, and raw beef and a potato put down on its burners to cook
                        .command("kill @e[type=minecraft:item]")
                        .command("execute at @a run setblock ~4 ~ ~4 scarlet:stove[facing=north]")
                        .useBlock(4, 0, 4)
                        .command("item replace entity @a weapon.mainhand with minecraft:beef 2")
                        .useBlock(4, 0, 4).useBlock(4, 0, 4)
                        .command("item replace entity @a weapon.mainhand with minecraft:potato")
                        .useBlock(4, 0, 4).then(minecraft -> {
                        }, 20)
                        .view(4, 2.4, 2.4, 4, 0.9, 4).shot("kitchen_stove_cooking", 4)
                        .then(minecraft -> {
                        }, 230).shot("kitchen_stove_done", 2).logDropped("off the range")
                        .command("gamemode creative @a");
            }
            // townspeople sat straight down on a couch and an armchair in a Hex, seen from in front and from the side
            case "residentsit" -> {
                s.then(minecraft -> minecraft.gui.setScreen(null), 2)
                        .land()
                        .dispelHexes()
                        .command("kill @e[type=!minecraft:player]")
                        .elsewhere()
                        .command("difficulty easy")
                        .command("gamerule spawn_mobs false")
                        .command("execute as @a run scarlet hex build nothing")
                        .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                        .command("item replace entity @a weapon.mainhand with minecraft:air")
                        .command("time set noon")
                        .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                        .command("execute at @a run fill ~-8 ~ ~-4 ~8 ~5 ~10 minecraft:air")
                        .command("execute at @a run fill ~-8 ~-1 ~-4 ~8 ~-1 ~10 minecraft:oak_planks")
                        .command("execute at @a run fill ~-8 ~ ~7 ~8 ~4 ~7 minecraft:smooth_quartz")
                        .ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera().anchor()
                        .tap().then(minecraft -> {
                        }, 200)
                        .command("execute as @a run scarlet hex era present").then(minecraft -> {
                        }, 60)
                        .command("execute at @a run setblock ~-2 ~ ~5 scarlet:couch[facing=north]")
                        .command("execute at @a run setblock ~-1 ~ ~5 scarlet:couch[facing=north]")
                        .command("execute at @a run setblock ~ ~ ~5 scarlet:couch[facing=north]")
                        .command("execute at @a run setblock ~3 ~ ~5 scarlet:armchair[facing=north]")
                        .command("execute at @a run summon minecraft:zombie ~-2 ~ ~3 {PersistenceRequired:1b}")
                        .command("execute at @a run summon minecraft:skeleton ~ ~ ~3 {PersistenceRequired:1b}")
                        .command("execute at @a run summon minecraft:zombie ~3 ~ ~3 {PersistenceRequired:1b}").then(minecraft -> {
                        }, 60)
                        .seat(-2, 0, 5).seat(0, 0, 5).seat(3, 0, 5).then(minecraft -> {
                        }, 20)
                        .residents("seated")
                        .place(0, 0.1, -3).face(0, 0)
                        .view(0.5, 1.6, 1.4, 0.5, 0.8, 5).shot("residentsit_front", 6)
                        .view(5.6, 1.3, 4.2, 0.5, 0.8, 5).shot("residentsit_side", 4)
                        .view(-4.4, 1.3, 3.8, 0.5, 0.8, 5).shot("residentsit_other_side", 4)
                        .playerCamera()
                        .command("kill @e[type=!minecraft:player]")
                        .command("difficulty peaceful");
            }
            // someone thrown out of a Hex, seen close by along the way and where they come down, skid, lie and get up
            case "ejectpose" -> {
                s.then(minecraft -> minecraft.gui.setScreen(null), 2)
                        .land()
                        .dispelHexes()
                        .command("difficulty easy")
                        .command("kill @e[type=!minecraft:player]")
                        .elsewhere()
                        .command("execute as @a run scarlet hex build nothing")
                        .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                        .command("item replace entity @a weapon.mainhand with minecraft:air")
                        .command("time set noon")
                        .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                        .command("execute at @a run fill ~-12 ~ ~-6 ~12 ~10 ~110 minecraft:air")
                        .command("execute at @a run fill ~-12 ~-1 ~-6 ~12 ~-1 ~110 minecraft:grass_block")
                        .ensureUnsuited().face(0, 0).select(Spell.HEX).anchor()
                        .tap().then(minecraft -> {
                        }, 200)
                        .command("execute as @a run scarlet hex era present").then(minecraft -> {
                        }, 60)
                        .command("execute at @a run summon minecraft:zombie ~ ~ ~6 {PersistenceRequired:1b,Rotation:[180f,0f],"
                                + "equipment:{head:{id:\"minecraft:leather_helmet\",count:1}}}").then(minecraft -> {
                        }, 40)
                        .face(0, 4).view(-5, 2.5, -3, 0, 1.5, 6)
                        .hold(true).shot("ejectpose_held", 16)
                        .logThrown("held")
                        .hold(false).logThrown("let go").viewMob(7, 1, -3).shot("ejectpose_flying_a", 4).logThrown("flying a")
                        .viewMob(7, 1, -2).shot("ejectpose_flying_b", 6).logThrown("flying b")
                        .viewMob(-6, 2, -4).shot("ejectpose_flying_c", 8).logThrown("flying c");
                for (int k = 1; k <= 3; k++) {
                    s.then(minecraft -> {
                    }, 5).logThrown("thrown, " + k * 5 + " ticks after the third shot");
                }
                // brought down, skidding, lying winded and getting up, each caught as it happens
                s.until(minecraft -> {
                            com.yashjit.scarlet.client.hex.Ejections.Pose pose = thrownPose(minecraft);
                            return pose != null && pose.lie() > 0.3F && pose.roll() > 40.0F;
                        }, 200)
                        .viewMob(5, 1.5, -4).shot("ejectpose_skid", 0).logThrown("skid")
                        .until(minecraft -> {
                            com.yashjit.scarlet.client.hex.Ejections.Pose pose = thrownPose(minecraft);
                            return pose != null && pose.lie() >= 1.0F && pose.roll() == 0.0F;
                        }, 60)
                        .viewMob(4, 1.5, 3).shot("ejectpose_down", 0).logThrown("down")
                        .viewMob(4, 1.2, -3).shot("ejectpose_lying", 6).logThrown("lying")
                        .until(minecraft -> {
                            com.yashjit.scarlet.client.hex.Ejections.Pose pose = thrownPose(minecraft);
                            return pose != null && pose.lie() > 0.25F && pose.lie() < 0.75F;
                        }, 80)
                        .viewMob(-4, 1.2, 3).shot("ejectpose_rising", 0).logThrown("rising")
                        .until(minecraft -> thrownPose(minecraft) == null, 60)
                        .viewMob(4, 1.5, 3).shot("ejectpose_up", 4).logThrown("up")
                        .playerCamera()
                        .command("kill @e[type=!minecraft:player]")
                        .command("difficulty peaceful");
            }
            // a car driven into someone standing in its way and on into a wall; then struck with chaos bolts until it is
            // wrecked, and another blown up beside some TNT
            case "carhits" -> {
                s.then(minecraft -> minecraft.gui.setScreen(null), 2)
                        .land()
                        .dispelHexes()
                        .command("difficulty easy")
                        .command("kill @e[type=!minecraft:player]")
                        .elsewhere()
                        .command("gamemode survival @a")
                        .command("effect give @a minecraft:resistance 600 4 true")
                        .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                        .command("item replace entity @a weapon.mainhand with minecraft:air")
                        .command("time set noon")
                        .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                        .command("execute at @a run fill ~-10 ~ ~-4 ~10 ~8 ~46 minecraft:air")
                        .command("execute at @a run fill ~-10 ~-1 ~-4 ~10 ~-1 ~46 minecraft:smooth_stone")
                        .command("execute at @a run fill ~-6 ~ ~42 ~6 ~4 ~42 minecraft:stone_bricks")
                        .anchor()
                        .command("execute at @a run summon scarlet:parked_car ~ ~ ~3 {Rotation:[0f,0f],paint:1}")
                        .command("execute at @a run summon minecraft:zombie ~ ~ ~14 {NoAI:1b,PersistenceRequired:1b,Rotation:[180f,0f],"
                                + "equipment:{head:{id:\"minecraft:leather_helmet\",count:1}}}").then(minecraft -> {
                        }, 10)
                        .face(0, 10).getInCar().then(minecraft -> {
                        }, 10).logCar("got in").logLiving("before")
                        .camera(CameraType.THIRD_PERSON_BACK)
                        .walk(true).then(minecraft -> {
                        }, 20).logCar("going").logLiving("coming").shot("carhit_before", 0)
                        .view(5.5, 2.0, 12, 0, 1.0, 14).then(minecraft -> {
                        }, 2).logCar("closing").logLiving("closing")
                        .then(minecraft -> {
                        }, 2).shot("carhit_a", 0).logCar("at it").logLiving("at it")
                        .then(minecraft -> {
                        }, 2).shot("carhit_b", 0).logLiving("hit").logCar("having hit")
                        .then(minecraft -> {
                        }, 3).shot("carhit_c", 0).logLiving("knocked").playerCamera().camera(CameraType.THIRD_PERSON_BACK)
                        .then(minecraft -> {
                        }, 50).logCar("into the wall").shot("carhit_wall", 4).walk(false).then(minecraft -> {
                        }, 10)
                        .logCar("crashed").logLiving("after")
                        .camera(CameraType.FIRST_PERSON)
                        .then(minecraft -> minecraft.options.keyShift.setDown(true), 4).then(minecraft -> minecraft.options.keyShift.setDown(false), 10)
                        // back off a way, and bolt it
                        .place(0, 0.1, 30).face(0, 6).select(Spell.CHAOS_BOLT).then(minecraft -> {
                        }, 10);
                for (int k = 1; k <= 3; k++) {
                    s.tap().then(minecraft -> {
                    }, 14).logCar("bolted " + k);
                }
                s.view(-4.5, 2.4, 33, 0, 0.8, 39).shot("carhit_dented", 4)
                        // an iron ingot hammers some of it out
                        .command("item replace entity @a weapon.mainhand with minecraft:iron_ingot 2")
                        .getInCar().logCar("hammered")
                        .command("item replace entity @a weapon.mainhand with minecraft:air")
                        .command("execute as @a at @s run damage @e[type=scarlet:parked_car,limit=1,sort=nearest] 18 minecraft:player_attack by @s").then(minecraft -> {
                        }, 30)
                        .logCar("battered").shot("carhit_battered", 4)
                        .command("execute as @a at @s run damage @e[type=scarlet:parked_car,limit=1,sort=nearest] 40 scarlet:chaos_bolt by @s").then(minecraft -> {
                        }, 4)
                        .logCar("wrecked").shot("carhit_wreck_burning", 20).shot("carhit_wreck_burning_b", 40)
                        .getInCar().logCar("trying to get into the wreck")
                        .then(minecraft -> {
                        }, 220).logCar("burned out").shot("carhit_wreck_smoldering", 4)
                        // beaten apart for scrap
                        .command("execute as @a at @s run damage @e[type=scarlet:parked_car,limit=1,sort=nearest] 25 minecraft:player_attack by @s").then(minecraft -> {
                        }, 6)
                        .logCar("beaten apart")
                        // another, and TNT beside it
                        .command("execute at @a run summon scarlet:parked_car ~6 ~ ~32 {Rotation:[90f,0f],paint:3}")
                        .command("execute at @a run summon minecraft:tnt ~6 ~ ~30 {fuse:40}").then(minecraft -> {
                        }, 60)
                        .view(0, 3, 26, 6, 0.8, 32).shot("carhit_blown", 10)
                        .playerCamera()
                        .command("kill @e[type=!minecraft:player]")
                        .command("difficulty peaceful")
                        .command("gamemode creative @a");
            }
            // a wall clock of each era telling three in the afternoon, each close up, then twenty to eight in the morning
            case "clocks" -> {
                s.then(minecraft -> minecraft.gui.setScreen(null), 2)
                        .land()
                        .dispelHexes()
                        .command("kill @e[type=!minecraft:player]")
                        .elsewhere()
                        .command("time set 9000")
                        .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                        .command("execute at @a run fill ~-8 ~ ~-4 ~8 ~5 ~8 minecraft:air")
                        .command("execute at @a run fill ~-8 ~-1 ~-4 ~8 ~-1 ~8 minecraft:oak_planks")
                        .command("execute at @a run fill ~-8 ~ ~6 ~8 ~4 ~6 minecraft:smooth_quartz")
                        .anchor().then(minecraft -> {
                        }, 100);
                String[] clockEras = {"1950s", "1960s", "1970s", "1980s", "2000s", "present"};
                for (int k = 0; k < clockEras.length; k++) {
                    s.command("execute at @a run setblock ~" + (-5 + 2 * k) + " ~1 ~5 scarlet:wall_clock[facing=north,era=" + clockEras[k] + "]");
                }
                s.place(0, 0.1, -4).then(minecraft -> {
                        }, 10)
                        .view(0, 1.6, -1.5, 0, 1.4, 5).shot("clocks_three_pm", 4);
                for (int k = 0; k < clockEras.length; k++) {
                    int x = -5 + 2 * k;
                    s.view(x, 1.5, 4.25, x, 1.5, 5.4).shot("clock_" + clockEras[k], 4);
                }
                s.command("time set 1667").then(minecraft -> {
                        }, 10)
                        .view(0, 1.6, -1.5, 0, 1.4, 5).shot("clocks_seven_forty_am", 4)
                        .view(5, 1.5, 4.25, 5, 1.5, 5.4).shot("clock_present_seven_forty", 4)
                        .playerCamera()
                        .command("time set noon");
            }
            // a refrigerator of each era, shut, then swung open with the light on inside, by day and by night; and one
            // opened and shut as a player does, its door following
            case "fridges" -> {
                s.then(minecraft -> minecraft.gui.setScreen(null), 2)
                        .land()
                        .dispelHexes()
                        .command("kill @e[type=!minecraft:player]")
                        .elsewhere()
                        .command("time set noon")
                        .command("gamemode survival @a")
                        .command("item replace entity @a weapon.mainhand with minecraft:air")
                        .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                        .command("execute at @a run fill ~-9 ~ ~-4 ~7 ~5 ~8 minecraft:air")
                        .command("execute at @a run fill ~-9 ~-1 ~-4 ~7 ~-1 ~8 minecraft:oak_planks")
                        .command("execute at @a run fill ~-9 ~ ~6 ~7 ~4 ~6 minecraft:smooth_quartz")
                        .anchor().then(minecraft -> {
                        }, 100);
                String[] eras = {"1950s", "1960s", "1970s", "1980s", "2000s", "present"};
                for (int k = 0; k < eras.length; k++) {
                    s.command("execute at @a run setblock ~" + (-6 + 2 * k) + " ~ ~5 scarlet:refrigerator[facing=north,half=lower,era=" + eras[k] + "]")
                            .command("execute at @a run setblock ~" + (-6 + 2 * k) + " ~1 ~5 scarlet:refrigerator[facing=north,half=upper,era=" + eras[k] + "]");
                }
                s.then(minecraft -> {
                        }, 10)
                        .view(-1, 2.2, -3.5, -1, 1, 5).shot("fridges_shut", 4);
                for (int k = 0; k < eras.length; k++) {
                    s.command("execute at @a run setblock ~" + (-6 + 2 * k) + " ~ ~5 scarlet:refrigerator[facing=north,half=lower,open=true,era=" + eras[k] + "]")
                            .command("execute at @a run setblock ~" + (-6 + 2 * k) + " ~1 ~5 scarlet:refrigerator[facing=north,half=upper,open=true,era=" + eras[k] + "]");
                }
                s.then(minecraft -> {
                        }, 10)
                        .shot("fridges_open", 4);
                for (int k = 0; k < eras.length; k++) {
                    int x = -6 + 2 * k;
                    s.view(x + 1.6, 1.7, 2.3, x, 1, 5).shot("fridge_open_" + eras[k], 4);
                }
                s.command("time set midnight").then(minecraft -> {
                        }, 10)
                        .view(-1, 2.2, -3.5, -1, 1, 5).shot("fridges_open_night", 4)
                        .command("time set noon");
                for (int k = 0; k < eras.length; k++) {
                    // strictly, or each half would take the other's open door back
                    s.command("execute at @a run setblock ~" + (-6 + 2 * k) + " ~ ~5 scarlet:refrigerator[facing=north,half=lower,era=" + eras[k] + "] strict")
                            .command("execute at @a run setblock ~" + (-6 + 2 * k) + " ~1 ~5 scarlet:refrigerator[facing=north,half=upper,era=" + eras[k] + "] strict");
                }
                // the 1980s one, opened by hand and let go
                s.playerCamera().place(0, 0.1, 2.5).face(0, 20).then(minecraft -> {
                        }, 10)
                        .logBlock("before", 0, 0, 5)
                        .useBlock(0, 0, 5).then(minecraft -> {
                        }, 10)
                        .logBlock("opened", 0, 0, 5).shot("fridge_in_use", 2)
                        .then(minecraft -> {
                            if (minecraft.player != null) {
                                minecraft.player.closeContainer();
                            }
                        }, 10)
                        .logBlock("shut", 0, 0, 5)
                        .useBlock(0, 1, 5).then(minecraft -> {
                        }, 10)
                        .logBlock("opened from the top", 0, 0, 5)
                        .then(minecraft -> {
                            if (minecraft.player != null) {
                                minecraft.player.closeContainer();
                            }
                        }, 10)
                        .logBlock("shut again", 0, 0, 5)
                        .command("gamemode creative @a");
            }
            // a car driven through a ford, slowing as it wades, then off the end into deep water, its engine flooding, and
            // floating a moment before it goes down
            case "carwater" -> {
                s.then(minecraft -> minecraft.gui.setScreen(null), 2)
                        .land()
                        .dispelHexes()
                        .command("kill @e[type=!minecraft:player]")
                        .elsewhere()
                        .command("gamemode survival @a")
                        .command("effect give @a minecraft:resistance 600 4 true")
                        .command("effect give @a minecraft:water_breathing 600 0 true")
                        .command("item replace entity @a weapon.mainhand with minecraft:air")
                        .command("time set noon")
                        .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                        .command("execute at @a run fill ~-10 ~ ~-4 ~10 ~8 ~44 minecraft:air")
                        .command("execute at @a run fill ~-10 ~-5 ~-4 ~10 ~-1 ~44 minecraft:dirt")
                        .command("execute at @a run fill ~-10 ~-1 ~-4 ~10 ~-1 ~44 minecraft:grass_block")
                        // a ford, its water as deep as a slab stands
                        .command("execute at @a run fill ~-6 ~ ~12 ~6 ~ ~19 minecraft:smooth_stone_slab[type=bottom,waterlogged=true]")
                        // a deep pond after it
                        .command("execute at @a run fill ~-6 ~-4 ~24 ~6 ~-1 ~38 minecraft:water")
                        .anchor()
                        .command("execute at @a run summon scarlet:parked_car ~ ~ ~3 {Rotation:[0f,0f],paint:2}").then(minecraft -> {
                        }, 10)
                        .face(0, 10).getInCar().then(minecraft -> {
                        }, 10).logCar("got in")
                        .camera(CameraType.THIRD_PERSON_BACK)
                        .walk(true).then(minecraft -> {
                        }, 20).logCar("on the grass")
                        .then(minecraft -> {
                        }, 10).logCar("into the ford").shot("carwater_ford", 0)
                        .then(minecraft -> {
                        }, 10).logCar("wading").shot("carwater_wading", 0)
                        .then(minecraft -> {
                        }, 20).logCar("out of the ford")
                        .then(minecraft -> {
                        }, 20).logCar("into the pond").shot("carwater_splash", 0)
                        .then(minecraft -> {
                        }, 10).logCar("flooding").walk(false)
                        .view(-6, 3, 22, 0, 0, 28).shot("carwater_floating", 10).logCar("floating")
                        .walk(true).then(minecraft -> {
                        }, 20).walk(false).logCar("pressing on the pedal")
                        .then(minecraft -> {
                        }, 60).logCar("going down").shot("carwater_sinking", 0)
                        .then(minecraft -> {
                        }, 80).logCar("on the bottom").shot("carwater_bottom", 0)
                        .playerCamera().camera(CameraType.FIRST_PERSON)
                        .then(minecraft -> minecraft.options.keyShift.setDown(true), 4).then(minecraft -> minecraft.options.keyShift.setDown(false), 10)
                        .logCar("got out")
                        .command("kill @e[type=scarlet:parked_car]")
                        .command("gamemode creative @a");
            }
            // townspeople going about their days in a home: sitting down to the television, chatting, waving to the caster
            case "routines" -> {
                s.land()
                        .dispelHexes()
                        .command("kill @e[type=!minecraft:player]")
                        .elsewhere()
                        .command("difficulty easy")
                        .command("gamerule spawn_mobs false")
                        .command("execute as @a run scarlet hex build home")
                        .command("execute as @a run scarlet hex forget")
                        .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                        .command("item replace entity @a weapon.mainhand with minecraft:air")
                        .command("item replace entity @a weapon.offhand with minecraft:air")
                        .command("time set noon")
                        .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                        .command("execute at @a run fill ~-30 ~ ~-30 ~30 ~16 ~30 minecraft:air")
                        .ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera().anchor()
                        .tap().then(minecraft -> {
                        }, 430)
                        .command("execute as @a run scarlet hex era 1970s").then(minecraft -> {
                        }, 120)
                        // four townspeople in the living room and two out on the lawn, let fall onto the floor
                        .place(0, 2.5, 0)
                        .command("execute at @a run summon minecraft:zombie ~1 ~ ~1 {PersistenceRequired:1b}")
                        .command("execute at @a run summon minecraft:skeleton ~-1 ~ ~2 {PersistenceRequired:1b}")
                        .command("execute at @a run summon minecraft:zombie ~2 ~ ~-1 {PersistenceRequired:1b}")
                        .command("execute at @a run summon minecraft:creeper ~-2 ~ ~-1 {PersistenceRequired:1b}")
                        .command("execute at @a run summon minecraft:zombie ~3 ~ ~-9 {PersistenceRequired:1b}")
                        .command("execute at @a run summon minecraft:husk ~-3 ~ ~-9 {PersistenceRequired:1b}")
                        .place(0, 0.1, -12).face(0, 0)
                        .view(0, 2.3, -2.6, 0, 1.2, 3.5).shot("routines_a", 300).residents("a")
                        .view(2.6, 1.9, -2.4, -0.5, 0.9, 2.5).shot("routines_a_side", 4)
                        .view(0, 4, -16, 0, 1.5, -8).shot("routines_lawn_a", 4)
                        .view(0, 2.3, -2.6, 0, 1.2, 3.5).shot("routines_b", 300).residents("b")
                        .view(2.6, 1.9, -2.4, -0.5, 0.9, 2.5).shot("routines_b_side", 4)
                        .view(0, 4, -16, 0, 1.5, -8).shot("routines_lawn_b", 4)
                        .place(1.5, 0.1, -6).face(180, 0)
                        .view(0, 2.3, -2.6, 0, 1.2, 3.5).shot("routines_c", 300).residents("c")
                        // someone new out on the sidewalk, too far from any seat to go in, and the caster walking up
                        .place(0, 0.1, -40).face(0, 0)
                        .command("execute at @a run summon minecraft:zombie ~ ~ ~22 {PersistenceRequired:1b}").then(minecraft -> {
                        }, 30)
                        .place(0, 0.1, -21.5).face(0, 0)
                        .view(-2.2, 2.0, -21, 0, 1.5, -18).shot("routines_wave", 14).shot("routines_wave_b", 9).residents("wave")
                        .command("difficulty peaceful").playerCamera();
            }
            // the Darkhold held, read and taking hold: the tome in the hand and opening as it is read, the veins at the
            // edges of the view as the corruption deepens, and a corrupted caster's magic beside a clean one's
            // reading the Darkhold in the first person, the open book before the view
            case "darkread" -> s
                    .land()
                    .command("item replace entity @a weapon.mainhand with scarlet:darkhold")
                    .command("scarlet corruption @p set 0")
                    .face(0, 0).playerCamera().hideHud(false)
                    .hold(true).shot("darkread_a", 20).shot("darkread_b", 20).hold(false)
                    .command("scarlet corruption @p set 0");
            case "darkhold" -> s
                    .land()
                    .command("kill @e[type=minecraft:mannequin]")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with scarlet:darkhold")
                    .command("item replace entity @a weapon.offhand with minecraft:air")
                    .command("scarlet corruption @p set 0")
                    .command("time set noon")
                    .ensureUnsuited().face(0, 0)
                    .playerCamera().hideHud(false).shot("darkhold_held", 12)
                    .inventory().shot("darkhold_inventory", 10).then(minecraft -> minecraft.gui.setScreen(null), 4)
                    // a page is read every three seconds
                    .hold(true).shot("darkhold_reading", 24).shot("darkhold_reading_page", 50).hold(false)
                    .hideHud(true)
                    .look(2.6, 40, 6, 1.2).shot("darkhold_held_front", 6).look(2.6, 120, 6, 1.2).shot("darkhold_held_side", 4)
                    .look(2.6, 30, 10, 1.4).hold(true).shot("darkhold_reading_front", 24)
                    .look(2.4, 90, 8, 1.3).shot("darkhold_reading_side", 6).hold(false)
                    .playerCamera().hideHud(false)
                    .command("scarlet corruption @p set 45").then(minecraft -> {
                    }, 60).shot("darkhold_veins_45", 2)
                    .command("scarlet corruption @p set 90").then(minecraft -> {
                    }, 80).shot("darkhold_veins_90", 2)
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .select(Spell.CHAOS_BOLT).hideHud(true)
                    .look(5.0, 90, 4, 1.3).hold(true).shot("darkhold_bolt_a", 3).shot("darkhold_bolt_b", 2).hold(false).shot("darkhold_bolt_after", 6)
                    .select(Spell.CHAOS_SHIELD).look(3.4, 35, 6, 1.3).hold(true).shot("darkhold_shield", 14).hold(false)
                    .command("scarlet corruption @p set 0").then(minecraft -> {
                    }, 10)
                    .hold(true).shot("darkhold_shield_clean", 14).hold(false)
                    .select(Spell.CHAOS_BOLT);
            // the tome itself: carried, then read, rising out of the hand to float open before the reader and turning
            // its pages, in the first person and from all around, at noon and at midnight, and sinking back into the hand
            case "tome" -> s
                    .land()
                    .command("kill @e[type=minecraft:mannequin]")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with scarlet:darkhold")
                    .command("item replace entity @a weapon.offhand with minecraft:air")
                    .command("scarlet corruption @p set 0")
                    .command("time set noon")
                    .ensureUnsuited().face(0, 0)
                    .then(minecraft -> minecraft.gui.hud.getChat().clearMessages(false), 1)
                    .playerCamera().hideHud(false).shot("tome_carried", 12)
                    .face(30, 25).shot("tome_carried_down", 4).face(0, 0)
                    .inventory().shot("tome_inventory", 10).then(minecraft -> minecraft.gui.setScreen(null), 4)
                    // hiding the HUD hides your hands, and the book is drawn among them
                    .hold(true).shot("tome_rising", 3).shot("tome_opening", 5).shot("tome_open", 24).shot("tome_turning", 25).hold(false)
                    .shot("tome_closing", 3).shot("tome_back", 14)
                    .hideHud(true)
                    .look(2.6, 30, 10, 1.4).hold(true).shot("tome_front", 30)
                    .look(2.4, 90, 8, 1.3).shot("tome_side", 6)
                    .look(2.6, 155, 14, 1.6).shot("tome_behind", 6)
                    .look(1.5, 15, 28, 1.8).shot("tome_close", 6).hold(false)
                    .command("time set midnight").then(minecraft -> {
                    }, 10)
                    .look(2.6, 30, 10, 1.4).hold(true).shot("tome_night", 30)
                    .playerCamera().hideHud(false).shot("tome_night_view", 6).hold(false)
                    .command("time set noon");
            // dreamwalking: choosing where to go, sitting down and rising, the spirit going into a cow by where the player
            // would wake and looking back at the body it left, the body up close, clean and corrupted, and a blow to it
            // snapping the spirit back; then into a piglin in the Nether, and waking with the use key
            case "dream" -> s
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=!minecraft:player]")
                    .command("difficulty peaceful")
                    .command("time set noon")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .command("item replace entity @a weapon.offhand with minecraft:air")
                    .command("item replace entity @a hotbar.8 with scarlet:darkhold")
                    .command("scarlet corruption @p set 0")
                    .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                    .command("execute at @a run fill ~-12 ~ ~-4 ~12 ~6 ~30 minecraft:air")
                    .command("execute at @a run spawnpoint @a ~ ~ ~20")
                    .command("execute at @a run summon minecraft:cow ~ ~ ~20 {PersistenceRequired:1b,Rotation:[180f,0f]}")
                    .ensureUnsuited().face(0, 0).playerCamera().select(Spell.DREAMWALK).hideHud(false)
                    // casting it: the dimensions to choose from
                    .tap().shot("dream_picker", 12)
                    .then(minecraft -> {
                        if (minecraft.gui.screen() != null) {
                            minecraft.gui.screen().keyPressed(new KeyEvent(InputConstants.KEY_1, 0, 0));
                        }
                    }, 0)
                    // sitting down and rising as the dark closes in, then seen from outside
                    .shot("dream_rise_a", 10).shot("dream_rise_b", 12)
                    .look(3.2, 35, 8, 0.9).hideHud(true).shot("dream_rise_outside", 2)
                    // the spirit leaves, and the view opens out of the dark into the cow's
                    .dreamLog("departing").then(minecraft -> {
                    }, 24).dreamLog("away").dreamCamera().hideHud(false).shot("dream_inside_open", 1).shot("dream_inside", 18)
                    .subjectBody().aimHeldAtSubject().shot("dream_looking_back", 6)
                    .walk(true).shot("dream_walk", 30).walk(false).dreamLog("walked")
                    // the cow seen from outside, its eyes burning with the spirit in it
                    .subjectHeld().look(3.4, 30, 4, 1.0).hideHud(true).shot("dream_possessed", 4)
                    // the body it left, up close, clean and then corrupted
                    .subjectBody().look(2.6, 25, 6, 0.8).hideHud(true).shot("dream_body_front", 6)
                    .look(3.0, 115, 16, 0.8).shot("dream_body_side", 4)
                    .look(2.2, 180, 4, 0.9).shot("dream_body_back", 4)
                    .command("scarlet corruption @p set 75").then(minecraft -> {
                    }, 44).look(2.6, 25, 6, 0.8).shot("dream_body_dark", 4)
                    .command("scarlet corruption @p set 0")
                    .dreamCamera().hideHud(false).then(minecraft -> {
                    }, 30).shot("dream_inside_hud", 2)
                    // a blow to the body snaps the spirit back into it
                    .command("damage @e[type=scarlet:dream_body,limit=1] 1")
                    .shot("dream_woke_a", 1).shot("dream_woke_b", 6).dreamLog("woke")
                    .look(3.0, 30, 8, 1.0).hideHud(true).shot("dream_standing", 2)
                    .playerCamera()
                    // a room in the Nether with a piglin in it, where the spirit remembers standing
                    .command("execute in minecraft:the_nether run forceload add 0 0").then(minecraft -> {
                    }, 60)
                    .command("execute in minecraft:the_nether run fill -4 89 -4 4 89 4 minecraft:netherrack")
                    .command("execute in minecraft:the_nether run fill -4 90 -4 4 94 4 minecraft:air")
                    .command("difficulty easy")
                    .command("execute in minecraft:the_nether run summon minecraft:piglin 0 90 3 "
                            + "{PersistenceRequired:1b,IsImmuneToZombification:1b,Rotation:[180f,0f]}")
                    .rememberStanding(Level.NETHER, new BlockPos(0, 90, 0))
                    .then(minecraft -> {
                    }, 160)
                    .face(0, 0).hideHud(false)
                    .then(minecraft -> Services.NETWORK.sendToServer(DreamPayload.go(Level.NETHER)), 0)
                    .then(minecraft -> {
                    }, 110).dreamLog("in the Nether").dreamCamera().shot("dream_nether", 12)
                    .turnHeld(150.0F).shot("dream_nether_turned", 8)
                    // waking with the use key
                    .tap().shot("dream_nether_woke_a", 1).shot("dream_nether_woke_b", 10).dreamLog("home")
                    .command("difficulty peaceful")
                    .command("execute in minecraft:the_nether run forceload remove 0 0")
                    .command("kill @e[type=!minecraft:player]")
                    .command("item replace entity @a hotbar.8 with minecraft:air")
                    .select(Spell.CHAOS_BOLT);
            // the mod's settings: the tiara in the corner of the game's options, the panel it opens, and the keys picking
            // and changing a setting and stepping the quality, each put back as it was
            case "settings" -> s
                    .then(minecraft -> minecraft.gui.setScreen(new OptionsScreen(null, minecraft.options)), 12)
                    .shot("settings_options", 2)
                    .then(SettingsScreen::open, 14)
                    .shot("settings_open", 2)
                    .key(InputConstants.KEY_DOWN).shot("settings_quality", 4)
                    .key(InputConstants.KEY_LEFT).shot("settings_quality_medium", 6)
                    .key(InputConstants.KEY_RIGHT)
                    .key(InputConstants.KEY_DOWN).key(InputConstants.KEY_RETURN).shot("settings_flashing_on", 8)
                    .key(InputConstants.KEY_RETURN)
                    .key(InputConstants.KEY_DOWN).key(InputConstants.KEY_DOWN).key(InputConstants.KEY_DOWN).key(InputConstants.KEY_DOWN)
                    .shot("settings_hex", 6)
                    .then(minecraft -> minecraft.gui.setScreen(null), 4);
            // on a dedicated server (-PshowcaseServer): suited up, a bolt cast, then dreamwalking into a pig nearby,
            // looking back at the body left behind and seeing it close, and a blow to it snapping the spirit back
            case "online" -> s
                    .command("gamemode creative @a")
                    .command("difficulty peaceful")
                    .command("time set noon")
                    .command("kill @e[type=!minecraft:player]")
                    .command("item replace entity @s armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @s weapon.mainhand with minecraft:air")
                    .command("item replace entity @s hotbar.8 with scarlet:darkhold")
                    .command("execute at @s run spawnpoint @s ~ ~ ~14")
                    .command("execute at @s run summon minecraft:pig ~ ~ ~14 {PersistenceRequired:1b,Rotation:[180f,0f]}")
                    .land().ensureUnsuited().face(0, 0).playerCamera().hideHud(false)
                    .suitUp().shot("online_suited", 40)
                    .select(Spell.CHAOS_BOLT).tap().shot("online_bolt", 1)
                    .select(Spell.DREAMWALK).then(minecraft -> {
                    }, 30)
                    .then(minecraft -> Services.NETWORK.sendToServer(DreamPayload.go(Level.OVERWORLD)), 80)
                    .dreamCamera().shot("online_inside", 10)
                    .subjectBody().aimHeldAtSubject().shot("online_looking_back", 6)
                    .look(2.6, 25, 6, 0.8).hideHud(true).shot("online_body", 6)
                    .dreamCamera().hideHud(false)
                    .command("damage @e[type=scarlet:dream_body,limit=1] 1")
                    .shot("online_woke", 10)
                    .suitUp().then(minecraft -> {
                    }, 40)
                    .command("item replace entity @s hotbar.8 with minecraft:air")
                    // a Hex and its town raised on the server, on ground no earlier run has built on, an era called up
                    // in it, and a blast inside it that mends itself
                    .command("scarlet hex dispel all")
                    .command("scarlet hex build town")
                    .elsewhere()
                    .face(0, 0).select(Spell.HEX).tap().then(minecraft -> {
                    }, 320)
                    .look(26.0, 150, 30, 2.0).hideHud(true).shot("online_town", 4)
                    .command("scarlet hex era 1950s").playerCamera().face(0, 11).then(minecraft -> {
                    }, 100)
                    .shot("online_era", 4)
                    .command("execute at @s run summon minecraft:tnt ^ ^ ^8 {fuse:30}")
                    .shot("online_blast", 44).shot("online_mending", 120).shot("online_mended", 200)
                    // and winds a scene back over the network: a cow comes along, wanders off, and is gone again
                    .command("execute at @s run summon minecraft:cow ^ ^ ^5 {Tags:[\"rw_walker\"],NoAI:1b}").then(minecraft -> {
                    }, 30)
                    .command("execute as @e[tag=rw_walker] at @s run tp @s ~4 ~ ~").then(minecraft -> {
                    }, 20)
                    .shot("online_before_rewind", 2)
                    .remote(ShowrunnerPayload.REWIND, 1).shot("online_rewinding", 10).then(minecraft -> {
                    }, 40)
                    .remote(ShowrunnerPayload.REWIND, 0).shot("online_rewound", 10)
                    .command("scarlet hex dispel").then(minecraft -> {
                    }, 100)
                    .select(Spell.CHAOS_BOLT);
            // leaving the game with the spirit away: quitting, or the game crashing straight after a save
            case "dreamquit", "dreamcrash" -> s
                    .land()
                    .command("kill @e[type=!minecraft:player]")
                    .command("difficulty peaceful")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .command("item replace entity @a hotbar.8 with scarlet:darkhold")
                    .command("execute at @a run spawnpoint @a ~ ~ ~12")
                    .command("execute at @a run summon minecraft:pig ~ ~ ~12 {PersistenceRequired:1b}")
                    .dreamLog("before")
                    .then(minecraft -> Services.NETWORK.sendToServer(DreamPayload.go(Level.OVERWORLD)), 70)
                    .dreamLog("away, leaving")
                    .then(minecraft -> {
                        IntegratedServer server = minecraft.getSingleplayerServer();
                        if (server != null && "dreamcrash".equals(SCENE)) {
                            server.execute(() -> {
                                server.saveEverything(false, true, true);
                                Scarlet.LOG.info("Showcase: saved, crashing with the spirit away");
                                Runtime.getRuntime().halt(0);
                            });
                        }
                    }, 40);
            // where the player is on coming back, after leaving or crashing with the spirit away
            case "dreamcheck" -> s.then(minecraft -> {
            }, 40).dreamLog("on coming back");
            // a home raised on open ground and looked round inside, in three eras: the living room, the kitchen, upstairs
            case "furnished" -> {
                s.land()
                        .dispelHexes()
                        .command("kill @e[type=!minecraft:player]")
                        .elsewhere()
                        .command("execute as @a run scarlet hex build home")
                        .command("execute as @a run scarlet hex forget")
                        .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                        .command("item replace entity @a weapon.mainhand with minecraft:air")
                        .command("item replace entity @a weapon.offhand with minecraft:air")
                        .command("time set noon")
                        .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                        .command("execute at @a run fill ~-30 ~ ~-30 ~30 ~16 ~30 minecraft:air")
                        .ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera().anchor()
                        .tap().then(minecraft -> {
                        }, 430);
                for (String era : new String[] {"1950s", "1970s", "present"}) {
                    s.command("execute as @a run scarlet hex era " + era).then(minecraft -> {
                            }, 160)
                            .view(0, 2.3, -2.6, 0, 1.2, 3.5).shot("furnished_" + era + "_couch", 6)
                            .view(0.5, 2.0, 2.4, -1.5, 0.9, -2.4).shot("furnished_" + era + "_tv", 4)
                            .view(2.5, 2.0, 2.4, -1.5, 0.9, -2.4).shot("furnished_" + era + "_tv_b", 4)
                            .view(0, 2.4, -1, -4.5, 1.2, 2.5).shot("furnished_" + era + "_kitchen_a", 4)
                            .view(0, 2.4, -1, 4.5, 1.2, 2.5).shot("furnished_" + era + "_kitchen_b", 4)
                            .view(0, 7.3, -1.5, 0, 6.3, 3.5).shot("furnished_" + era + "_upstairs", 4);
                }
                s.playerCamera();
            }
            // the founding from the caster's eyes alone, without the circling view: down onto the floor, where the Hex
            // bursts out of them as they stand
            case "stepout" -> s
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=!minecraft:player]")
                    .elsewhere()
                    .command("execute as @a run scarlet hex build home")
                    .command("execute as @a run scarlet hex forget")
                    .command("time set noon")
                    .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                    .command("execute at @a run fill ~-24 ~ ~-24 ~24 ~16 ~24 minecraft:air")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .then(minecraft -> com.yashjit.scarlet.config.ScarletClientConfig.get().cinematicFounding = false, 0)
                    .ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera().anchor()
                    .tap()
                    .shot("step_rising", 290).shot("step_down", 40).shot("step_burst", 12).shot("step_spread", 30)
                    .then(minecraft -> com.yashjit.scarlet.config.ScarletClientConfig.get().cinematicFounding = true, 0)
                    .view(-7, 4, -13, 0, 2, -4).shot("step_after", 4)
                    .playerCamera();
            case "ruin" -> s
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=!minecraft:player]")
                    .elsewhere()
                    .command("execute as @a run scarlet hex build home")
                    .command("execute as @a run scarlet hex forget")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .command("item replace entity @a weapon.offhand with minecraft:air")
                    .command("time set noon")
                    .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                    .command("execute at @a run fill ~-30 ~ ~-30 ~30 ~16 ~30 minecraft:air")
                    // a ruined cottage just ahead: its floor, crumbling walls fallen in here and there, no roof, weeds
                    // growing up inside it
                    .command("execute at @a run fill ~-4 ~-1 ~3 ~4 ~-1 ~11 minecraft:cobblestone")
                    .command("execute at @a run fill ~-4 ~ ~3 ~4 ~2 ~3 minecraft:mossy_cobblestone")
                    .command("execute at @a run fill ~-4 ~ ~11 ~4 ~3 ~11 minecraft:cobblestone")
                    .command("execute at @a run fill ~-4 ~ ~4 ~-4 ~3 ~10 minecraft:cobblestone")
                    .command("execute at @a run fill ~4 ~ ~4 ~4 ~1 ~10 minecraft:mossy_cobblestone")
                    .command("execute at @a run fill ~-2 ~1 ~3 ~1 ~2 ~3 minecraft:air")
                    .command("execute at @a run fill ~4 ~ ~6 ~4 ~1 ~8 minecraft:air")
                    .command("execute at @a run fill ~-4 ~2 ~7 ~-4 ~3 ~10 minecraft:air")
                    .command("execute at @a run fill ~1 ~2 ~11 ~4 ~3 ~11 minecraft:air")
                    .command("execute at @a run fill ~-3 ~ ~4 ~3 ~ ~10 minecraft:short_grass replace minecraft:air")
                    .ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera().anchor()
                    .view(-13, 8, -9, 0, 2, 7).shot("ruin_before", 10)
                    // cast through the caster's own view, which the server follows only while it is theirs: carried in
                    // through its fallen front wall, made over and raised around them, and out onto its stoop
                    .playerCamera()
                    .tap().shot("ruin_a", 40).shot("ruin_b", 70).shot("ruin_c", 70).shot("ruin_d", 70).shot("ruin_e", 70)
                    .shot("ruin_land", 25).shot("ruin_out", 25)
                    .view(-13, 9, -9, 0, 5, 7).shot("ruin_front", 40)
                    .view(13, 11, 26, 0, 5, 7).shot("ruin_back", 4)
                    .view(-2.5, 2.4, 9, 2, 2.2, 6).shot("ruin_inside", 4)
                    .view(-2.5, 7.4, 9, 2, 7.2, 6).shot("ruin_upstairs", 4)
                    .playerCamera();
            case "village" -> s
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=!minecraft:player]")
                    .elsewhere()
                    .command("execute as @a run scarlet hex build home")
                    .command("execute as @a run scarlet hex forget")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .command("item replace entity @a weapon.offhand with minecraft:air")
                    .command("time set noon")
                    .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                    .command("execute at @a run fill ~-30 ~ ~-30 ~30 ~16 ~30 minecraft:air")
                    // a village house standing just ahead, as a village would have it
                    .command("execute at @a run place template minecraft:village/plains/houses/plains_medium_house_1 ~-4 ~-1 ~4")
                    .command("execute at @a run fill ~-8 ~-2 ~ ~12 ~12 ~20 minecraft:air replace minecraft:jigsaw")
                    .ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera().anchor()
                    .view(-14, 9, -8, 0, 3, 8).shot("village_before", 10)
                    .playerCamera()
                    .tap().shot("village_a", 60).shot("village_b", 120).shot("village_c", 150).shot("village_land", 25).shot("village_out", 25)
                    .view(-14, 9, -8, 0, 3, 8).shot("village_after", 40)
                    .view(14, 10, 26, 0, 4, 8).shot("village_back", 4)
                    .playerCamera();
            case "suburb" -> s
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=!minecraft:player]")
                    .elsewhere()
                    .command("execute as @a run scarlet hex build town")
                    .command("execute as @a run scarlet hex forget")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .command("item replace entity @a weapon.offhand with minecraft:air")
                    .command("time set noon")
                    .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                    .command("execute at @a run fill ~-48 ~ ~-48 ~48 ~16 ~48 minecraft:air")
                    .ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera().anchor()
                    .tap().then(minecraft -> {
                    }, 420)
                    .command("execute as @a run scarlet hex era sixties")
                    .command("execute as @a at @s run scarlet hex size 56").then(minecraft -> {
                    }, 560)
                    .fly().view(-6, 42, -40, 0, 0, -6).shot("suburb_over", 10)
                    .view(-34, 2.6, -14, 10, 3.5, -14).shot("suburb_street", 6)
                    .view(36, 9, -44, 4, 4, -24).shot("suburb_across", 6)
                    .view(-11, 6, -21, 0, 6, 0).shot("suburb_home", 6)
                    .playerCamera();
            case "finale" -> s
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=!minecraft:player]")
                    .command("execute as @a run scarlet hex build town")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .command("item replace entity @a weapon.offhand with minecraft:air")
                    .command("time set noon")
                    .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                    .command("execute at @a run fill ~-48 ~ ~-48 ~48 ~16 ~48 minecraft:air")
                    .ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera().anchor()
                    .tap().then(minecraft -> {
                    }, 420)
                    // in color, so its slips into black and white show
                    .command("execute as @a run scarlet hex era 1970s")
                    .command("execute as @a at @s run scarlet hex size 32").then(minecraft -> {
                    }, 300)
                    // out on the street in front of it, back to it
                    .place(0, 1, -15).land().face(180, 0)
                    // the Hex falls in on the town, the caster's home last of all
                    .view(14, 9, -22, 0, 4, -1).shot("finale_before", 4)
                    .command("execute as @a run scarlet hex dispel")
                    .shot("finale_fall_a", 50).shot("finale_fall_b", 50)
                    // the wall reaches the home and lets it go: it holds on, glitching through the eras, even once the Hex has gone
                    .shot("finale_reached", 22).shot("finale_glitch_a", 20).shot("finale_glitch_b", 3).shot("finale_glitch_c", 3)
                    .view(7, 5, -15, 0, 5, -2).shot("finale_glitch_d", 24).shot("finale_glitch_e", 3).shot("finale_glitch_f", 3)
                    .view(14, 9, -22, 0, 4, -1).shot("finale_glitch_g", 36).shot("finale_glitch_h", 3).shot("finale_glitch_i", 3)
                    // its caster's clothes slip through the eras with it
                    .look(3.6, 15, 8, 1.1).shot("finale_outfit_a", 4).shot("finale_outfit_b", 3).shot("finale_outfit_c", 3)
                    // then it goes the way it went up, backward, and the land comes back as it was
                    .view(14, 9, -22, 0, 4, -1).shot("finale_going_a", 45).shot("finale_going_b", 50).shot("finale_going_c", 60)
                    .shot("finale_going_d", 60).shot("finale_going_e", 60).shot("finale_going_f", 50)
                    .shot("finale_gone", 60)
                    .playerCamera();
            // a blast inside the Hex mending itself: TNT goes off by a little stone hut with a chest in it, and the crater
            // closes back in from its edge over ten seconds, nothing dropped and the chest still full
            case "mend" -> s
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=!minecraft:player]")
                    .command("execute as @a run scarlet hex build nothing")
                    .command("time set noon")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                    .command("execute at @a run fill ~-16 ~ ~-16 ~16 ~10 ~16 minecraft:air")
                    .command("execute at @a run fill ~-3 ~ ~7 ~3 ~3 ~12 minecraft:stone_bricks hollow")
                    .command("execute at @a run fill ~ ~ ~7 ~ ~1 ~7 minecraft:air")
                    .command("execute at @a run setblock ~1 ~ ~10 minecraft:chest[facing=north]{Items:[{Slot:0b,id:\"minecraft:diamond\",count:5}]}")
                    .command("execute at @a run setblock ~-2 ~1 ~6 minecraft:wall_torch[facing=north]")
                    .command("execute at @a run setblock ~2 ~ ~6 minecraft:poppy")
                    .ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera().anchor()
                    .tap().then(minecraft -> {
                    }, 140)
                    .view(-9, 5, 2, 0, 1, 9)
                    .shot("mend_before", 4)
                    .command("execute at @a run summon minecraft:tnt ~2.5 ~ ~5.5 {fuse:30}")
                    .shot("mend_lit", 20).shot("mend_blast", 14)
                    .shot("mend_a", 30).shot("mend_b", 40).shot("mend_c", 40).shot("mend_d", 40).shot("mend_e", 40).shot("mend_done", 40)
                    .command("execute at @a run data get block ~1 ~ ~10 Items")
                    .playerCamera().hideHud(false)
                    .shot("mend_chest", 10);
            // the home a fallen Hex leaves, seen whole from across the street: it steps back through the eras one at a
            // time, each sweeping round it and up it, then goes a block at a time
            case "fallen" -> {
                s.land()
                        .dispelHexes()
                        .command("kill @e[type=!minecraft:player]")
                        .command("execute as @a run scarlet hex build home")
                        .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                        .command("item replace entity @a weapon.mainhand with minecraft:air")
                        .command("time set noon")
                        .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                        .command("execute at @a run fill ~-40 ~ ~-40 ~40 ~16 ~40 minecraft:air")
                        .ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera().anchor()
                        .tap().then(minecraft -> {
                        }, 420)
                        .command("execute as @a run scarlet hex era 1970s").then(minecraft -> {
                        }, 200)
                        // out across the street from its front, looking back at it
                        .place(0, 1, -22).land()
                        .view(-16, 9, -26, 0, 4, 0)
                        .command("execute as @a run scarlet hex dispel")
                        .shot("fallen_wall", 60).then(minecraft -> {
                        }, 80);
                for (char frame = 'a'; frame <= 'z'; frame++) {
                    s.shot("fallen_" + frame, 8);
                }
                s.shot("fallen_going", 100).shot("fallen_gone", 300).playerCamera();
            }
            case "crossings" -> s
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=!minecraft:player]")
                    .command("execute as @a run scarlet hex build nothing")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                    .command("execute at @a run fill ~-32 ~ ~-32 ~32 ~12 ~32 minecraft:air")
                    // arrows stuck in the ground where the Hex is about to spread
                    .command("execute at @a run summon minecraft:arrow ~3 ~1.5 ~9 {Motion:[0.0,-1.0,0.0],pickup:1b}")
                    .command("execute at @a run summon minecraft:arrow ~-4 ~1.5 ~13 {Motion:[0.0,-1.0,0.0],pickup:1b}")
                    .command("execute at @a run summon minecraft:arrow ~1 ~1.5 ~17 {Motion:[0.0,-1.0,0.0],pickup:1b}")
                    .ensureUnsuited().face(0, 0).select(Spell.HEX)
                    .look(7.0, 180, 32, 1.0)
                    .tap().shot("rewrite_swept_a", 22).shot("rewrite_swept_b", 10).then(minecraft -> {
                    }, 40)
                    .command("execute as @a run scarlet hex era 1970s").then(minecraft -> {
                    }, 110)
                    // up by the wall, watched from behind the caster and off to one side
                    .command("execute as @a at @s run tp @s ~ ~ ~16")
                    .look(5.0, 215, 9, 1.6).then(minecraft -> {
                    }, 20)
                    .command("execute at @a run summon minecraft:arrow ~ ~2 ~12 {Motion:[0.0,0.05,-2.0],pickup:1b}")
                    .shot("rewrite_arrow", 1).shot("rewrite_petals", 6).shot("rewrite_flower", 30)
                    .command("execute at @a run summon minecraft:fireball ~ ~3 ~14 {Motion:[0.0,0.0,-1.0],acceleration_power:0.0d,ExplosionPower:1b}")
                    .shot("rewrite_fireball", 4).shot("rewrite_firework", 12).shot("rewrite_firework_b", 14)
                    .command("execute at @a run summon minecraft:splash_potion ~ ~3 ~11 {Motion:[0.0,0.1,-0.9],"
                            + "Item:{id:\"minecraft:splash_potion\",count:1,components:{\"minecraft:potion_contents\":{potion:\"minecraft:swiftness\"}}}}")
                    .shot("rewrite_potion", 4).shot("rewrite_bubbles", 14).shot("rewrite_bubbles_b", 30)
                    .command("execute at @a run summon minecraft:tnt ~ ~0.5 ~9 {fuse:80s,Motion:[0.0,0.25,-0.45]}")
                    .shot("rewrite_tnt", 4).shot("rewrite_cake", 12).shot("rewrite_confetti", 26)
                    // what they left on the ground, inside the wall
                    .command("execute as @a at @s run tp @s ~ ~ ~4")
                    .look(4.0, 200, 40, 0.0).shot("rewrite_left", 30)
                    .command("execute as @a run scarlet hex dispel").then(minecraft -> {
                    }, 90)
                    .command("kill @e[type=!minecraft:player]");
            case "sky" -> s
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=!minecraft:player]")
                    .command("execute as @a run scarlet hex build home")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                    .command("execute at @a run fill ~-30 ~ ~-30 ~30 ~12 ~30 minecraft:air")
                    .ensureUnsuited().face(0, 0).select(Spell.HEX).playerCamera()
                    .tap().then(minecraft -> {
                    }, 420)
                    .command("execute as @a run scarlet hex era present").then(minecraft -> {
                    }, 120)
                    // the remote, beside the view
                    .hideHud(false).then(ShowrunnerScreen::open, 12).shot("sky_remote", 2)
                    .then(minecraft -> minecraft.gui.setScreen(null), 2).hideHud(true)
                    .look(22.0, 160, 18, 2.0).shot("sky_noon", 4)
                    // night falls over the Hex as the day races on to it
                    .remote(ShowrunnerPayload.TIME, HexSky.Time.NIGHT.ordinal()).shot("sky_lapse", 24).shot("sky_night", 70)
                    .remote(ShowrunnerPayload.WEATHER, HexSky.Weather.STORM.ordinal()).shot("sky_storm", 100)
                    .remote(ShowrunnerPayload.WEATHER, HexSky.Weather.CLEAR.ordinal()).remote(ShowrunnerPayload.TIME, HexSky.Time.DUSK.ordinal())
                    .shot("sky_dusk", 120)
                    // from outside the wall, the world's own noon
                    .look(70.0, 160, 14, 2.0).shot("sky_outside", 70)
                    .remote(ShowrunnerPayload.TIME, HexSky.Time.WORLD.ordinal())
                    .command("execute as @a run scarlet hex dispel").then(minecraft -> {
                    }, 100);
            case "town" -> s
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=minecraft:pig]")
                    .command("kill @e[type=minecraft:mannequin]")
                    .command("execute as @a run scarlet hex build town")
                    .command("time set noon")
                    // open grassland, with a player's hut standing in one of the lots for the town to leave alone
                    .command("execute at @a run fill ~-24 ~ ~-24 ~24 ~12 ~24 minecraft:air")
                    .command("execute at @a run fill ~-64 ~-1 ~-64 ~64 ~-1 ~64 minecraft:grass_block")
                    .command("execute at @a run fill ~-14 ~ ~3 ~-10 ~3 ~7 minecraft:cobblestone hollow")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .ensureUnsuited().face(0, 0).select(Spell.HEX)
                    .look(17, 180, 24, 2.0)
                    .tap().shot("town_found_a", 12).shot("town_found_b", 22).shot("town_found_c", 24).shot("town_found_d", 24)
                    .shot("town_found_e", 24).shot("town_burst", 16)
                    .look(80, 180, 55, 0.0).shot("town_spread_a", 16).shot("town_spread_b", 30).shot("town_spread_c", 60)
                    .look(9, 200, 12, 1.6).shot("town_home", 40)
                    .hold(true).then(minecraft -> {
                    }, 50)
                    .hold(false)
                    .look(115, 180, 58, 0.0).shot("town_grown_a", 60).shot("town_grown_b", 90)
                    .look(22, 120, 16, 1.5).shot("town_street", 4)
                    .command("execute as @a at @s run scarlet hex era 1970s").shot("town_70s_sweep", 14).shot("town_70s_street", 50)
                    .look(115, 180, 58, 0.0).shot("town_70s", 4)
                    .look(22, 120, 16, 1.5)
                    .command("execute as @a at @s run scarlet hex era 1980s").shot("town_80s_street", 60)
                    .command("execute as @a at @s run scarlet hex era present").shot("town_present_street", 60)
                    .command("execute as @a at @s run scarlet hex era 1950s").shot("town_50s_street", 60)
                    .look(115, 180, 58, 0.0)
                    .sneak(true).hold(true).shot("town_shrinking_a", 8).shot("town_shrinking_b", 8)
                    .look(30, 0, 28, 1.0).shot("town_shrinking_edge_a", 6).shot("town_shrinking_edge_b", 4).shot("town_shrinking_edge_c", 4)
                    .shot("town_shrinking_edge_d", 4)
                    .hold(false).sneak(false).shot("town_shrink_stop", 6)
                    .look(115, 180, 58, 0.0).shot("town_shrunk", 60)
                    .command("execute as @a at @s run scarlet hex dispel").shot("town_collapse_a", 18).shot("town_collapse_b", 16)
                    .shot("town_gone", 50);
            case "founding" -> s
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=!minecraft:player]")
                    .elsewhere()
                    .command("execute as @a run scarlet hex build town")
                    .command("execute as @a run scarlet hex forget")
                    .command("time set noon")
                    .command("execute at @a run fill ~-24 ~ ~-24 ~24 ~12 ~24 minecraft:air")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .playerCamera()
                    .ensureUnsuited().face(0, 0).select(Spell.HEX)
                    .tap()
                    .shot("found_a", 14).shot("found_b", 26).shot("found_c", 30).shot("found_d", 60).shot("found_e", 60).shot("found_f", 60)
                    .shot("found_g", 40)
                    .shot("found_land", 12).shot("found_landed", 10)
                    .shot("found_burst_a", 3).shot("found_burst_b", 5).shot("found_burst_c", 12).shot("found_burst_d", 26)
                    .shot("found_after", 60);
            case "anchor" -> s
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=!minecraft:player]")
                    .command("execute as @a run scarlet hex build town")
                    .command("time set noon")
                    .command("execute at @a run fill ~-24 ~ ~-24 ~24 ~12 ~24 minecraft:air")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    // watched from where it stands, not circling: the caster's tendrils and each block landing, up close
                    .then(minecraft -> com.yashjit.scarlet.config.ScarletClientConfig.get().cinematicFounding = false, 0)
                    .ensureUnsuited().face(0, 0).select(Spell.HEX)
                    .tap()
                    .look(7, 150, 12, 2.2).shot("anchor_a", 40).shot("anchor_b", 1)
                    .look(9, 180, 10, 2.4).shot("anchor_c", 50).shot("anchor_d", 1).shot("anchor_e", 1)
                    .look(7, 205, 6, 2.8).shot("anchor_f", 30).shot("anchor_g", 1)
                    .look(12, 165, 24, 3.5).shot("anchor_h", 40).shot("anchor_i", 1)
                    .look(4.5, 60, 4, 2.2).shot("anchor_j", 30).shot("anchor_k", 1)
                    .look(10, 190, 15, 2.0).shot("anchor_l", 40)
                    .shot("anchor_m", 40).shot("anchor_done", 40)
                    .then(minecraft -> com.yashjit.scarlet.config.ScarletClientConfig.get().cinematicFounding = true, 0);
            case "memory" -> s
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=!minecraft:player]")
                    .command("execute as @a run scarlet hex forget")
                    .command("execute as @a run scarlet hex build town")
                    .command("time set noon")
                    .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                    .command("execute at @a run summon minecraft:marker ~ ~ ~ {Tags:[\"scarlet_origin\"]}")
                    .command("execute at @a run fill ~-24 ~ ~-24 ~24 ~12 ~24 minecraft:air")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .then(minecraft -> com.yashjit.scarlet.config.ScarletClientConfig.get().cinematicFounding = false, 0)
                    .ensureUnsuited().face(0, 0).select(Spell.HEX)
                    // the first town, seen from the same spot high over it each time, once the view has come through the
                    // wall; each Hex grown by holding the cast, as in play
                    .tap().then(minecraft -> {
                    }, 460)
                    .hold(true).then(minecraft -> {
                    }, 58).hold(false).then(minecraft -> {
                    }, 300)
                    .command("execute at @e[tag=scarlet_origin] run tp @a ~ ~ ~ 0 0")
                    .look(150, 180, 55, 0).shot("memory_first", 45)
                    .look(46, 150, 32, 0).shot("memory_first_near", 45)
                    .command("execute as @a run scarlet hex dispel").then(minecraft -> {
                    }, 160)
                    .look(150, 180, 55, 0).shot("memory_gone", 4)
                    // cast again a few blocks off where the home stood, facing another way: carried over to it, and it
                    // rises around them once they are there
                    .command("execute at @e[tag=scarlet_origin] run tp @a ~3 ~ ~2 90 0")
                    .look(14, 200, 18, 1.5)
                    .tap().shot("memory_again_drift", 6).shot("memory_again_over", 10).shot("memory_again_home", 40).then(minecraft -> {
                    }, 400)
                    .hold(true).then(minecraft -> {
                    }, 58).hold(false).then(minecraft -> {
                    }, 300)
                    .command("execute at @e[tag=scarlet_origin] run tp @a ~ ~ ~ 0 0")
                    .look(150, 180, 55, 0).shot("memory_again", 45)
                    .look(46, 150, 32, 0).shot("memory_again_near", 45)
                    .command("execute as @a run scarlet hex dispel").then(minecraft -> {
                    }, 160)
                    // cast far across the old town from its home: the town comes back around the caster
                    .command("execute at @e[tag=scarlet_origin] run tp @a ~36 ~ ~ 180 0")
                    .tap().then(minecraft -> {
                    }, 100)
                    .hold(true).then(minecraft -> {
                    }, 42).hold(false).then(minecraft -> {
                    }, 340)
                    // with no founding, nothing kept the middle of the home clear, so the player waits over the rooftops
                    .fly().command("execute at @e[tag=scarlet_origin] run tp @a ~ ~24 ~ 0 0")
                    .look(150, 180, 55, -24).shot("memory_shifted", 45)
                    .land()
                    .command("execute as @a run scarlet hex dispel").then(minecraft -> {
                    }, 160)
                    // a new town beside the old one, its Hex grown over the edge of it: the old town stays where it stood
                    .command("execute at @e[tag=scarlet_origin] run tp @a ~120 ~ ~ 90 0")
                    .tap().then(minecraft -> {
                    }, 460)
                    .hold(true).then(minecraft -> {
                    }, 70).hold(false).then(minecraft -> {
                    }, 340)
                    .command("execute at @e[tag=scarlet_origin] run tp @a ~84 ~ ~ 0 0")
                    .look(150, 180, 55, 0).shot("memory_overlap", 45)
                    .look(60, 120, 40, 0).shot("memory_overlap_near", 10)
                    .then(minecraft -> com.yashjit.scarlet.config.ScarletClientConfig.get().cinematicFounding = true, 0);
            case "crossing" -> s
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=!minecraft:player]")
                    .command("execute as @a run scarlet hex build nothing")
                    .command("time set noon")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5")
                    .command("execute at @a run summon minecraft:marker ~ ~ ~ {Tags:[\"scarlet_origin\"]}")
                    .command("execute at @a run fill ~-24 ~ ~-40 ~24 ~12 ~40 minecraft:air")
                    .command("execute at @a run fill ~-4 ~ ~6 ~-1 ~3 ~6 minecraft:red_wool")
                    .command("execute at @a run fill ~1 ~ ~6 ~4 ~3 ~6 minecraft:lime_wool")
                    .command("execute at @a run fill ~-2 ~ ~36 ~2 ~2 ~36 minecraft:blue_wool")
                    .ensureUnsuited().face(0, 0).select(Spell.HEX)
                    // through the caster's own eyes as they cast it: the era just comes over them, nothing comes through
                    .playerCamera().hideHud(true)
                    .tap().shot("cast_view_a", 0).shot("cast_view_b", 2).shot("cast_view_c", 2).shot("cast_view_d", 3).shot("cast_view_e", 6)
                    .then(minecraft -> {
                    }, 120)
                    // walking in, looking in
                    .command("execute at @e[tag=scarlet_origin] run tp @a ~ ~ ~27 180 4")
                    .then(minecraft -> {
                    }, 20)
                    .shot("cross_in_before", 0)
                    .walk(true).shot("cross_in_a", 10).shot("cross_in_b", 1).shot("cross_in_c", 1).shot("cross_in_d", 1).shot("cross_in_e", 1)
                    .shot("cross_in_f", 1).shot("cross_in_g", 1).shot("cross_in_h", 1).shot("cross_in_i", 1).shot("cross_in_j", 1)
                    .shot("cross_in_k", 1).shot("cross_in_l", 1).shot("cross_in_m", 1).walk(false).shot("cross_in_after", 10)
                    // walking out, looking out
                    .command("execute at @e[tag=scarlet_origin] run tp @a ~ ~ ~21 0 4")
                    .then(minecraft -> {
                    }, 30)
                    .walk(true).shot("cross_out_a", 10).shot("cross_out_b", 1).shot("cross_out_c", 1).shot("cross_out_d", 1).shot("cross_out_e", 1)
                    .shot("cross_out_f", 1).shot("cross_out_g", 1).shot("cross_out_h", 1).shot("cross_out_i", 1).shot("cross_out_j", 1)
                    .shot("cross_out_k", 1).shot("cross_out_l", 1).walk(false).shot("cross_out_after", 10)
                    // standing still outside as the wall sweeps out over you, then back in past you
                    .command("execute at @e[tag=scarlet_origin] run tp @a ~ ~ ~28 180 4")
                    .then(minecraft -> {
                    }, 30)
                    .command("execute as @a at @s run scarlet hex size 36")
                    .shot("cross_sweep_a", 2).shot("cross_sweep_b", 1).shot("cross_sweep_c", 1).shot("cross_sweep_d", 1).shot("cross_sweep_e", 1)
                    .shot("cross_sweep_f", 1).shot("cross_sweep_g", 1).shot("cross_sweep_h", 1).shot("cross_sweep_i", 1).shot("cross_sweep_j", 1)
                    .shot("cross_sweep_after", 20)
                    .command("execute as @a at @s run scarlet hex size 24")
                    .shot("cross_shrink_a", 2).shot("cross_shrink_b", 1).shot("cross_shrink_c", 1).shot("cross_shrink_d", 1).shot("cross_shrink_e", 1)
                    .shot("cross_shrink_f", 1).shot("cross_shrink_g", 1).shot("cross_shrink_h", 1).shot("cross_shrink_i", 1).shot("cross_shrink_j", 1)
                    .shot("cross_shrink_after", 20)
                    // walking in, seen from outside: the wall flares red where they pass, the red soaking out around them
                    // as rings run out across it
                    .command("execute at @e[tag=scarlet_origin] run tp @a ~ ~ ~27 180 0")
                    .then(minecraft -> {
                    }, 20)
                    .anchor().view(6.0, 2.5, 3.5, 0.0, 1.5, -3.0)
                    // stepped in half a block at a time, as the free camera keeps the keys from the player
                    .command(STEP_IN).command(STEP_IN).command(STEP_IN).command(STEP_IN).command(STEP_IN).command(STEP_IN)
                    .command(STEP_IN).command(STEP_IN)
                    .shot("cross_seen_a", 0).shot("cross_seen_b", 4).shot("cross_seen_c", 5).shot("cross_seen_d", 8)
                    .shot("cross_seen_after", 20)
                    // and a creature wandering in beside them
                    .command("execute at @e[tag=scarlet_origin] run summon minecraft:pig ~3 ~ ~27 {Tags:[\"scarlet_walker\"],NoAI:1b,Rotation:[180f,0f]}")
                    .then(minecraft -> {
                    }, 10)
                    .command(PIG_IN).command(PIG_IN).command(PIG_IN).command(PIG_IN).command(PIG_IN).command(PIG_IN).command(PIG_IN)
                    .command(PIG_IN)
                    .shot("cross_pig_a", 0).shot("cross_pig_b", 5).shot("cross_pig_c", 8)
                    .playerCamera();
            case "bigtown" -> s
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=!minecraft:player]")
                    .command("execute as @a run scarlet hex build town")
                    .command("time set noon")
                    .command("execute at @a run fill ~-24 ~ ~-24 ~24 ~12 ~24 minecraft:air")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .ensureUnsuited().face(0, 0).select(Spell.HEX)
                    .tap().then(minecraft -> {
                    }, 360)
                    .command("execute as @a at @s run scarlet hex size 96").then(minecraft -> {
                    }, 900)
                    .command("execute as @a at @s run scarlet hex era present").then(minecraft -> {
                    }, 220)
                    .look(70, 180, 60, 0.0).shot("big_top_a", 4)
                    .look(70, 0, 60, 0.0).shot("big_top_b", 4)
                    .look(30, 180, 30, 1.0).shot("big_main_a", 4)
                    .look(30, 90, 30, 1.0).shot("big_main_b", 4)
                    .look(30, 270, 30, 1.0).shot("big_main_c", 4)
                    .look(55, 45, 35, 1.0).shot("big_far_a", 4)
                    .look(55, 135, 35, 1.0).shot("big_far_b", 4)
                    .look(55, 225, 35, 1.0).shot("big_far_c", 4)
                    .look(55, 315, 35, 1.0).shot("big_far_d", 4);
            case "orchard" -> s
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=!minecraft:player]")
                    .command("execute as @a run scarlet hex build orchard")
                    .command("time set noon")
                    .command("execute at @a run fill ~-24 ~ ~-24 ~24 ~12 ~24 minecraft:air")
                    // trees standing where the orchard goes, for it to turn into fruit trees
                    .command("execute at @a run place feature minecraft:oak ~12 ~ ~16")
                    .command("execute at @a run place feature minecraft:birch ~-14 ~ ~18")
                    .command("execute at @a run place feature minecraft:oak ~20 ~ ~-14")
                    .command("execute at @a run place feature minecraft:spruce ~-20 ~ ~-16")
                    .command("execute at @a run place feature minecraft:oak ~-8 ~ ~30")
                    .command("execute at @a run place feature minecraft:birch ~28 ~ ~6")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .ensureUnsuited().face(0, 0).select(Spell.HEX)
                    .look(30, 160, 35, 1.0).shot("orchard_before", 4)
                    .tap().then(minecraft -> {
                    }, 360)
                    .command("execute as @a at @s run scarlet hex size 48").then(minecraft -> {
                    }, 520)
                    .command("execute as @a at @s run scarlet hex era 1970s").then(minecraft -> {
                    }, 180)
                    .look(40, 180, 55, 0.0).shot("orchard_top", 4)
                    .look(18, 200, 25, 1.0).shot("orchard_home", 4)
                    .look(30, 20, 30, 1.0).shot("orchard_a", 4)
                    .look(30, 110, 30, 1.0).shot("orchard_b", 4)
                    .look(30, 290, 30, 1.0).shot("orchard_c", 4)
                    .look(30, 160, 35, 1.0).shot("orchard_after", 4);
            case "colorize" -> s
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=!minecraft:player]")
                    .command("execute as @a run scarlet hex build town")
                    .command("time set noon")
                    .command("execute at @a run fill ~-24 ~ ~-24 ~24 ~12 ~24 minecraft:air")
                    .command("execute at @a run fill ~-64 ~-1 ~-64 ~64 ~-1 ~64 minecraft:grass_block")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .ensureUnsuited().face(0, 0).select(Spell.HEX)
                    .tap().then(minecraft -> {
                    }, 420)
                    .command("execute as @a at @s run scarlet hex era 1960s").then(minecraft -> {
                    }, 160)
                    .command("execute as @a at @s run tp @s ~ ~ ~ 180 8")
                    .look(4, 0, 12, 1.6).shot("color_before", 4)
                    .command("execute as @a at @s run scarlet hex era 1970s")
                    .shot("color_a", 12).shot("color_b", 14).shot("color_c", 14).shot("color_d", 14).shot("color_e", 14).shot("color_f", 20)
                    .shot("color_done", 40)
                    .look(70, 180, 50, 0.0)
                    .command("execute as @a at @s run scarlet hex era 1950s").then(minecraft -> {
                    }, 160)
                    .command("execute as @a at @s run scarlet hex era 1970s")
                    .shot("color_top_a", 24).shot("color_top_b", 24).shot("color_top_c", 24).shot("color_top_d", 40);
            case "residents" -> s
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=!minecraft:player]")
                    .command("execute as @a run scarlet hex build home")
                    .command("time set noon")
                    .command("difficulty normal")
                    .command("execute at @a run fill ~-24 ~ ~-24 ~24 ~12 ~24 minecraft:air")
                    .command("execute at @a run fill ~-64 ~-1 ~-64 ~64 ~-1 ~64 minecraft:grass_block")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a armor.chest with minecraft:diamond_chestplate")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .ensureUnsuited().face(0, 0).select(Spell.HEX)
                    .look(14, 180, 20, 1.5)
                    .tap().then(minecraft -> {
                    }, 200)
                    .command("execute at @a run summon minecraft:zombie ~3 ~ ~-4")
                    .command("execute at @a run summon minecraft:skeleton ~-3 ~ ~-4")
                    .command("execute at @a run summon minecraft:creeper ~0 ~ ~-6")
                    .command("execute at @a run summon minecraft:spider ~5 ~ ~-1")
                    .command("execute at @a run summon minecraft:witch ~-5 ~ ~-1")
                    .command("execute at @a run summon minecraft:zombie ~2 ~ ~-36 {NoAI:1b}")
                    .shot("residents_rewritten", 30)
                    .look(7, 180, 12, 1.4).shot("residents_close", 20)
                    .look(4, 0, 8, 1.2).shot("residents_outfit", 4)
                    .look(16, 180, 20, 1.5)
                    .command("execute as @a at @s run scarlet hex era 1970s").shot("residents_70s", 50)
                    .command("execute as @a at @s run scarlet hex era 1980s").shot("residents_80s", 50)
                    .command("execute as @a at @s run scarlet hex era 1950s")
                    .command("execute at @a run damage @e[type=minecraft:skeleton,limit=1,sort=nearest] 1 minecraft:player_attack by @p")
                    .shot("residents_struck", 8).shot("residents_struck_b", 20)
                    .look(12, 160, 18, 1.5)
                    .command("execute as @a at @s run tp @s ~ ~ ~-40").shot("residents_left_flicker", 4).shot("residents_left", 20)
                    .command("execute as @a at @s run tp @s ~ ~ ~40")
                    .look(40, 180, 30, 0.0)
                    .command("execute as @a at @s run scarlet hex dispel").shot("residents_fall_a", 25).shot("residents_fall_b", 40)
                    .command("kill @e[type=!minecraft:player]")
                    .command("difficulty peaceful");
            case "episodes" -> s
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=!minecraft:player]")
                    .command("execute as @a run scarlet hex build nothing")
                    .command("time set noon")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .command("execute at @a run fill ~-1 ~ ~6 ~1 ~2 ~6 minecraft:blue_wool")
                    .ensureUnsuited().face(0, 0).select(Spell.HEX)
                    .playerCamera().hideHud(false)
                    .tap().shot("card_50s_a", 22).shot("card_50s_b", 30).shot("card_50s_c", 40)
                    .command("execute as @a at @s run scarlet hex era 1960s").shot("card_60s_a", 40).shot("card_60s_b", 30)
                    .command("execute as @a at @s run scarlet hex era 1970s").shot("card_70s_a", 40).shot("card_70s_b", 30)
                    .command("execute as @a at @s run scarlet hex era 1980s").shot("card_80s_a", 40).shot("card_80s_b", 30)
                    .command("execute as @a at @s run scarlet hex era 2000s").shot("card_2000s_a", 40).shot("card_2000s_b", 30)
                    .command("execute as @a at @s run scarlet hex era present").shot("card_present_a", 40).shot("card_present_b", 30)
                    .then(minecraft -> {
                    }, 80)
                    .command("execute as @a at @s run scarlet hex name Scarlet Falls")
                    .command("execute as @a at @s run scarlet hex episodes on")
                    .command("time add 24000").shot("card_season_a", 60).shot("card_season_b", 30)
                    .hideHud(true)
                    .command("execute as @a at @s run scarlet hex dispel").then(minecraft -> {
                    }, 80);
            case "spells" -> s
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=!minecraft:player]")
                    // out on open ground, clear of whatever other scenes have built near spawn
                    .command("spreadplayers 640 640 0 1 false @a").then(minecraft -> {
                    }, 40)
                    .command("time set noon")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .command("effect give @a minecraft:resistance 300 4 true")
                    .command("execute as @a at @s run tp @s ~ ~ ~ 0 0")
                    .ensureUnsuited().face(0, 0)
                    // the wheel, with Levitation gone from it
                    .playerCamera().hideHud(false).wheel(true).wheelCursor(30, -30).shot("wheel", 6).wheel(false).hideHud(true)
                    // Shockwave, throwing back a ring of pigs
                    .command("execute at @a run summon minecraft:pig ~3 ~ ~2")
                    .command("execute at @a run summon minecraft:pig ~-3 ~ ~2")
                    .command("execute at @a run summon minecraft:pig ~0 ~ ~4")
                    .command("execute at @a run summon minecraft:pig ~2 ~ ~-3")
                    .select(Spell.SHOCKWAVE).look(9.0, 40, 20, 1.0)
                    .tap().shot("shockwave_gather_a", 1).shot("shockwave_gather_b", 3).shot("shockwave_blast", 3).shot("shockwave_wave_a", 2)
                    .shot("shockwave_wave_b", 4).shot("shockwave_after", 10)
                    .then(minecraft -> {
                    }, 90)
                    .playerCamera().face(0, 25).hideHud(false).tap().shot("shockwave_first_person_gather", 3).shot("shockwave_first_person", 6)
                    .hideHud(true)
                    // Red Mist, seen from the side as the caster crosses twelve blocks; the pigs thrown by the Shockwave die
                    // of their fall, and the caster can't cast with what they dropped in hand
                    .command("kill @e[type=minecraft:pig]")
                    .command("kill @e[type=minecraft:item]")
                    .command("clear @a minecraft:porkchop")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .face(90, 0).select(Spell.RED_MIST).look(13.0, -90, 14, 1.0)
                    .tap().shot("mist_out_a", 1).shot("mist_out_b", 2).shot("mist_in_a", 3).shot("mist_in_b", 3).shot("mist_after", 10)
                    .playerCamera().hideHud(false).face(90, 0).then(minecraft -> {
                    }, 60)
                    .tap().shot("mist_first_person_a", 6).shot("mist_first_person_b", 3).hideHud(true)
                    // Telekinesis: a pig lifted, raised and thrown; then a block torn out of the ground
                    .command("kill @e[type=minecraft:item]")
                    .command("clear @a minecraft:porkchop")
                    .command("execute as @a at @s run tp @s ~ ~ ~ 0 10")
                    .command("execute at @a run summon minecraft:pig ^ ^ ^5")
                    .face(0, 10).select(Spell.TELEKINESIS).look(6.5, 60, 12, 1.3)
                    .hold(true).shot("hold_grab", 6).shot("hold_carry", 10).face(0, -25).shot("hold_lift", 12)
                    .playerCamera().hideHud(false).shot("hold_first_person", 4).hideHud(true).look(6.5, 60, 12, 1.3)
                    .then(minecraft -> TelekinesisClient.attack(), 0).shot("throw_a", 2).shot("throw_b", 4).shot("throw_c", 8).hold(false)
                    .then(minecraft -> {
                    }, 30)
                    .face(0, 55).hold(true).shot("hold_block", 12).face(0, 0).shot("hold_block_up", 12).hold(false).shot("drop_block", 24)
                    // Levitation without the wheel: a double tap of jump, then firing while in the air
                    .command("gamemode survival @a")
                    .face(0, 0).jumpTap().jumpTap().look(5.0, 40, 8, 1.2).shot("levitate_double_tap", 14)
                    .select(Spell.CHAOS_BOLT).tap().shot("levitate_and_bolt", 2)
                    .jumpTap().jumpTap().then(minecraft -> {
                    }, 50)
                    .command("gamemode creative @a");
            case "creative" -> s
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=!minecraft:player]")
                    .command("spreadplayers 900 900 0 1 false @a").then(minecraft -> {
                    }, 40)
                    .command("time set noon")
                    .command("gamemode creative @a")
                    // a crown straight from the creative inventory, with no mastery on it at all
                    .command("item replace entity @a armor.head with scarlet:witch_tiara")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .command("execute as @a at @s run tp @s ~ ~ ~ 0 0")
                    .ensureUnsuited().face(0, 0).logMastery("creative")
                    // every spell on the wheel, the Hex too
                    .playerCamera().hideHud(false).wheel(true).wheelCursor(30, -30).shot("creative_wheel", 6).wheel(false)
                    // a Rune Trap, a seventh-rank spell, written onto the ground ahead
                    .select(Spell.RUNE_TRAP).face(0, 35).tap().shot("creative_rune_a", 4).shot("creative_rune_b", 14)
                    .logMastery("creative, after a rune trap")
                    // eight chaos bolts back to back, and the magic never runs dry
                    .select(Spell.CHAOS_BOLT).face(0, 0).tap().tap().tap().tap().tap().tap().tap().tap()
                    .logMastery("creative, after eight chaos bolts")
                    // in survival the same crown is a beginner's again: what it casts costs energy and earns mastery
                    .command("gamemode survival @a").then(minecraft -> {
                    }, 10)
                    .logMastery("survival").wheel(true).wheelCursor(30, -30).shot("survival_wheel", 6).wheel(false)
                    .tap().then(minecraft -> {
                    }, 10)
                    .logMastery("survival, after a chaos bolt")
                    .hideHud(true)
                    .command("gamemode creative @a");
            case "hexfx" -> s
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=!minecraft:player]")
                    .command("execute as @a run scarlet hex build town")
                    .command("time set noon")
                    .command("difficulty easy")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                    .ensureUnsuited().face(0, 0).select(Spell.HEX)
                    // the home rises, the Hex bursts out of it and the town builds itself around
                    .tap().then(minecraft -> {
                    }, 320)
                    // townspeople glitching in: husks summoned inside are rewritten within half a second
                    .command("execute at @a run summon minecraft:husk ~1.5 ~ ~-4")
                    .command("execute at @a run summon minecraft:husk ~-1.5 ~ ~-4")
                    .playerCamera().face(180, 12).shot("resident_glitch_a", 6).shot("resident_glitch_b", 4).shot("resident_glitch_c", 4)
                    .shot("resident_after", 24)
                    // chaos blasts bursting on the north wall, fired at it from outside where nothing of the town is in
                    // the way, as the soldiers did
                    .command("execute as @a at @s run tp @s ~ ~ ~-43.5 0 0")
                    // nothing that wandered up meanwhile may stand in the way
                    .command("kill @e[type=minecraft:slime]")
                    .command("execute at @a run kill @e[type=!minecraft:player,distance=..14]")
                    .face(0, -4).select(Spell.CHAOS_BOLT).look(7.0, 155, 8, 1.6)
                    .tap().shot("ripple_a", 3).shot("ripple_b", 4).shot("ripple_c", 6).shot("ripple_d", 12)
                    .tap().tap().tap().shot("ripple_many", 4)
                    .look(10.0, 60, 6, 3.0).tap().shot("ripple_side", 5)
                    // parting it, close up to the wall, from inside
                    .command("execute as @a at @s run tp @s ~ ~ ~24.5 180 0")
                    .face(180, 0).select(Spell.HEX).look(7.0, 150, 14, 1.5)
                    .then(minecraft -> {
                    }, 30)
                    // widened for a little over a second, then let go: it stays as wide as it was left
                    .hold(true).shot("part_seam", 3).shot("part_a", 10).shot("part_b", 12)
                    .hold(false).shot("part_left", 8)
                    .look(12.0, 0, 12, 2.0).shot("part_outside", 4)
                    .look(18.0, 180, 25, 2.0).shot("part_wide", 4)
                    .playerCamera().hideHud(false).shot("part_first_person", 4).face(0, 10).shot("part_slips_a", 6).shot("part_slips_b", 6)
                    .face(180, 0).shot("part_hint", 4).hideHud(true)
                    // sneaking, it closes again
                    .look(7.0, 150, 14, 1.5).sneak(true).hold(true).shot("part_closing", 12)
                    .then(minecraft -> {
                    }, 30)
                    .hold(false).sneak(false).shot("part_closed", 10)
                    // a blow to the caster: what the Hex made slips, here and there
                    .command("execute as @a at @s run tp @s ~ ~ ~12 0 0")
                    .command("gamemode survival @a")
                    .face(0, 0).look(8.0, 180, 30, 2.0)
                    .command("damage @p 8 minecraft:mob_attack")
                    .shot("hurt_a", 1).shot("hurt_b", 1).shot("hurt_c", 1).shot("hurt_d", 1).shot("hurt_e", 1).shot("hurt_f", 1)
                    .shot("hurt_g", 1).shot("hurt_h", 1).shot("hurt_settled", 80)
                    .command("gamemode creative @a")
                    .command("difficulty peaceful")
                    .command("effect give @a minecraft:instant_health 1 5 true");
            case "rewrite" -> s
                    .land()
                    .dispelHexes()
                    .command("kill @e[type=!minecraft:player]")
                    .command("execute as @a run scarlet hex build town")
                    .command("time set noon")
                    .command("difficulty peaceful")
                    .command("execute as @a at @s align xz run tp @s ~0.5 ~ ~0.5 0 0")
                    // open grass with everything the Hex should rewrite on it: a cottage with a full chest, a framed sword
                    // and an armor stand by it, trees, a pile of wool, a pond and a mound
                    .command("execute at @a run fill ~-44 ~ ~-44 ~44 ~24 ~44 minecraft:air")
                    .command("execute at @a run fill ~-48 ~-1 ~-48 ~48 ~-1 ~48 minecraft:grass_block")
                    .command("execute at @a run fill ~-48 ~-4 ~-48 ~48 ~-2 ~48 minecraft:dirt")
                    .command("execute at @a run fill ~-16 ~ ~-20 ~-10 ~3 ~-14 minecraft:cobblestone hollow")
                    .command("execute at @a run fill ~-17 ~4 ~-21 ~-9 ~4 ~-13 minecraft:oak_planks")
                    .command("execute at @a run fill ~-13 ~ ~-14 ~-13 ~1 ~-14 minecraft:air")
                    .command("execute at @a run setblock ~-13 ~ ~-17 minecraft:chest[facing=south]{Items:[{Slot:0b,id:\"minecraft:diamond\",count:12},"
                            + "{Slot:1b,id:\"minecraft:golden_apple\",count:3}]}")
                    .command("execute at @a run summon minecraft:item_frame ~-12 ~1.5 ~-13.47 {Facing:3b,Item:{id:\"minecraft:diamond_sword\",count:1}}")
                    .command("execute at @a run summon minecraft:armor_stand ~6 ~ ~-17")
                    .command("execute at @a run place feature minecraft:oak ~10 ~ ~10")
                    .command("execute at @a run place feature minecraft:birch ~-12 ~ ~10")
                    .command("execute at @a run place feature minecraft:fancy_oak ~17 ~ ~-7")
                    .command("execute at @a run fill ~3 ~ ~14 ~6 ~2 ~17 minecraft:magenta_wool")
                    .command("execute at @a run fill ~-6 ~-2 ~15 ~-2 ~-1 ~19 minecraft:water")
                    .command("execute at @a run fill ~14 ~ ~12 ~19 ~2 ~17 minecraft:dirt")
                    .command("execute at @a run fill ~14 ~3 ~12 ~19 ~3 ~17 minecraft:grass_block")
                    // a village house on the lot beside the home, with a path to the street, and a wheat farm on the other
                    .command("execute at @a run fill ~-14 ~ ~4 ~-8 ~ ~10 minecraft:cobblestone")
                    .command("execute at @a run fill ~-14 ~1 ~4 ~-8 ~3 ~10 minecraft:oak_planks hollow")
                    .command("execute at @a run fill ~-14 ~1 ~4 ~-14 ~3 ~4 minecraft:oak_log")
                    .command("execute at @a run fill ~-8 ~1 ~4 ~-8 ~3 ~4 minecraft:oak_log")
                    .command("execute at @a run fill ~-14 ~1 ~10 ~-14 ~3 ~10 minecraft:oak_log")
                    .command("execute at @a run fill ~-8 ~1 ~10 ~-8 ~3 ~10 minecraft:oak_log")
                    .command("execute at @a run fill ~-13 ~2 ~4 ~-12 ~2 ~4 minecraft:glass_pane")
                    .command("execute at @a run fill ~-10 ~2 ~4 ~-9 ~2 ~4 minecraft:glass_pane")
                    .command("execute at @a run fill ~-14 ~2 ~6 ~-14 ~2 ~8 minecraft:glass_pane")
                    .command("execute at @a run setblock ~-11 ~1 ~4 minecraft:oak_door[facing=north,half=lower]")
                    .command("execute at @a run setblock ~-11 ~2 ~4 minecraft:oak_door[facing=north,half=upper]")
                    .command("execute at @a run fill ~-15 ~4 ~3 ~-7 ~4 ~11 minecraft:oak_slab")
                    .command("execute at @a run setblock ~-12 ~1 ~9 minecraft:chest[facing=north]{Items:[{Slot:0b,id:\"minecraft:emerald\",count:7}]}")
                    .command("execute at @a run setblock ~-9 ~1 ~9 minecraft:crafting_table")
                    .command("execute at @a run setblock ~-10 ~1 ~7 minecraft:lectern")
                    .command("execute at @a run fill ~-11 ~-1 ~0 ~-11 ~-1 ~3 minecraft:dirt_path")
                    .command("execute at @a run fill ~8 ~-1 ~4 ~12 ~-1 ~8 minecraft:farmland")
                    .command("execute at @a run fill ~8 ~ ~4 ~12 ~ ~8 minecraft:wheat[age=7]")
                    .command("execute at @a run setblock ~10 ~ ~6 minecraft:air")
                    .command("execute at @a run setblock ~10 ~-1 ~6 minecraft:water")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .ensureUnsuited().face(0, 0).select(Spell.HEX)
                    .look(58, 160, 58, 0.0).shot("rw_before", 6)
                    .look(26, 200, 26, 0.0).shot("rw_before_close", 4)
                    .look(58, 160, 58, 0.0)
                    .tap().shot("rw_found", 40).shot("rw_spread_a", 60).shot("rw_spread_b", 30).shot("rw_spread_c", 30).shot("rw_spread_d", 30)
                    .look(26, 200, 26, 0.0).shot("rw_dissolve_a", 6).shot("rw_dissolve_b", 6)
                    .look(58, 160, 58, 0.0).shot("rw_town", 60).shot("rw_edges_a", 60).shot("rw_edges_b", 80)
                    .look(26, 200, 26, 0.0).shot("rw_town_close", 4)
                    .look(14, 300, 22, 1.0).shot("rw_village_house", 4)
                    .look(14, 60, 22, 1.0).shot("rw_farm", 4)
                    .command("execute at @a if block ~-13 ~ ~-17 minecraft:chest")
                    .command("execute if entity @e[type=minecraft:item_frame]")
                    // the Hex falls, and everything comes back exactly as it was
                    .look(58, 160, 58, 0.0)
                    .command("execute as @a at @s run scarlet hex dispel").shot("rw_collapse", 20).shot("rw_restored", 80)
                    .look(26, 200, 26, 0.0).shot("rw_restored_close", 4)
                    .look(14, 300, 22, 1.0).shot("rw_village_restored", 4)
                    .command("execute at @a run data get block ~-12 ~1 ~9 Items")
                    .command("execute at @a if block ~-11 ~1 ~4 minecraft:oak_door")
                    .command("execute at @a if block ~10 ~ ~5 minecraft:wheat")
                    .command("execute at @a run data get block ~-13 ~ ~-17 Items")
                    .command("execute if entity @e[type=minecraft:item_frame]")
                    .command("execute if entity @e[type=minecraft:armor_stand]")
                    .command("execute at @a if block ~3 ~ ~14 minecraft:magenta_wool")
                    .command("execute at @a if block ~-4 ~-1 ~17 minecraft:water")
                    .command("execute at @a if block ~16 ~3 ~14 minecraft:grass_block")
                    .then(minecraft -> {
                    }, 10);
            case "play" -> s
                    .command("item replace entity @a armor.head with scarlet:witch_tiara")
                    .command("give @a scarlet:warlock_crown");
            default -> Scarlet.LOG.warn("Unknown showcase scene '{}'", name);
        }
        return s.steps;
    }

    private enum State {
        WAITING_FOR_MENU, WAITING_FOR_WORLD, PLAYING, DONE
    }

    private record Step(Consumer<Minecraft> action, int waitAfter) {
    }

    /**
     * How a throw has the creature nearest the player posed, or nothing if no creature is near or it isn't thrown.
     */
    private static com.yashjit.scarlet.client.hex.Ejections.@org.jspecify.annotations.Nullable Pose thrownPose(Minecraft minecraft) {
        if (minecraft.level == null || minecraft.player == null) {
            return null;
        }
        Entity nearest = null;
        double best = Double.MAX_VALUE;
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof net.minecraft.world.entity.Mob && entity.distanceToSqr(minecraft.player) < best) {
                best = entity.distanceToSqr(minecraft.player);
                nearest = entity;
            }
        }
        return nearest == null ? null : com.yashjit.scarlet.client.hex.Ejections.pose(nearest, 0.0F);
    }

    private static final class Scene {
        private static ArmorStand createCamera(Minecraft minecraft) {
            ArmorStand stand = new ArmorStand(minecraft.level, 0, 0, 0);
            // Body-rendering mods can submit the camera like a vanilla display entity.
            stand.setId(-1);
            stand.setInvisible(true);
            return stand;
        }

        final List<Step> steps = new ArrayList<>();
        /** When the Hex's size was last written down, in {@link System#nanoTime} nanoseconds, and the server's tick then. */
        private long loggedAt;
        private int loggedTick;
        private long loggedPlaced;
        private long loggedPutBack;
        private long loggedTownNanos;
        private long[] loggedStages = new long[6];
        private jdk.jfr.@org.jspecify.annotations.Nullable Recording profile;

        Scene then(Consumer<Minecraft> action, int waitAfter) {
            steps.add(new Step(action, waitAfter));
            return this;
        }

        /**
         * Runs a command on the test world as the server, or on a server played on, as the player (who must be an
         * operator there).
         */
        Scene command(String command) {
            return then(minecraft -> {
                IntegratedServer server = minecraft.getSingleplayerServer();
                if (server != null) {
                    server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command));
                } else if (minecraft.player != null) {
                    minecraft.player.connection.sendCommand(command);
                }
            }, 2);
        }

        Scene camera(CameraType type) {
            return then(minecraft -> minecraft.options.setCameraType(type), 0);
        }

        Scene hideHud(boolean hidden) {
            return then(minecraft -> {
                if (minecraft.gui.hud.isHidden() != hidden) {
                    minecraft.gui.hud.toggle();
                }
            }, 0);
        }

        /**
         * Shows the HUD with only the mod's own overlays on it, a title card or a tape's corner, and none of vanilla's;
         * or hides it all again.
         */
        Scene cleanHud(boolean clean) {
            return then(minecraft -> {
                overlaysOnly = clean;
                if (minecraft.gui.hud.isHidden() == clean) {
                    minecraft.gui.hud.toggle();
                }
            }, 0);
        }

        Scene face(float yaw, float pitch) {
            return then(minecraft -> {
                var player = minecraft.player;
                if (player != null) {
                    player.setYRot(yaw);
                    player.setXRot(pitch);
                    player.setYHeadRot(yaw);
                    player.setYBodyRot(yaw);
                }
            }, 4);
        }

        /**
         * Turns the player's view by the given degrees, evenly over a number of ticks, as a steady sweep of the mouse would.
         */
        Scene turn(float yaw, float pitch, int ticks) {
            for (int i = 0; i < ticks; i++) {
                then(minecraft -> {
                    var player = minecraft.player;
                    if (player != null) {
                        player.setYRot(player.getYRot() + yaw / ticks);
                        player.setXRot(Math.clamp(player.getXRot() + pitch / ticks, -90.0F, 90.0F));
                        player.setYHeadRot(player.getYRot());
                    }
                }, 1);
            }
            return this;
        }

        /**
         * Moves a free camera onto an orbit around the player. {@code yawOffset} is measured from straight in front of
         * the player, {@code elevation} in degrees above the target, {@code targetHeight} in blocks above their feet.
         */
        Scene look(double distance, float yawOffset, float elevation, double targetHeight) {
            return then(minecraft -> {
                move = null;
                Entity focus = subject != null && !subject.isRemoved() ? subject : minecraft.player;
                if (focus == null || minecraft.level == null) {
                    return;
                }
                if (camera == null || camera.level() != minecraft.level) {
                    camera = createCamera(minecraft);
                }
                Vec3 target = focus.position().add(0, targetHeight, 0);
                double yaw = Math.toRadians(focus.getYRot() + yawOffset);
                double pitch = Math.toRadians(elevation);
                Vec3 forward = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
                Vec3 eye = target.add(forward.scale(distance * Math.cos(pitch))).add(0, distance * Math.sin(pitch), 0);
                Vec3 toTarget = target.subtract(eye);
                float lookYaw = (float) Math.toDegrees(Math.atan2(-toTarget.x, toTarget.z));
                float lookPitch = (float) Math.toDegrees(-Math.atan2(toTarget.y, Math.hypot(toTarget.x, toTarget.z)));
                camera.snapTo(eye.x, eye.y - camera.getEyeHeight(), eye.z, lookYaw, lookPitch);
                camera.setYHeadRot(lookYaw);
                camera.yHeadRotO = lookYaw;
                camera.setOldPosAndRot();
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
                minecraft.setCameraEntity(camera);
            }, 3);
        }

        /**
         * Sizes the window for filming, at the size films are made at.
         */
        Scene filmWindow() {
            return then(minecraft -> minecraft.getWindow().setWindowed(ShowcaseRecorder.WIDTH, ShowcaseRecorder.HEIGHT), 30);
        }

        /**
         * Waits, a tick at a time, until something is so, or for at most some ticks.
         */
        Scene until(Predicate<Minecraft> ready, int mostTicks) {
            int[] waited = new int[1];
            return then(minecraft -> {
                if (!ready.test(minecraft) && waited[0]++ < mostTicks) {
                    index--;
                } else {
                    waited[0] = 0;
                }
            }, 0);
        }

        /**
         * Waits for the land around to arrive and be drawn, after the player has gone far: most of the land in sight
         * there, and nothing of it left to draw.
         */
        Scene settle() {
            return then(minecraft -> {
            }, 60).until(minecraft -> {
                if (minecraft.level == null) {
                    return false;
                }
                int distance = minecraft.options.getEffectiveRenderDistance();
                return minecraft.level.getChunkSource().getLoadedChunksCount() >= 0.75 * Math.PI * distance * distance
                        && minecraft.levelRenderer.hasRenderedAllSections();
            }, 2400).then(minecraft -> {
            }, 40);
        }

        /**
         * Takes the player to the most level open ground of a biome, the nearest to a spot in the world, facing south,
         * and marks it as the anchor once the land around is drawn.
         */
        Scene scout(String biome, int x, int z) {
            java.util.concurrent.atomic.AtomicBoolean there = new java.util.concurrent.atomic.AtomicBoolean();
            return then(minecraft -> {
                there.set(false);
                IntegratedServer server = minecraft.getSingleplayerServer();
                if (server == null) {
                    there.set(true);
                    return;
                }
                server.execute(() -> {
                    try {
                        ServerLevel level = server.overworld();
                        ResourceKey<Biome> key = ResourceKey.create(Registries.BIOME, Identifier.withDefaultNamespace(biome));
                        var found = level.findClosestBiome3d(holder -> holder.is(key), new BlockPos(x, 64, z), 6400, 32, 64);
                        if (found == null) {
                            Scarlet.LOG.warn("Showcase: no {} near {} {}", biome, x, z);
                            return;
                        }
                        BlockPos spot = levelGround(level, found.getFirst(), key);
                        Scarlet.LOG.info("Showcase: scouted {} at {}", biome, spot.toShortString());
                        String command = String.format(java.util.Locale.ROOT, "tp @a %.1f %d %.1f 0 0", spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
                        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command);
                    } finally {
                        there.set(true);
                    }
                });
            }, 0).until(minecraft -> there.get(), 6000).settle().anchor();
        }

        /**
         * The most level dry ground of a biome around a spot: where the land forty-nine blocks across, trees and water
         * counted, rises and falls least, lowland before hills.
         */
        private static BlockPos levelGround(ServerLevel level, BlockPos near, ResourceKey<Biome> biome) {
            BlockPos best = surface(level, near.getX(), near.getZ());
            int leastScore = Integer.MAX_VALUE;
            for (int dx = -96; dx <= 96; dx += 16) {
                for (int dz = -96; dz <= 96; dz += 16) {
                    BlockPos at = surface(level, near.getX() + dx, near.getZ() + dz);
                    if (!level.getBiome(at).is(biome)) {
                        continue;
                    }
                    int low = at.getY();
                    int high = at.getY();
                    for (int ox = -24; ox <= 24; ox += 6) {
                        for (int oz = -24; oz <= 24; oz += 6) {
                            BlockPos ground = surface(level, at.getX() + ox, at.getZ() + oz);
                            int y = level.getFluidState(ground.below()).isEmpty() ? ground.getY() : -10000;
                            low = Math.min(low, y);
                            high = Math.max(high, y);
                        }
                    }
                    int score = high - low + Math.max(0, at.getY() - 78) / 2;
                    if (score < leastScore) {
                        leastScore = score;
                        best = at;
                    }
                }
            }
            return best;
        }

        /**
         * The first open block over the ground at a column, the land there grown first if it has not been yet: a level
         * asked about land it has not grown answers with the bottom of the world.
         */
        private static BlockPos surface(ServerLevel level, int x, int z) {
            int top = level.getChunk(x >> 4, z >> 4).getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15);
            return new BlockPos(x, top + 1, z);
        }

        /**
         * Levels a box of ground around the player, so many blocks west, east, north and south, to the height they stand
         * at: the steps a creature or a dash cannot climb cut away, hollows filled, and short grass grown back over it.
         */
        Scene levelGround(int west, int east, int north, int south) {
            String box = "execute at @a run fill ~" + -west + " ~%d ~" + -north + " ~" + east + " ~%d ~" + south + " ";
            return command(box.formatted(-1, -1) + "minecraft:grass_block")
                    .command(box.formatted(0, 10) + "minecraft:air")
                    .command(box.formatted(0, 0) + "minecraft:short_grass");
        }

        /**
         * Opens a film shoot: the window at film size, a clear sky held at a time of day, nothing written to chat, the
         * player on the most level ground of a biome with no creature near, crowned, with nothing in hand.
         */
        Scene filmSet(String biome, int x, int z, int time) {
            return filmWindow().land().dispelHexes()
                    .command("gamerule advance_time false")
                    .command("gamerule advance_weather false")
                    .command("gamerule send_command_feedback false")
                    .command("gamerule log_admin_commands false")
                    .command("gamerule spawn_mobs false")
                    .command("difficulty peaceful")
                    .command("weather clear")
                    .command("time set " + time)
                    .scout(biome, x, z)
                    .command("execute at @a run kill @e[type=!minecraft:player,distance=..64]")
                    .command("execute at @a run kill @e[type=minecraft:item,distance=..64]")
                    .command("item replace entity @a armor.head with scarlet:witch_tiara[scarlet:mastery=6400]")
                    .command("item replace entity @a weapon.mainhand with minecraft:air")
                    .command("item replace entity @a weapon.offhand with minecraft:air")
                    .command("scarlet corruption @p set 0")
                    .command("effect give @a minecraft:resistance 600 4 true")
                    .then(minecraft -> minecraft.gui.hud.getChat().clearMessages(false), 0)
                    .ensureUnsuited().face(0, 0).hideHud(true);
        }

        /**
         * Fills the caster's magic back up, so a long take never runs dry.
         */
        Scene refill() {
            return then(minecraft -> {
                IntegratedServer server = minecraft.getSingleplayerServer();
                if (server == null || minecraft.player == null) {
                    return;
                }
                java.util.UUID id = minecraft.player.getUUID();
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(id);
                    if (player != null) {
                        long now = player.level().getGameTime();
                        Magic.spend(player, Magic.energy(player, now) - Magic.maxEnergy(player), now);
                    }
                });
            }, 1);
        }

        /**
         * Turns the player to look at the middle of the nearest creature of a kind.
         */
        Scene aimAtNearest(String type) {
            return then(minecraft -> {
                var player = minecraft.player;
                if (player == null || minecraft.level == null) {
                    return;
                }
                Entity nearest = null;
                for (Entity entity : minecraft.level.entitiesForRendering()) {
                    if (entity != player && entity.isAlive() && BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString().equals(type)
                            && (nearest == null || entity.distanceToSqr(player) < nearest.distanceToSqr(player))) {
                        nearest = entity;
                    }
                }
                if (nearest == null) {
                    return;
                }
                Vec3 to = nearest.getBoundingBox().getCenter().subtract(player.getEyePosition());
                float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
                float pitch = (float) Math.toDegrees(-Math.atan2(to.y, Math.hypot(to.x, to.z)));
                player.setYRot(player.getYRot() + Mth.wrapDegrees(yaw - player.getYRot()));
                player.setXRot(pitch);
                player.setYHeadRot(player.getYRot());
            }, 0);
        }

        /**
         * Turns the player's view by some degrees over some ticks, easing in and out, as a hand on the mouse would.
         */
        Scene sweep(float yaw, float pitch, int ticks) {
            float[] from = new float[2];
            for (int i = 0; i <= ticks; i++) {
                float t = Ease.inOutCubic(i / (float) ticks);
                boolean first = i == 0;
                then(minecraft -> {
                    var player = minecraft.player;
                    if (player == null) {
                        return;
                    }
                    if (first) {
                        from[0] = player.getYRot();
                        from[1] = player.getXRot();
                    }
                    player.setYRot(from[0] + yaw * t);
                    player.setXRot(Math.clamp(from[1] + pitch * t, -90.0F, 90.0F));
                    player.setYHeadRot(player.getYRot());
                }, 0);
            }
            return this;
        }

        /**
         * Suits up off camera, and waits for the costume to finish weaving on.
         */
        Scene suited() {
            return then(minecraft -> {
                if (minecraft.player != null && !Services.PLAYER_DATA.get(minecraft.player).suited()) {
                    Services.NETWORK.sendToServer(ToggleSuitPayload.INSTANCE);
                }
            }, 70);
        }

        /**
         * Lets the film run on for some ticks with nothing new happening.
         */
        Scene film(int ticks) {
            return then(minecraft -> {
            }, Math.max(0, ticks - 1));
        }

        /**
         * Starts filming a shot, to the Videos folder: from here the game's clock moves a frame at a time.
         */
        Scene roll(String name) {
            return then(minecraft -> ShowcaseRecorder.roll(minecraft, name), 0);
        }

        /**
         * Stops filming for a moment while the next shot is set up, then films on.
         */
        Scene holdFilm() {
            return then(minecraft -> ShowcaseRecorder.hold(), 0);
        }

        Scene resumeFilm() {
            return then(ShowcaseRecorder::resume, 0);
        }

        /**
         * Ends the film, and gives ffmpeg a moment to finish it.
         */
        Scene cut() {
            return then(minecraft -> ShowcaseRecorder.cut(), 40);
        }

        /**
         * Glides a free camera from one spot to another over some ticks, easing in and out, its aim gliding from one
         * point to another with it, all measured from the anchor. The steps after go on as it moves.
         */
        Scene glide(Vec3 fromEye, Vec3 fromLook, Vec3 toEye, Vec3 toLook, int ticks) {
            return then(minecraft -> startMove(minecraft, ticks, (mc, t, first) ->
                    placeCamera(mc, anchor.add(fromEye.lerp(toEye, t)), anchor.add(fromLook.lerp(toLook, t)), first)), 0);
        }

        /**
         * Circles a free camera around the subject, or the player, from one angle to another over some ticks, following
         * them as they move. Angles are measured from straight in front of them as the orbit begins. The steps after go
         * on as it moves.
         */
        Scene orbit(double distance, float fromYaw, float toYaw, float elevation, double targetHeight, int ticks) {
            return orbit(distance, distance, fromYaw, toYaw, elevation, elevation, targetHeight, ticks);
        }

        /**
         * An orbit that draws in or out and rises or sinks as it goes round.
         */
        Scene orbit(double fromDistance, double toDistance, float fromYaw, float toYaw, float fromElevation, float toElevation,
                double targetHeight, int ticks) {
            float[] facing = new float[1];
            return then(minecraft -> startMove(minecraft, ticks, (mc, t, first) -> {
                Entity focus = subject != null && !subject.isRemoved() ? subject : mc.player;
                if (focus == null) {
                    return;
                }
                if (first) {
                    facing[0] = focus.getYRot();
                }
                double faced = Math.toRadians(facing[0]);
                Vec3 target = focus.position().add(-Math.sin(faced) * lookAhead, targetHeight, Math.cos(faced) * lookAhead);
                double distance = Mth.lerp(t, fromDistance, toDistance);
                double yaw = Math.toRadians(facing[0] + Mth.lerp(t, fromYaw, toYaw));
                double pitch = Math.toRadians(Mth.lerp(t, fromElevation, toElevation));
                Vec3 out = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
                Vec3 eye = target.add(out.scale(distance * Math.cos(pitch))).add(0, distance * Math.sin(pitch), 0);
                placeCamera(mc, eye, target, first);
            }), 0);
        }

        /**
         * Circles a free camera around a point measured from the anchor, from one angle to another over some ticks,
         * drawing in or out and rising or sinking as it goes; at an angle of naught it is south of the point, looking
         * north. The steps after go on as it moves.
         */
        Scene circle(Vec3 center, double fromDistance, double toDistance, float fromYaw, float toYaw, float fromElevation,
                float toElevation, int ticks) {
            return then(minecraft -> startMove(minecraft, ticks, (mc, t, first) -> {
                Vec3 target = anchor.add(center);
                double distance = Mth.lerp(t, fromDistance, toDistance);
                double yaw = Math.toRadians(Mth.lerp(t, fromYaw, toYaw));
                double pitch = Math.toRadians(Mth.lerp(t, fromElevation, toElevation));
                Vec3 out = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
                Vec3 eye = target.add(out.scale(distance * Math.cos(pitch))).add(0, distance * Math.sin(pitch), 0);
                placeCamera(mc, eye, target, first);
            }), 0);
        }

        /**
         * Summons something at a spot measured from the anchor.
         */
        Scene summonAt(String type, double x, double y, double z, String data) {
            return then(minecraft -> {
                IntegratedServer server = minecraft.getSingleplayerServer();
                if (server == null) {
                    return;
                }
                Vec3 at = anchor.add(x, y, z);
                String command = String.format(java.util.Locale.ROOT, "summon %s %.2f %.2f %.2f %s", type, at.x, at.y, at.z, data);
                server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command));
            }, 1);
        }

        /**
         * Writes down in the log where the player is, measured from the anchor, and the ground's height there.
         */
        Scene whereLog(String label) {
            return then(minecraft -> {
                if (minecraft.player != null && minecraft.level != null) {
                    Vec3 at = minecraft.player.position().subtract(anchor);
                    int ground = minecraft.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, minecraft.player.getBlockX(),
                            minecraft.player.getBlockZ());
                    Scarlet.LOG.info("Showcase [{}]: player at {} {} {}, ground at {}", label, String.format(java.util.Locale.ROOT, "%.1f", at.x),
                            String.format(java.util.Locale.ROOT, "%.1f", at.y), String.format(java.util.Locale.ROOT, "%.1f", at.z),
                            String.format(java.util.Locale.ROOT, "%.1f", ground - anchor.y));
                }
            }, 0);
        }

        /**
         * Has later orbits look some blocks ahead of whoever they circle, as they faced when the orbit began.
         */
        Scene lookAhead(double blocks) {
            return then(minecraft -> lookAhead = blocks, 0);
        }

        /**
         * Lets the film's clock run slower or faster than the game's: below one, slow motion, drawn smooth between the
         * ticks; above one, time-lapse.
         */
        Scene filmSpeed(float speed) {
            return then(minecraft -> ShowcaseRecorder.speed(speed), 0);
        }

        /**
         * Puts the free camera at a spot looking at another. A cut jumps there; otherwise it moves there over the tick,
         * drawn in between.
         */
        private static void placeCamera(Minecraft minecraft, Vec3 eye, Vec3 target, boolean cut) {
            if (minecraft.level == null) {
                return;
            }
            if (camera == null || camera.level() != minecraft.level) {
                camera = createCamera(minecraft);
                cut = true;
            }
            Vec3 to = target.subtract(eye);
            float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
            float pitch = (float) Math.toDegrees(-Math.atan2(to.y, Math.hypot(to.x, to.z)));
            if (cut || minecraft.getCameraEntity() != camera) {
                camera.snapTo(eye.x, eye.y - camera.getEyeHeight(), eye.z, yaw, pitch);
                camera.setYHeadRot(yaw);
                camera.yHeadRotO = yaw;
                camera.setOldPosAndRot();
            } else {
                // turning the short way round, so the view never spins through the long way
                float turned = camera.getYRot() + Mth.wrapDegrees(yaw - camera.getYRot());
                camera.setOldPosAndRot();
                camera.yHeadRotO = camera.getYHeadRot();
                camera.setPos(eye.x, eye.y - camera.getEyeHeight(), eye.z);
                camera.setYRot(turned);
                camera.setXRot(pitch);
                camera.setYHeadRot(turned);
            }
            minecraft.options.setCameraType(CameraType.FIRST_PERSON);
            minecraft.setCameraEntity(camera);
        }

        /**
         * Makes the nearest mannequin the focus of later camera moves. The local player is never drawn from a detached
         * camera, so close-ups of worn items use a mannequin.
         */
        Scene subject() {
            then(minecraft -> {
            }, 10);
            return then(minecraft -> {
                if (minecraft.level == null || minecraft.player == null) {
                    return;
                }
                double best = Double.MAX_VALUE;
                for (Entity entity : minecraft.level.entitiesForRendering()) {
                    if (entity instanceof Mannequin && entity.distanceToSqr(minecraft.player) < best) {
                        best = entity.distanceToSqr(minecraft.player);
                        subject = entity;
                    }
                }
            }, 0);
        }

        Scene playerCamera() {
            return then(minecraft -> {
                move = null;
                minecraft.setCameraEntity(minecraft.player);
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
            }, 2);
        }

        /**
         * Looks out through the creature your spirit is in again, after a free camera looked elsewhere.
         */
        Scene dreamCamera() {
            return then(minecraft -> {
                move = null;
                Entity inside = MindControlClient.insideOf();
                if (inside != null) {
                    minecraft.setCameraEntity(inside);
                    minecraft.options.setCameraType(CameraType.FIRST_PERSON);
                }
            }, 2);
        }

        /**
         * Makes the dreamwalker's body nearest the view the focus of later camera moves.
         */
        Scene subjectBody() {
            return then(minecraft -> {
                Entity viewer = minecraft.getCameraEntity();
                if (minecraft.level == null || viewer == null) {
                    return;
                }
                double best = Double.MAX_VALUE;
                for (Entity entity : minecraft.level.entitiesForRendering()) {
                    if (entity instanceof DreamBody && entity.distanceToSqr(viewer) < best) {
                        best = entity.distanceToSqr(viewer);
                        subject = entity;
                    }
                }
            }, 0);
        }

        /**
         * Makes the creature your spirit or held mind is in the focus of later camera moves.
         */
        Scene subjectHeld() {
            return then(minecraft -> {
                if (MindControlClient.insideOf() != null) {
                    subject = MindControlClient.insideOf();
                }
            }, 0);
        }

        /**
         * Turns the head of what you look out through toward the current subject.
         */
        Scene aimHeldAtSubject() {
            return then(minecraft -> {
                Entity inside = MindControlClient.insideOf();
                if (inside == null || subject == null) {
                    return;
                }
                Vec3 to = subject.position().add(0.0, 0.9, 0.0).subtract(inside.getEyePosition());
                float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
                float pitch = (float) Math.toDegrees(-Math.atan2(to.y, Math.hypot(to.x, to.z)));
                MindControlClient.turn(Mth.wrapDegrees(yaw - MindControlClient.yaw()) / 0.15, (pitch - MindControlClient.pitch()) / 0.15);
            }, 4);
        }

        /**
         * Writes down in the log where the player's spirit is, on both sides, to read against the shots.
         */
        Scene dreamLog(String label) {
            return then(minecraft -> {
                IntegratedServer server = minecraft.getSingleplayerServer();
                if (server == null || minecraft.player == null) {
                    return;
                }
                java.util.UUID id = minecraft.player.getUUID();
                boolean clientAway = DreamwalkClient.away();
                Entity inside = MindControlClient.insideOf();
                String insideName = inside == null ? "nothing" : inside.getType().getDescriptionId();
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(id);
                    if (player != null) {
                        Entity camera = player.getCamera();
                        int bodies = player.level().getEntities(EntityTypeTest.forClass(DreamBody.class), body -> true).size();
                        Scarlet.LOG.info("Showcase [{}]: away {} (client: away {}, inside {}), in {} as {} at {}, looking out of {} at {}; "
                                        + "{} bodies here, remembered away: {}", label, Dreamwalk.isAway(player), clientAway, insideName,
                                player.level().dimension().identifier(), player.gameMode(), player.blockPosition(), camera.getType().getDescriptionId(),
                                camera.blockPosition(), bodies, Services.PLAYER_DATA.dreamwalk(player).away().isPresent());
                    }
                });
            }, 0);
        }

        /**
         * Writes down in the log what stands up the column the player's Hex was cast from and the columns either side of
         * it, and where the player is, to read a block missing from their home against its neighbours.
         */
        Scene columnLog(String label) {
            return then(minecraft -> {
                IntegratedServer server = minecraft.getSingleplayerServer();
                if (server == null || minecraft.player == null) {
                    return;
                }
                java.util.UUID id = minecraft.player.getUUID();
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(id);
                    Hex hex = Hexes.find(server, id);
                    if (player == null || hex == null) {
                        Scarlet.LOG.info("Showcase [{}]: no Hex", label);
                        return;
                    }
                    BlockPos center = BlockPos.containing(hex.center());
                    StringBuilder columns = new StringBuilder();
                    for (int dx = -1; dx <= 1; dx++) {
                        columns.append(dx == 0 ? "\n  cast from:" : dx < 0 ? "\n  west:     " : "\n  east:     ");
                        for (int y = center.getY() - 6; y <= center.getY() + 12; y++) {
                            columns.append(' ').append(y).append('=')
                                    .append(BuiltInRegistries.BLOCK.getKey(player.level().getBlockState(center.offset(dx, y - center.getY(), 0)).getBlock()).getPath());
                        }
                    }
                    Scarlet.LOG.info("Showcase [{}]: Hex cast from {}, player at {}{}", label, hex.center(), player.position(), columns);
                });
            }, 0);
        }

        /**
         * Calls up an era, walks the cow off and back, and winds it all back, held from the remote or with the rewind key,
         * photographing the picture as it winds.
         */
        Scene rewindIn(String era, String label, boolean byKey) {
            Scene scene = command("execute as @a run scarlet hex era " + era).then(minecraft -> {
            }, 90);
            for (int step = 0; step < 3; step++) {
                scene = scene.command("execute as @e[tag=rw_walker] at @s run tp @s ~2 ~ ~").then(minecraft -> {
                }, 8);
            }
            scene = byKey ? scene.then(minecraft -> ScarletKeyMappings.REWIND.setDown(true), 0) : scene.remote(ShowrunnerPayload.REWIND, 1);
            scene = scene.shot(label + "_a", 6).shot(label + "_b", 12).then(minecraft -> {
            }, 14);
            scene = byKey ? scene.then(minecraft -> ScarletKeyMappings.REWIND.setDown(false), 2) : scene.remote(ShowrunnerPayload.REWIND, 0);
            return scene.then(minecraft -> {
            }, 70);
        }

        /**
         * Writes down in the log what the rewind scene left where, measured from the anchor: its creatures and how hurt,
         * its blocks and the chest's apples, what lies on the ground and what the player holds.
         */
        Scene rewindLog(String label) {
            return then(minecraft -> {
                IntegratedServer server = minecraft.getSingleplayerServer();
                if (server == null || minecraft.player == null) {
                    return;
                }
                java.util.UUID id = minecraft.player.getUUID();
                Vec3 from = anchor;
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(id);
                    if (player == null) {
                        return;
                    }
                    net.minecraft.server.level.ServerLevel level = player.level();
                    StringBuilder line = new StringBuilder();
                    for (String tag : List.of("rw_walker", "rw_victim", "rw_hurt", "rw_newborn", "rw_thrown")) {
                        List<Entity> tagged = level.getEntities((Entity) null, player.getBoundingBox().inflate(40), e -> e.entityTags().contains(tag));
                        line.append("\n  ").append(tag).append(": ");
                        if (tagged.isEmpty()) {
                            line.append("gone");
                            continue;
                        }
                        Entity entity = tagged.getFirst();
                        Vec3 at = entity.position().subtract(from);
                        line.append(String.format(java.util.Locale.ROOT, "at %.1f %.1f %.1f", at.x, at.y, at.z));
                        if (entity instanceof net.minecraft.world.entity.LivingEntity living) {
                            line.append(String.format(java.util.Locale.ROOT, ", health %.1f", living.getHealth()));
                        }
                    }
                    for (int[] spot : new int[][] {{2, 0, -3}, {0, 0, -4}, {-2, 0, -3}, {1, 0, -2}}) {
                        BlockPos pos = BlockPos.containing(from.add(spot[0], spot[1], spot[2]));
                        line.append(String.format(java.util.Locale.ROOT, "\n  block %d %d %d: %s", spot[0], spot[1], spot[2],
                                BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).getPath()));
                        if (level.getBlockEntity(pos) instanceof net.minecraft.world.Container chest) {
                            int apples = 0;
                            for (int slot = 0; slot < chest.getContainerSize(); slot++) {
                                apples += chest.getItem(slot).is(net.minecraft.world.item.Items.APPLE) ? chest.getItem(slot).getCount() : 0;
                            }
                            line.append(", ").append(apples).append(" apples in it");
                        }
                    }
                    for (net.minecraft.world.entity.item.ItemEntity item : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                            player.getBoundingBox().inflate(16))) {
                        line.append("\n  lying: ").append(item.getItem().getCount()).append(' ')
                                .append(BuiltInRegistries.ITEM.getKey(item.getItem().getItem()).getPath());
                    }
                    line.append("\n  carrying:");
                    for (ItemStack carried : player.getInventory().getNonEquipmentItems()) {
                        if (!carried.isEmpty()) {
                            line.append(' ').append(carried.getCount()).append(' ').append(BuiltInRegistries.ITEM.getKey(carried.getItem()).getPath());
                        }
                    }
                    Hex hex = Hexes.find(server, id);
                    line.append("\n  hex: ").append(hex == null ? "none" : hex.phase().getSerializedName());
                    Scarlet.LOG.info("Showcase [{}]:{}", label, line);
                });
            }, 0);
        }

        /**
         * Has the player's spirit remember standing somewhere, as if they had been there.
         */
        Scene rememberStanding(ResourceKey<Level> dimension, BlockPos pos) {
            return then(minecraft -> {
                IntegratedServer server = minecraft.getSingleplayerServer();
                if (server == null || minecraft.player == null) {
                    return;
                }
                java.util.UUID id = minecraft.player.getUUID();
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(id);
                    if (player != null) {
                        Services.PLAYER_DATA.setDreamwalk(player, Services.PLAYER_DATA.dreamwalk(player).stoodAt(dimension, pos));
                    }
                });
            }, 2);
        }

        /**
         * Marks where the player stands now, for later views and aims to be placed from.
         */
        Scene anchor() {
            return then(minecraft -> {
                if (minecraft.player != null) {
                    anchor = minecraft.player.position();
                }
            }, 0);
        }

        /**
         * Moves a free camera to a spot measured from the anchor, looking at another.
         */
        Scene view(double x, double y, double z, double targetX, double targetY, double targetZ) {
            return then(minecraft -> {
                move = null;
                if (minecraft.level == null) {
                    return;
                }
                if (camera == null || camera.level() != minecraft.level) {
                    camera = createCamera(minecraft);
                }
                Vec3 eye = anchor.add(x, y, z);
                Vec3 toTarget = anchor.add(targetX, targetY, targetZ).subtract(eye);
                float lookYaw = (float) Math.toDegrees(Math.atan2(-toTarget.x, toTarget.z));
                float lookPitch = (float) Math.toDegrees(-Math.atan2(toTarget.y, Math.hypot(toTarget.x, toTarget.z)));
                camera.snapTo(eye.x, eye.y - camera.getEyeHeight(), eye.z, lookYaw, lookPitch);
                camera.setYHeadRot(lookYaw);
                camera.yHeadRotO = lookYaw;
                camera.setOldPosAndRot();
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
                minecraft.setCameraEntity(camera);
            }, 3);
        }

        /**
         * Moves a free camera to a spot measured from the nearest creature but the player, wherever it is now, looking at
         * its middle.
         */
        Scene viewMob(double x, double y, double z) {
            return then(minecraft -> {
                move = null;
                if (minecraft.level == null || minecraft.player == null) {
                    return;
                }
                Entity nearest = null;
                double best = Double.MAX_VALUE;
                for (Entity entity : minecraft.level.entitiesForRendering()) {
                    if (entity instanceof net.minecraft.world.entity.Mob && entity.distanceToSqr(minecraft.player) < best) {
                        best = entity.distanceToSqr(minecraft.player);
                        nearest = entity;
                    }
                }
                if (nearest == null) {
                    return;
                }
                if (camera == null || camera.level() != minecraft.level) {
                    camera = createCamera(minecraft);
                }
                Vec3 target = nearest.position().add(0.0, nearest.getBbHeight() * 0.5, 0.0);
                Vec3 eye = target.add(x, y, z);
                Vec3 toTarget = target.subtract(eye);
                float lookYaw = (float) Math.toDegrees(Math.atan2(-toTarget.x, toTarget.z));
                float lookPitch = (float) Math.toDegrees(-Math.atan2(toTarget.y, Math.hypot(toTarget.x, toTarget.z)));
                camera.snapTo(eye.x, eye.y - camera.getEyeHeight(), eye.z, lookYaw, lookPitch);
                camera.setYHeadRot(lookYaw);
                camera.yHeadRotO = lookYaw;
                camera.setOldPosAndRot();
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
                minecraft.setCameraEntity(camera);
            }, 1);
        }

        /**
         * Sets a telephone measured from the anchor ringing, as if someone called.
         */
        Scene ring(int x, int y, int z) {
            return then(minecraft -> {
                IntegratedServer server = minecraft.getSingleplayerServer();
                if (server == null) {
                    return;
                }
                BlockPos pos = BlockPos.containing(anchor.add(x, y, z));
                server.execute(() -> {
                    net.minecraft.server.level.ServerLevel level = server.overworld();
                    net.minecraft.world.level.block.state.BlockState state = level.getBlockState(pos);
                    if (state.getBlock() instanceof com.yashjit.scarlet.decor.TelephoneBlock phone) {
                        level.setBlock(pos, state.setValue(com.yashjit.scarlet.decor.TelephoneBlock.RINGING, true), net.minecraft.world.level.block.Block.UPDATE_ALL);
                        level.scheduleTick(pos, phone, 1);
                    }
                });
            }, 2);
        }

        /**
         * Sits the creature nearest a seat measured from the anchor straight down on it.
         */
        Scene seat(int x, int y, int z) {
            return then(minecraft -> {
                IntegratedServer server = minecraft.getSingleplayerServer();
                if (server == null) {
                    return;
                }
                BlockPos pos = BlockPos.containing(anchor.add(x, y, z));
                server.execute(() -> {
                    net.minecraft.server.level.ServerLevel level = server.overworld();
                    net.minecraft.world.level.block.state.BlockState state = level.getBlockState(pos);
                    if (!(state.getBlock() instanceof com.yashjit.scarlet.decor.SeatBlock block)) {
                        return;
                    }
                    var mobs = level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new net.minecraft.world.phys.AABB(pos).inflate(6.0),
                            mob -> !mob.isPassenger());
                    mobs.sort(java.util.Comparator.comparingDouble(mob -> mob.distanceToSqr(Vec3.atCenterOf(pos))));
                    if (!mobs.isEmpty()) {
                        com.yashjit.scarlet.entity.Seat.sit(level, pos, block.seatHeight(state),
                                state.getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING), mobs.getFirst());
                    }
                });
            }, 2);
        }

        /**
         * Puts the player at a spot measured from the anchor, still facing the way they were.
         */
        Scene place(double x, double y, double z) {
            return then(minecraft -> {
                IntegratedServer server = minecraft.getSingleplayerServer();
                if (server != null) {
                    Vec3 at = anchor.add(x, y, z);
                    String command = String.format(java.util.Locale.ROOT, "tp @a %.2f %.2f %.2f", at.x, at.y, at.z);
                    server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command));
                }
            }, 2);
        }

        /**
         * Turns the player to look at a spot measured from the anchor.
         */
        Scene aimAt(double x, double y, double z) {
            return then(minecraft -> {
                var player = minecraft.player;
                if (player == null) {
                    return;
                }
                Vec3 to = anchor.add(x, y, z).subtract(player.getEyePosition());
                float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
                float pitch = (float) Math.toDegrees(-Math.atan2(to.y, Math.hypot(to.x, to.z)));
                player.setYRot(yaw);
                player.setXRot(pitch);
                player.setYHeadRot(yaw);
                player.setYBodyRot(yaw);
            }, 2);
        }

        Scene suitUp() {
            return then(minecraft -> Services.NETWORK.sendToServer(ToggleSuitPayload.INSTANCE), 0);
        }

        /**
         * Dismisses the costume left over from an earlier run and waits for the transformation to finish.
         */
        Scene ensureUnsuited() {
            return then(minecraft -> {
                if (minecraft.player != null && Services.PLAYER_DATA.get(minecraft.player).suited()) {
                    Services.NETWORK.sendToServer(ToggleSuitPayload.INSTANCE);
                }
            }, 40);
        }

        /**
         * Suits up under a camera looking up past the head into the sky, catching the crown flare against the clouds,
         * then suits down again.
         */
        Scene flare(String name, float yawOffset) {
            return look(2.4, yawOffset, -14, 1.7).suitUp().shot(name, 27).shot(name + "_after", 10)
                    .suitUp().then(minecraft -> {
                    }, 40);
        }

        /**
         * Presses or releases the use button, exactly as holding right click would.
         */
        Scene hold(boolean down) {
            return then(minecraft -> minecraft.options.keyUse.setDown(down), 0);
        }

        /**
         * Writes down in the log how much of the crash scene's room of planks and wall of stone bricks stands.
         */
        Scene logStanding(String when) {
            return then(minecraft -> {
                IntegratedServer server = minecraft.getSingleplayerServer();
                if (server == null) {
                    return;
                }
                BlockPos origin = BlockPos.containing(anchor);
                server.execute(() -> {
                    ServerLevel level = server.overworld();
                    int planks = 0;
                    for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-3, 0, 4), origin.offset(3, 4, 9))) {
                        if (level.getBlockState(pos).is(Blocks.OAK_PLANKS)) {
                            planks++;
                        }
                    }
                    int bricks = 0;
                    for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-5, 0, 13), origin.offset(5, 9, 14))) {
                        if (level.getBlockState(pos).is(Blocks.STONE_BRICKS)) {
                            bricks++;
                        }
                    }
                    Scarlet.LOG.info("Showcase: {}: {} of 135 planks and {} of 220 stone bricks stand", when, planks, bricks);
                });
            }, 2);
        }

        /**
         * Writes down in the log the rank of the crown the player wears, as this client and the server each see it, and
         * the mastery stored on it.
         */
        Scene logMastery(String when) {
            return then(minecraft -> {
                IntegratedServer server = minecraft.getSingleplayerServer();
                if (minecraft.player == null || server == null) {
                    return;
                }
                int here = Mastery.rank(minecraft.player);
                UUID id = minecraft.player.getUUID();
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(id);
                    if (player != null) {
                        Scarlet.LOG.info("Showcase: {}: the crown's rank is {} here and {} on the server, with {} mastery on it and {} of {} energy",
                                when, here, Mastery.rank(player), Mastery.xp(player.getItemBySlot(EquipmentSlot.HEAD)),
                                Math.round(Magic.energy(player, player.level().getGameTime())), Math.round(Magic.maxEnergy(player)));
                    }
                });
            }, 2);
        }

        /**
         * Writes down in the log how big the player's Hex is, how many blocks its town has put down, and how long the
         * server's ticks have taken: on average, and the longest of the last hundred.
         */
        Scene logHexSize(String when) {
            return then(minecraft -> {
                IntegratedServer server = minecraft.getSingleplayerServer();
                if (minecraft.player == null || server == null) {
                    return;
                }
                UUID id = minecraft.player.getUUID();
                server.execute(() -> {
                    Hex hex = HexData.of(server.overworld()).byCaster(id);
                    long longest = 0;
                    for (long nanos : server.getTickTimesNanos()) {
                        longest = Math.max(longest, nanos);
                    }
                    float wall = hex == null ? 0.0F : Hexes.wallRadius(hex, server.overworld().getGameTime());
                    net.minecraft.server.level.ServerPlayer watcher = server.getPlayerList().getPlayer(id);
                    double seenTo = (server.getPlayerList().getViewDistance() + 1) * 16.0;
                    String size = hex == null ? "no Hex" : String.format(java.util.Locale.ROOT,
                            "the Hex %s at %.0f blocks, its wall at %.0f, its town %d blocks, %d out past its wall (%d where the player could see)",
                            hex.phase(), hex.radius(), wall, hex.town() == null ? 0 : hex.town().size(),
                            hex.town() == null ? 0 : hex.town().standingOutside(hex.center(), wall),
                            hex.town() == null || watcher == null ? 0 : hex.town().standingOutside(hex.center(), wall, watcher.position(), seenTo));
                    HexData data = HexData.of(server.overworld());
                    // how many ticks the server has got through a second since last written down, out of 20
                    long nanos = System.nanoTime();
                    double pace = loggedAt == 0L ? 20.0 : (server.getTickCount() - loggedTick) * 1.0E9 / (nanos - loggedAt);
                    int ticks = Math.max(1, server.getTickCount() - loggedTick);
                    // what the towns did since last written down, a tick at a time
                    long placed = com.yashjit.scarlet.hex.town.HexTown.placedEver() - loggedPlaced;
                    long putBack = com.yashjit.scarlet.hex.town.HexTown.putBackEver() - loggedPutBack;
                    long townNanos = Hexes.townNanosEver() - loggedTownNanos;
                    boolean first = loggedAt == 0L;
                    loggedAt = nanos;
                    loggedTick = server.getTickCount();
                    loggedPlaced += placed;
                    loggedPutBack += putBack;
                    loggedTownNanos += townNanos;
                    long[] stages = com.yashjit.scarlet.hex.town.HexTown.stageNanos();
                    long[] spent = new long[stages.length];
                    for (int k = 0; k < stages.length; k++) {
                        spent[k] = stages[k] - loggedStages[k];
                    }
                    loggedStages = stages;
                    String work = first ? "" : String.format(java.util.Locale.ROOT,
                            ", the town putting down %d and back %d blocks a tick in %.1f ms (back %.1f, starting %.1f with %.1f lots surveyed in %.1f, down %.1f, restyling %.1f)",
                            placed / ticks, putBack / ticks, townNanos / 1.0E6 / ticks, spent[0] / 1.0E6 / ticks, spent[1] / 1.0E6 / ticks,
                            spent[4] / (double) ticks, spent[5] / 1.0E6 / ticks, spent[2] / 1.0E6 / ticks, spent[3] / 1.0E6 / ticks);
                    Scarlet.LOG.info(String.format(java.util.Locale.ROOT, "Showcase: %s: %s, %d left over in %d chunks, ticks taking %.1f ms on average and %.1f at most, %.1f ticks a second%s",
                            when, size, data.leftoverCount(), data.leftoverChunks(), server.getAverageTickTimeNanos() / 1.0E6, longest / 1.0E6, pace, work));
                });
            }, 2);
        }

        /**
         * Writes down in the log how much the player's Hex has painted, how much paint waits to change back where it
         * couldn't yet, and how many bricks there are about where it was cast, if the land there is loaded.
         */
        Scene logPaint(String when, Vec3[] cast) {
            return then(minecraft -> {
                IntegratedServer server = minecraft.getSingleplayerServer();
                if (minecraft.player == null || server == null) {
                    return;
                }
                UUID id = minecraft.player.getUUID();
                server.execute(() -> {
                    ServerLevel level = server.overworld();
                    HexData data = HexData.of(level);
                    Hex hex = data.byCaster(id);
                    if (hex != null) {
                        cast[0] = hex.center();
                    }
                    String there = "not cast";
                    if (cast[0] != null) {
                        BlockPos middle = BlockPos.containing(cast[0]);
                        if (com.yashjit.scarlet.hex.town.Terrain.isReady(level, middle)) {
                            int bricks = 0;
                            for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-10, -6, -10), middle.offset(10, 6, 10))) {
                                if (level.getBlockState(pos).is(Blocks.BRICKS)) {
                                    bricks++;
                                }
                            }
                            there = bricks + " bricks about where it was cast";
                        } else {
                            there = "the land where it was cast not loaded";
                        }
                    }
                    Scarlet.LOG.info(String.format(java.util.Locale.ROOT, "Showcase: %s: %s, %d painted blocks and %d kept things left over, %s",
                            when, hex == null ? "no Hex" : hex.phase() + " with " + hex.paintedCount() + " painted",
                            data.leftoverPaintCount(), data.leftoverKeptCount(), there));
                });
            }, 2);
        }

        /**
         * Writes down in the log how the player's Hex stands, how much of its home's lot stands built, and the homes left
         * standing on their own, how far each has got.
         */
        Scene logRemnants(String when) {
            return then(minecraft -> {
                IntegratedServer server = minecraft.getSingleplayerServer();
                if (minecraft.player == null || server == null) {
                    return;
                }
                UUID id = minecraft.player.getUUID();
                StringBuilder left = new StringBuilder();
                long seen = minecraft.level == null ? 0 : minecraft.level.getGameTime();
                for (var shown : Hexes.clientRemnants()) {
                    left.append(String.format(java.util.Locale.ROOT, " one %d ticks on, glitching %.2f;", seen - shown.start(), shown.glitch(seen)));
                }
                server.execute(() -> {
                    ServerLevel level = server.overworld();
                    HexData data = HexData.of(level);
                    long now = level.getGameTime();
                    Hex hex = data.byCaster(id);
                    String home = "no home";
                    if (hex != null && hex.town() != null) {
                        var part = hex.town().home(BlockPos.containing(hex.center()));
                        if (part != null) {
                            int standing = 0;
                            int ground = (int) Math.floor(anchor.y);
                            for (int x = part.minX(); x <= part.maxX(); x++) {
                                for (int z = part.minZ(); z <= part.maxZ(); z++) {
                                    for (int y = ground; y < ground + 14; y++) {
                                        if (!level.getBlockState(new BlockPos(x, y, z)).isAir()) {
                                            standing++;
                                        }
                                    }
                                }
                            }
                            home = String.format(java.util.Locale.ROOT, "%d blocks standing on its home's lot, %s", standing,
                                    hex.town().isHomeFinished(BlockPos.containing(hex.center())) ? "not going up" : "going up");
                        }
                    }
                    Scarlet.LOG.info(String.format(java.util.Locale.ROOT, "Showcase: %s: %s, %s; homes left standing:%s", when,
                            hex == null ? "no Hex" : String.format(java.util.Locale.ROOT, "the Hex %s at %.0f blocks, its wall at %.1f", hex.phase(),
                                    hex.radius(), Hexes.wallRadius(hex, now)), home, left.isEmpty() ? " none" : left));
                });
            }, 2);
        }

        /**
         * Writes down in the log what a Hex made the player carries, how far each is through glitching out and whether
         * it says so, what lies dropped near them, and what stands three blocks ahead of the anchor.
         */
        Scene logHexMade(String when) {
            return then(minecraft -> {
                IntegratedServer server = minecraft.getSingleplayerServer();
                if (minecraft.player == null || minecraft.level == null || server == null) {
                    return;
                }
                long now = minecraft.level.getGameTime();
                StringBuilder carried = new StringBuilder();
                var inventory = minecraft.player.getInventory();
                for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                    ItemStack stack = inventory.getItem(slot);
                    if (com.yashjit.scarlet.decor.HexMade.maker(stack) != null) {
                        boolean says = stack.getTooltipLines(net.minecraft.world.item.Item.TooltipContext.of(minecraft.level), minecraft.player,
                                net.minecraft.world.item.TooltipFlag.NORMAL).stream().anyMatch(line -> line.getString().contains("Hex"));
                        carried.append(String.format(java.util.Locale.ROOT, " %s %s%s;", BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath(),
                                com.yashjit.scarlet.decor.HexMade.fading(stack, now) < 0 ? "whole" : String.format(java.util.Locale.ROOT, "glitching %.2f",
                                        com.yashjit.scarlet.decor.HexMade.fading(stack, now)), says ? "" : ", saying nothing"));
                    }
                }
                Vec3 at = minecraft.player.position();
                server.execute(() -> {
                    ServerLevel level = server.overworld();
                    var near = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(8.0));
                    long hexs = near.stream().filter(item -> com.yashjit.scarlet.decor.HexMade.maker(item.getItem()) != null).count();
                    BlockState ahead = level.getBlockState(BlockPos.containing(anchor.add(0.0, 0.0, 3.0)));
                    Scarlet.LOG.info("Showcase: {}: carrying{}; {} lying near, {} of them the Hex's; three ahead {}", when,
                            carried.isEmpty() ? " nothing the Hex made" : carried, near.size(), hexs, name(ahead));
                });
            }, 2);
        }

        /** The player throws down whatever they hold, as the drop key would. */
        Scene dropHeld() {
            return then(minecraft -> {
                IntegratedServer server = minecraft.getSingleplayerServer();
                if (minecraft.player == null || server == null) {
                    return;
                }
                UUID id = minecraft.player.getUUID();
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(id);
                    if (player != null) {
                        player.drop(true);
                    }
                });
            }, 2);
        }

        /**
         * Writes down in the log the health of the player and of everything alive near the anchor, measured from it.
         */
        Scene logHealth(String when) {
            return then(minecraft -> {
                IntegratedServer server = minecraft.getSingleplayerServer();
                if (server == null) {
                    return;
                }
                server.execute(() -> {
                    StringBuilder found = new StringBuilder();
                    for (var living : server.overworld().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                            new net.minecraft.world.phys.AABB(anchor, anchor).inflate(20.0))) {
                        Vec3 at = living.position().subtract(anchor);
                        found.append(String.format(java.util.Locale.ROOT, " %s at %.1f %.1f %.1f with %.1f;", BuiltInRegistries.ENTITY_TYPE.getKey(living.getType()).getPath(),
                                at.x, at.y, at.z, living.getHealth()));
                    }
                    Scarlet.LOG.info("Showcase: {}:{}", when, found);
                });
            }, 2);
        }

        /**
         * Writes down in the log every chaos bolt in flight, how far from the anchor and how long it has flown.
         */
        Scene logBolts(String when) {
            return then(minecraft -> {
                IntegratedServer server = minecraft.getSingleplayerServer();
                if (server == null) {
                    return;
                }
                server.execute(() -> {
                    StringBuilder found = new StringBuilder();
                    for (Entity entity : server.overworld().getAllEntities()) {
                        if (entity instanceof com.yashjit.scarlet.entity.ChaosBolt bolt) {
                            found.append(String.format(java.util.Locale.ROOT, " one %.0f blocks off, %d ticks out;", bolt.position().distanceTo(anchor), bolt.tickCount));
                        }
                    }
                    Scarlet.LOG.info("Showcase: {}:{}", when, found.isEmpty() ? " no bolt" : found);
                });
            }, 1);
        }

        /**
         * Writes down in the log where the player's Hex stands and where its home goes, measured from the anchor, which
         * a scene marks where they stand to cast it.
         */
        Scene logHome(String when) {
            return then(minecraft -> {
                IntegratedServer server = minecraft.getSingleplayerServer();
                if (minecraft.player == null || server == null) {
                    return;
                }
                UUID id = minecraft.player.getUUID();
                Vec3 cast = anchor;
                server.execute(() -> {
                    Hex hex = HexData.of(server.overworld()).byCaster(id);
                    if (hex == null) {
                        Scarlet.LOG.info("Showcase: {}: no Hex", when);
                        return;
                    }
                    Vec3 at = hex.center().subtract(cast);
                    String home = "no home";
                    var part = hex.town() == null ? null : hex.town().home(BlockPos.containing(hex.center()));
                    if (part != null) {
                        boolean around = cast.x >= part.minX() && cast.x < part.maxX() + 1 && cast.z >= part.minZ() && cast.z < part.maxZ() + 1;
                        home = String.format(java.util.Locale.ROOT, "its home's lot %s where they cast, its middle %.1f blocks off",
                                around ? "takes in" : "misses", Math.hypot(part.centerX() - cast.x, part.centerZ() - cast.z));
                    }
                    Scarlet.LOG.info(String.format(java.util.Locale.ROOT, "Showcase: %s: the Hex %s from %.1f %.1f off where they cast, %s", when,
                            hex.phase(), at.x, at.z, home));
                });
            }, 2);
        }

        /**
         * A right click on a block measured from the anchor, as a player gives it: the game's own use of what is in hand
         * on a block, its top face.
         */
        Scene useBlock(int x, int y, int z) {
            return then(minecraft -> {
                if (minecraft.player == null || minecraft.gameMode == null) {
                    return;
                }
                BlockPos pos = BlockPos.containing(anchor.add(x, y, z));
                minecraft.gameMode.useItemOn(minecraft.player, net.minecraft.world.InteractionHand.MAIN_HAND,
                        new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false));
            }, 4);
        }

        /**
         * A right click on the nearest car, as a player gives it.
         */
        Scene getInCar() {
            return then(minecraft -> {
                if (minecraft.player == null || minecraft.gameMode == null || minecraft.level == null) {
                    return;
                }
                List<com.yashjit.scarlet.entity.ParkedCar> cars = minecraft.level.getEntitiesOfClass(com.yashjit.scarlet.entity.ParkedCar.class,
                        minecraft.player.getBoundingBox().inflate(10.0));
                if (!cars.isEmpty()) {
                    minecraft.gameMode.interact(minecraft.player, cars.getFirst(), new net.minecraft.world.phys.EntityHitResult(cars.getFirst()),
                            net.minecraft.world.InteractionHand.MAIN_HAND);
                }
            }, 6);
        }

        /**
         * Writes down in the log where the nearest car is, measured from the anchor, which way it faces, how fast it goes
         * and who is in it.
         */
        Scene logCar(String when) {
            return then(minecraft -> {
                if (minecraft.player == null || minecraft.level == null) {
                    return;
                }
                List<com.yashjit.scarlet.entity.ParkedCar> cars = minecraft.level.getEntitiesOfClass(com.yashjit.scarlet.entity.ParkedCar.class,
                        minecraft.player.getBoundingBox().inflate(40.0));
                if (cars.isEmpty()) {
                    Scarlet.LOG.info("Showcase: {}: no car", when);
                    return;
                }
                cars.sort(java.util.Comparator.comparingDouble(car -> car.distanceToSqr(minecraft.player)));
                var car = cars.getFirst();
                Vec3 at = car.position().subtract(anchor);
                Scarlet.LOG.info(String.format(java.util.Locale.ROOT, "Showcase: %s: the car at %.1f %.2f %.1f facing %.0f going %.2f, %d riding, the player %s,"
                                + " %.0f%% left%s%s%s, water %.2f deep",
                        when, at.x, at.y, at.z, Mth.wrapDegrees(car.getYRot()), car.speed(), car.getPassengers().size(),
                        minecraft.player.getVehicle() == car ? "driving" : "on foot", car.condition() * 100.0F, car.wrecked() ? ", wrecked" : "",
                        car.flooded() ? ", flooded" : "", car.isOnFire() ? ", burning" : "",
                        car.getFluidHeight(net.minecraft.tags.FluidTags.WATER)));
            }, 1);
        }

        /**
         * Writes down in the log every creature near the anchor but the player: what it is, where, measured from the
         * anchor, how much health it has and how it is moving.
         */
        Scene logLiving(String when) {
            return then(minecraft -> {
                IntegratedServer server = minecraft.getSingleplayerServer();
                if (server == null) {
                    return;
                }
                server.execute(() -> {
                    StringBuilder found = new StringBuilder();
                    for (var living : server.overworld().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                            new net.minecraft.world.phys.AABB(anchor, anchor).inflate(64.0), living -> !(living instanceof net.minecraft.world.entity.player.Player))) {
                        Vec3 at = living.position().subtract(anchor);
                        Vec3 going = living.getDeltaMovement();
                        found.append(String.format(java.util.Locale.ROOT, " %s at %.1f %.1f %.1f, %.1f health, moving %.2f %.2f %.2f;",
                                BuiltInRegistries.ENTITY_TYPE.getKey(living.getType()).getPath(), at.x, at.y, at.z, living.getHealth(), going.x, going.y, going.z));
                    }
                    Scarlet.LOG.info("Showcase: {}:{}", when, found.isEmpty() ? " no one" : found);
                });
            }, 1);
        }

        /**
         * Writes down in the log what the player carries of the decorations, the car and the kitchen's food, and how much
         * chaos energy they have.
         */
        Scene logCarried(String when) {
            return then(minecraft -> {
                IntegratedServer server = minecraft.getSingleplayerServer();
                if (minecraft.player == null || server == null) {
                    return;
                }
                UUID id = minecraft.player.getUUID();
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(id);
                    if (player == null) {
                        return;
                    }
                    java.util.Map<String, Integer> carried = new java.util.TreeMap<>();
                    for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
                        if (!stack.isEmpty()) {
                            carried.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath(), stack.getCount(), Integer::sum);
                        }
                    }
                    Scarlet.LOG.info("Showcase: {}: carrying {}, with {} chaos energy", when, carried,
                            Math.round(Magic.energy(player, player.level().getGameTime())));
                });
            }, 2);
        }

        /**
         * Writes down in the log the items lying around the anchor.
         */
        /**
         * Starts recording where the game spends its time, until {@link #saveProfile}: for seeing what is slow.
         */
        Scene startProfile() {
            return then(minecraft -> {
                try {
                    profile = new jdk.jfr.Recording(jdk.jfr.Configuration.getConfiguration("profile"));
                    profile.start();
                } catch (Exception e) {
                    Scarlet.LOG.warn("Showcase: couldn't start a profile", e);
                }
            }, 0);
        }

        /** Writes the recording begun by {@link #startProfile} to the game's folder, and ends it. */
        Scene saveProfile(String file) {
            return then(minecraft -> {
                if (profile == null) {
                    return;
                }
                try {
                    java.nio.file.Path path = minecraft.gameDirectory.toPath().resolve(file + ".jfr").toAbsolutePath();
                    profile.dump(path);
                    Scarlet.LOG.info("Showcase: profile written to {}", path);
                } catch (Exception e) {
                    Scarlet.LOG.warn("Showcase: couldn't write the profile", e);
                }
                profile.close();
                profile = null;
            }, 0);
        }

        /**
         * Logs every creature the client draws, where it draws it and how it is posed, and where the server has each.
         */
        Scene logThrown(String when) {
            return then(minecraft -> {
                IntegratedServer server = minecraft.getSingleplayerServer();
                if (server == null || minecraft.level == null) {
                    return;
                }
                StringBuilder drawn = new StringBuilder();
                for (Entity entity : minecraft.level.entitiesForRendering()) {
                    if (entity instanceof net.minecraft.world.entity.Mob) {
                        Vec3 at = entity.position().subtract(anchor);
                        com.yashjit.scarlet.client.hex.Ejections.Pose pose = com.yashjit.scarlet.client.hex.Ejections.pose(entity, 1.0F);
                        drawn.append(String.format(java.util.Locale.ROOT, " #%d drawn at %.1f %.1f %.1f%s;", entity.getId(), at.x, at.y, at.z,
                                pose == null ? "" : String.format(java.util.Locale.ROOT, " tilted %.0f rolled %.0f lying %.2f", pose.tilt(), pose.roll(), pose.lie())));
                    }
                }
                String client = drawn.isEmpty() ? " none" : drawn.toString();
                server.execute(() -> {
                    StringBuilder held = new StringBuilder();
                    for (Entity entity : server.overworld().getAllEntities()) {
                        if (entity instanceof net.minecraft.world.entity.Mob) {
                            Vec3 at = entity.position().subtract(anchor);
                            held.append(String.format(java.util.Locale.ROOT, " #%d at %.1f %.1f %.1f;", entity.getId(), at.x, at.y, at.z));
                        }
                    }
                    Scarlet.LOG.info("Showcase: {}: client{} server{}", when, client, held.isEmpty() ? " none" : held);
                });
            }, 1);
        }

        /**
         * Logs the block measured from the anchor, and the one over it, as the server has them.
         */
        Scene logBlock(String when, int x, int y, int z) {
            return then(minecraft -> {
                IntegratedServer server = minecraft.getSingleplayerServer();
                if (server == null) {
                    return;
                }
                BlockPos pos = BlockPos.containing(anchor.add(x, y, z));
                server.execute(() -> Scarlet.LOG.info("Showcase: {}: {} under {}", when, server.overworld().getBlockState(pos),
                        server.overworld().getBlockState(pos.above())));
            }, 2);
        }

        Scene logDropped(String when) {
            return then(minecraft -> {
                IntegratedServer server = minecraft.getSingleplayerServer();
                if (server == null) {
                    return;
                }
                server.execute(() -> {
                    java.util.Map<String, Integer> lying = new java.util.TreeMap<>();
                    StringBuilder pieces = new StringBuilder();
                    for (var item : server.overworld().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                            new net.minecraft.world.phys.AABB(anchor, anchor).inflate(12.0))) {
                        String name = BuiltInRegistries.ITEM.getKey(item.getItem().getItem()).getPath();
                        lying.merge(name, item.getItem().getCount(), Integer::sum);
                        pieces.append(String.format(java.util.Locale.ROOT, " %s x%d from y %+.1f;", name, item.getItem().getCount(),
                                item.getY() - anchor.y));
                    }
                    Scarlet.LOG.info("Showcase: {}: lying about {},{}", when, lying, pieces);
                });
            }, 2);
        }

        /**
         * Writes down in the log every lot of the player's town that isn't a house, by what it is, measured from the
         * anchor.
         */
        Scene logLots(String when) {
            return then(minecraft -> {
                IntegratedServer server = minecraft.getSingleplayerServer();
                if (minecraft.player == null || server == null) {
                    return;
                }
                UUID id = minecraft.player.getUUID();
                server.execute(() -> {
                    Hex hex = HexData.of(server.overworld()).byCaster(id);
                    StringBuilder found = new StringBuilder();
                    if (hex != null && hex.town() != null) {
                        hex.town().lotsByUse().forEach((use, lots) -> {
                            found.append(' ').append(use).append(" ×").append(lots.size()).append(':');
                            for (BlockPos lot : lots) {
                                found.append(String.format(java.util.Locale.ROOT, " (%.0f %.0f %.0f)", lot.getX() - anchor.x, lot.getY() - anchor.y, lot.getZ() - anchor.z));
                            }
                            found.append(';');
                        });
                    }
                    Scarlet.LOG.info("Showcase: {}:{}", when, found);
                });
            }, 2);
        }

        /**
         * Puts a free camera over one of the lots of the player's town of a use, the {@code k}th, looking down at it
         * from the south and above, and takes a picture; none if the town has no such lot.
         */
        Scene shotLot(String use, int k, String name) {
            java.util.concurrent.atomic.AtomicReference<BlockPos> lot = new java.util.concurrent.atomic.AtomicReference<>();
            then(minecraft -> {
                IntegratedServer server = minecraft.getSingleplayerServer();
                if (minecraft.player == null || server == null) {
                    return;
                }
                UUID id = minecraft.player.getUUID();
                lot.set(null);
                server.execute(() -> {
                    Hex hex = HexData.of(server.overworld()).byCaster(id);
                    List<BlockPos> lots = hex == null || hex.town() == null ? List.of() : hex.town().lotsByUse().getOrDefault(use, List.of());
                    lot.set(k < lots.size() ? lots.get(k) : BlockPos.ZERO.below(4096));
                });
            }, 4);
            return then(minecraft -> {
                BlockPos at = lot.get();
                if (at == null || at.getY() < -2048 || minecraft.level == null) {
                    Scarlet.LOG.info("Showcase: no {} lot {} to look at", use, k);
                    return;
                }
                if (camera == null || camera.level() != minecraft.level) {
                    camera = createCamera(minecraft);
                }
                move = null;
                Vec3 target = Vec3.atBottomCenterOf(at).add(0, 1, 0);
                Vec3 eye = target.add(0, 16, 20);
                Vec3 toTarget = target.subtract(eye);
                float lookYaw = (float) Math.toDegrees(Math.atan2(-toTarget.x, toTarget.z));
                float lookPitch = (float) Math.toDegrees(-Math.atan2(toTarget.y, Math.hypot(toTarget.x, toTarget.z)));
                camera.snapTo(eye.x, eye.y - camera.getEyeHeight(), eye.z, lookYaw, lookPitch);
                camera.setYHeadRot(lookYaw);
                camera.yHeadRotO = lookYaw;
                camera.setOldPosAndRot();
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
                minecraft.setCameraEntity(camera);
            }, 3).shot(name, 20);
        }

        /**
         * Writes down in the log every mob near the anchor: what it is, whether a townsperson or woken from the spell,
         * its health, and what it is after.
         */
        Scene logMobs(String when) {
            return then(minecraft -> {
                IntegratedServer server = minecraft.getSingleplayerServer();
                if (server == null) {
                    return;
                }
                server.execute(() -> {
                    StringBuilder found = new StringBuilder();
                    int residents = 0;
                    int woken = 0;
                    for (var mob : server.overworld().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new net.minecraft.world.phys.AABB(anchor, anchor).inflate(48.0),
                            mob -> mob.is(com.yashjit.scarlet.hex.Residents.CAN_LIVE_HERE))) {
                        boolean resident = com.yashjit.scarlet.hex.Residents.isResident(mob);
                        boolean awake = com.yashjit.scarlet.hex.Residents.isAwake(mob);
                        residents += resident ? 1 : 0;
                        woken += awake ? 1 : 0;
                        var target = mob.getTarget();
                        String after = target == null ? "nothing" : target instanceof net.minecraft.world.entity.player.Player ? "the player"
                                : BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).getPath() + (com.yashjit.scarlet.hex.Residents.isResident(target) ? " (townsperson)"
                                : com.yashjit.scarlet.hex.Residents.isAwake(target) ? " (woken)" : "");
                        Vec3 at = mob.position().subtract(anchor);
                        found.append(String.format(java.util.Locale.ROOT, " %s%s%s with %.0f after %s, %.0f %.0f %.0f on %s;",
                                BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getPath(), resident ? " (townsperson)" : awake ? " (woken)" : "",
                                com.yashjit.scarlet.hex.Residents.isPaused(mob) ? " (still)" : "", mob.getHealth(), after, at.x, at.y, at.z,
                                name(server.overworld().getBlockState(mob.getOnPos()))));
                    }
                    Scarlet.LOG.info("Showcase: {}: {} townspeople, {} woken:{}", when, residents, woken, found);
                });
            }, 2);
        }

        /**
         * Writes down in the log how many steps a town has laid in its streets around the anchor, by what they are made
         * of.
         */
        Scene logSteps(String when) {
            return then(minecraft -> {
                IntegratedServer server = minecraft.getSingleplayerServer();
                if (server == null) {
                    return;
                }
                BlockPos origin = BlockPos.containing(anchor);
                server.execute(() -> {
                    ServerLevel level = server.overworld();
                    java.util.Map<String, Integer> found = new java.util.TreeMap<>();
                    for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-40, -16, -40), origin.offset(40, 24, 40))) {
                        BlockState state = level.getBlockState(pos);
                        if (state.is(Blocks.POLISHED_DEEPSLATE_STAIRS) || state.is(Blocks.POLISHED_ANDESITE_STAIRS)
                                || state.is(Blocks.BLACKSTONE_STAIRS) || state.is(Blocks.POLISHED_DIORITE_STAIRS)) {
                            found.merge(name(state), 1, Integer::sum);
                        }
                    }
                    Scarlet.LOG.info("Showcase: {}: steps in the streets {}", when, found);
                });
            }, 2);
        }

        /**
         * Notes every block around the anchor, out past where a Hex cast there builds, to measure what it leaves changed.
         */
        Scene snapshotGround() {
            return then(minecraft -> {
                IntegratedServer server = minecraft.getSingleplayerServer();
                if (server == null) {
                    return;
                }
                BlockPos origin = BlockPos.containing(anchor);
                server.execute(() -> {
                    ServerLevel level = server.overworld();
                    GROUND.clear();
                    for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-GROUND_REACH, -5, -GROUND_REACH), origin.offset(GROUND_REACH, 16, GROUND_REACH))) {
                        GROUND.put(pos.asLong(), level.getBlockState(pos));
                    }
                    Scarlet.LOG.info("Showcase: noted {} blocks around {}", GROUND.size(), origin.toShortString());
                });
            }, 2);
        }

        /**
         * Writes down in the log how many of the blocks noted are not as they were, and the commonest changes.
         */
        Scene logGround(String when) {
            return then(minecraft -> {
                IntegratedServer server = minecraft.getSingleplayerServer();
                if (server == null) {
                    return;
                }
                server.execute(() -> {
                    ServerLevel level = server.overworld();
                    java.util.Map<String, Integer> changes = new java.util.HashMap<>();
                    int changed = 0;
                    for (var entry : GROUND.entrySet()) {
                        BlockState now = level.getBlockState(BlockPos.of(entry.getKey()));
                        if (now != entry.getValue()) {
                            changed++;
                            changes.merge(name(entry.getValue()) + " -> " + name(now), 1, Integer::sum);
                        }
                    }
                    StringBuilder line = new StringBuilder();
                    changes.entrySet().stream().sorted(java.util.Map.Entry.<String, Integer>comparingByValue().reversed()).limit(14)
                            .forEach(change -> line.append("\n    ").append(change.getValue()).append(" ").append(change.getKey()));
                    Scarlet.LOG.info("Showcase: {}: {} of {} blocks not as they were, {} Hexes standing{}", when, changed, GROUND.size(),
                            HexData.of(level).all().size(), line);
                });
            }, 2);
        }

        private static String name(BlockState state) {
            return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        }

        /**
         * Writes down in the log what the player's Hex is on as this client has word of it, what the next Hex builds,
         * and what screen is open.
         */
        Scene logRemote(String when) {
            return then(minecraft -> {
                if (minecraft.player == null) {
                    return;
                }
                String screen = minecraft.gui.screen() == null ? "none" : minecraft.gui.screen().getClass().getSimpleName();
                for (HexSnapshot hex : Hexes.clientHexes()) {
                    if (hex.caster().equals(minecraft.player.getUUID())) {
                        Scarlet.LOG.info("Showcase: {}: the {}, {} and {}, episodes {}, the next Hex builds {}, {} open", when, hex.eraValue(),
                                hex.sky().time(), hex.sky().weather(), hex.episodes() ? "on" : "off",
                                Services.PLAYER_DATA.get(minecraft.player).hexBuild(), screen);
                        return;
                    }
                }
                Scarlet.LOG.info("Showcase: {}: no Hex of the player's, {} open", when, screen);
            }, 1);
        }

        /**
         * A left click on the Showrunner's remote at a spot measured from its top left corner, given as a player gives
         * it: the cursor put there and the button pressed and let go, through the mouse handler as the window's own
         * callbacks reach it. The remote stands its width and margin in from the right, centred top to bottom.
         */
        Scene clickRemote(int x, int y) {
            return clickAt(screen -> screen.width - 168 - 24 + x, screen -> Math.max(4, (screen.height - 230) / 2) + y);
        }

        /**
         * A left click on Set Dressing beside the inventory, on the slot of one of the things it offers: the panel stands
         * just right of the inventory, or left of it where the screen runs out.
         */
        Scene clickProp(int index) {
            java.util.function.ToIntFunction<Screen> left = screen -> {
                int x = (screen.width - 176) / 2 + 176 + 3;
                return x + 62 > screen.width - 2 ? (screen.width - 176) / 2 - 3 - 62 : x;
            };
            return clickAt(screen -> left.applyAsInt(screen) + 4 + index % 3 * 18 + 9, screen -> (screen.height - 166) / 2 + 12 + index / 3 * 18 + 9);
        }

        /**
         * A left click on the open screen at a spot in its own coordinates, given as a player gives it: the cursor put
         * there and the button pressed and let go, through the mouse handler as the window's own callbacks reach it.
         */
        Scene clickAt(java.util.function.ToIntFunction<Screen> x, java.util.function.ToIntFunction<Screen> y) {
            MouseButtonInfo left = new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0);
            return then(minecraft -> {
                Screen screen = minecraft.gui.screen();
                if (screen == null) {
                    return;
                }
                Window window = minecraft.getWindow();
                double guiX = x.applyAsInt(screen);
                double guiY = y.applyAsInt(screen);
                clicking = true;
                try {
                    minecraft.mouseHandler.onMove(window.handle(), guiX * window.getScreenWidth() / window.getGuiScaledWidth(),
                            guiY * window.getScreenHeight() / window.getGuiScaledHeight(), 0.0, 0.0);
                    minecraft.mouseHandler.onButton(window.handle(), left, InputConstants.PRESS);
                } finally {
                    clicking = false;
                }
            }, 2).then(minecraft -> {
                clicking = true;
                try {
                    minecraft.mouseHandler.onButton(minecraft.getWindow().handle(), left, InputConstants.RELEASE);
                } finally {
                    clicking = false;
                }
            }, 2);
        }

        /**
         * Takes down any Hex an earlier run left standing in the world.
         */
        Scene dispelHexes() {
            return then(minecraft -> {
                IntegratedServer server = minecraft.getSingleplayerServer();
                if (server != null) {
                    server.execute(() -> server.getAllLevels().forEach(Hexes::dispelAll));
                }
            }, 4);
        }

        /**
         * Writes down in the log where each townsperson near the player is, what they ride and what they are doing,
         * measured from the anchor, to read against the shots.
         */
        Scene residents(String label) {
            return then(minecraft -> {
                IntegratedServer server = minecraft.getSingleplayerServer();
                if (server == null || minecraft.player == null) {
                    return;
                }
                java.util.UUID id = minecraft.player.getUUID();
                Vec3 from = anchor;
                server.execute(() -> {
                    var player = server.getPlayerList().getPlayer(id);
                    if (player == null) {
                        return;
                    }
                    for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(40), Residents::isResident)) {
                        Vec3 at = mob.position().subtract(from);
                        Entity vehicle = mob.getVehicle();
                        String riding = vehicle == null ? "" : String.format(java.util.Locale.ROOT, " riding %s at y %.2f on %s",
                                vehicle.getType().getDescriptionId(), vehicle.getY() - from.y,
                                player.level().getBlockState(vehicle.blockPosition()).getBlock().getDescriptionId());
                        Scarlet.LOG.info("Showcase [{}]: {} at {} {} {} {}{}{}", label, mob.getType().getDescriptionId(),
                                String.format(java.util.Locale.ROOT, "%.2f", at.x), String.format(java.util.Locale.ROOT, "%.2f", at.y),
                                String.format(java.util.Locale.ROOT, "%.2f", at.z), Sitcom.doing(mob), riding,
                                mob.isBaby() ? " (baby)" : "");
                    }
                });
            }, 0);
        }

        /**
         * Takes the player well away from wherever earlier runs built, to ground nothing has touched, and sets them down
         * on it: a Hex cast by what another scene left standing would make its home of it.
         */
        Scene elsewhere() {
            return command("execute as @a at @s run tp @s ~ ~ ~400").then(minecraft -> {
            }, 60).land();
        }

        /**
         * Stops levitation and creative flight left over from an earlier run, so the player stands on the ground.
         */
        Scene land() {
            return then(minecraft -> {
                if (minecraft.player != null && Magic.state(minecraft.player).levitating()) {
                    Services.NETWORK.sendToServer(new CastPayload(true, Spell.LEVITATION.ordinal()));
                }
            }, 2).then(minecraft -> {
                if (minecraft.player != null && minecraft.player.getAbilities().flying) {
                    minecraft.player.getAbilities().flying = false;
                    minecraft.player.onUpdateAbilities();
                }
            }, 20);
        }

        /**
         * Starts creative flight, so the player stays wherever they are put next.
         */
        Scene fly() {
            return then(minecraft -> {
                if (minecraft.player != null && !minecraft.player.getAbilities().flying) {
                    minecraft.player.getAbilities().flying = true;
                    minecraft.player.onUpdateAbilities();
                }
            }, 2);
        }

        /**
         * Holds both first-person arms at full reach with a fixed swing, for calibrating the gesture.
         */
        Scene swing(float x, float y, float z) {
            return then(minecraft -> FirstPersonGestures.debugSwing = new float[] {x, y, z}, 0);
        }

        /**
         * One short press of the use button.
         */
        Scene tap() {
            return hold(true).then(minecraft -> {
            }, 3).hold(false).then(minecraft -> {
            }, 2);
        }

        /**
         * One press of a key, as the keyboard gives it to whatever screen is open.
         */
        Scene key(int key) {
            return then(minecraft -> {
                if (minecraft.gui.screen() != null) {
                    minecraft.gui.screen().keyPressed(new KeyEvent(key, 0, 0));
                }
            }, 2);
        }

        Scene jumpTap() {
            return then(minecraft -> minecraft.options.keyJump.setDown(true), 1)
                    .then(minecraft -> minecraft.options.keyJump.setDown(false), 2);
        }

        Scene walk(boolean down) {
            return then(minecraft -> minecraft.options.keyUp.setDown(down), 0);
        }

        Scene sneak(boolean down) {
            return then(minecraft -> minecraft.options.keyShift.setDown(down), 0);
        }

        Scene sprint(boolean down) {
            return then(minecraft -> minecraft.options.keySprint.setDown(down), 0);
        }

        /**
         * A press on the Showrunner's remote, as its buttons send it.
         */
        Scene remote(int action, int value) {
            return then(minecraft -> Services.NETWORK.sendToServer(ShowrunnerPayload.of(action, value)), 2);
        }

        /**
         * One click of the attack button, as the left mouse button gives it.
         */
        Scene attack() {
            return then(minecraft -> KeyMapping.click(InputConstants.Type.MOUSE.getOrCreate(InputConstants.MOUSE_BUTTON_LEFT)), 1);
        }

        /**
         * Turns the head of the mind you hold, as moving the mouse would.
         */
        Scene turnHeld(float degrees) {
            return then(minecraft -> MindControlClient.turn(degrees / 0.15F, 0.0), 2);
        }

        Scene select(Spell spell) {
            return then(minecraft -> Services.NETWORK.sendToServer(new SelectSpellPayload(spell.ordinal())), 4);
        }

        Scene logCovenDrain() {
            return serverCheck(p -> {
                var survivors=p.level().getEntitiesOfClass(com.yashjit.scarlet.entity.WanderingWitch.class,p.getBoundingBox().inflate(40));
                Scarlet.LOG.info("Coven drain active={} hand={} victims={}",Magic.state(p).channeling(Spell.SIPHON),p.getMainHandItem(),
                        survivors.stream().map(w -> w.getHealth()+" HP / "+w.distanceTo(p)+" blocks / reserve "+((com.yashjit.scarlet.magic.AgathaMagic.InnateMagic)(Object)w).scarlet$remainingMagic()).toList());
            });
        }

        Scene wardShot(boolean potion, boolean outgoing) {
            net.minecraft.world.entity.projectile.Projectile[] shot = new net.minecraft.world.entity.projectile.Projectile[1];
            return serverCheck(p -> {
                var witch = p.level().getEntitiesOfClass(net.minecraft.world.entity.monster.Witch.class, p.getBoundingBox().inflate(16),
                        w -> w.entityTags().contains("agatha_ward_test")).getFirst();
                var source = outgoing ? p : witch;
                var projectile = potion ? net.minecraft.world.entity.EntityTypes.SPLASH_POTION.create(p.level(), net.minecraft.world.entity.EntitySpawnReason.TRIGGERED)
                        : new com.yashjit.scarlet.entity.ChaosBolt(com.yashjit.scarlet.registry.ScarletEntities.CHAOS_BOLT.get(), p.level());
                projectile.setOwner(source);
                projectile.setPos(source.getEyePosition().add(0,0,outgoing ? 0.7 : -0.7));
                projectile.setDeltaMovement(0,0,outgoing ? 1.1 : -1.1);
                shot[0] = projectile;
                p.level().addFreshEntity(projectile);
            }).then(mc -> {},3).shot(potion ? "agatha_ward_potion" : outgoing ? "agatha_ward_outgoing" : "agatha_ward_impact",1)
                    .serverCheck(p -> Scarlet.LOG.info("Agatha ward potion={} outgoing={} removed={} distance={} playerHP={}",
                            potion,outgoing,shot[0].isRemoved(),shot[0].distanceTo(p),p.getHealth()));
        }

        Scene logAgathaTarget(String stage) {
            return serverCheck(p -> {
                var witches = p.level().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                        p.getBoundingBox().inflate(20), e -> e.entityTags().contains("agatha_test") && e.isAlive());
                Scarlet.LOG.info("Agatha {}: targets={} targetHP={} channel={} playerHP={}", stage, witches.size(),
                        witches.isEmpty() ? 0 : witches.getFirst().getHealth(), Magic.state(p).channeling(Spell.SIPHON), p.getHealth());
                if (stage.equals("ready")) Scarlet.LOG.info("Agatha prepared {} check={} mainHand={} position={} look={}",
                        Magic.state(p).selectedSpell(), Magic.check(p, Spell.SIPHON, p.level().getGameTime()),
                        p.getMainHandItem(), p.position(), p.getLookAngle());
            });
        }

        Scene serverCheck(java.util.function.Consumer<ServerPlayer> check) {
            return then(mc -> {
                var server = mc.getSingleplayerServer();
                var id = mc.player.getUUID();
                if (server != null) server.executeBlocking(() -> {
                    var player = server.getPlayerList().getPlayer(id);
                    if (player != null) check.accept(player);
                });
            }, 3);
        }

        Scene wheel(boolean down) {
            return then(minecraft -> ScarletKeyMappings.SPELL_WHEEL.setDown(down), 2);
        }

        /**
         * Moves the wheel's cursor to an offset from its center, in GUI pixels.
         */
        Scene wheelCursor(float x, float y) {
            return then(minecraft -> SpellWheel.debugCursor(x, y), 0);
        }

        Scene transparency(boolean improved) {
            return then(minecraft -> {
                if (savedImprovedTransparency == null) {
                    savedImprovedTransparency = minecraft.options.improvedTransparency().get();
                }
                minecraft.options.improvedTransparency().set(improved);
            }, 10);
        }

        Scene restoreTransparency() {
            return then(minecraft -> {
                if (savedImprovedTransparency != null) {
                    minecraft.options.improvedTransparency().set(savedImprovedTransparency);
                    savedImprovedTransparency = null;
                }
            }, 2);
        }

        Scene inventory() {
            return then(minecraft -> {
                if (minecraft.player != null) {
                    minecraft.gui.setScreen(new InventoryScreen(minecraft.player));
                }
            }, 0);
        }

        Scene shot(String name, int delay) {
            then(minecraft -> {
            }, delay);
            return then(minecraft -> Screenshot.grab(minecraft.gameDirectory, "scarlet_" + name + ".png",
                    minecraft.gameRenderer.mainRenderTarget(), 1,
                    message -> Scarlet.LOG.info("Showcase: {}", message.getString())), 2);
        }
    }
}
