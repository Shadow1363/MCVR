package dev.couchcraft.context;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import net.minecraft.SharedConstants;
import dev.couchcraft.net.OnlineGuest;
import dev.couchcraft.input.PadMath;
import net.minecraft.server.Bootstrap;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.flag.FeatureFlags;
import dev.couchcraft.mixin.access.CreativeScreenAccess;

public class CreativeSmoke implements PreLaunchEntrypoint {
    private static void floodedArena(ClassLoader loader) throws Exception {
        var server = Class.forName("net.minecraft.server.level.ServerLevel", false, loader);
        var liquid = Class.forName("net.minecraft.world.level.block.LiquidBlock", false, loader);
        if (!LavaFront.Access.class.isAssignableFrom(server)
            || java.util.Arrays.stream(server.getDeclaredMethods()).noneMatch(m -> m.getName().contains("stopRefill"))
            || java.util.Arrays.stream(liquid.getDeclaredMethods()).noneMatch(m -> m.getName().contains("keepLava")))
            throw new AssertionError("Missing Lava Rises hooks");
        var front = new LavaFront();
        var pos = new net.minecraft.core.BlockPos.MutableBlockPos();
        int water = 0, contact = 0;
        for (int y = 44; y <= 62; y++) {
            front.configure(2, 0, 20, 1, y - 1, -302, 595, 12);
            for (int x = -80; x <= 80; x++) for (int z = -80; z <= 80; z++) {
                for (int dy = 0; dy < 4; dy++) {
                    pos.set(x - 302, y + dy, z + 595);
                    if (front.skipTick(pos, true)) water++;
                    if (dy == 0 && front.skipContact(pos)) contact++;
                }
            }
            if (front.skipTick(pos.set(-302, y + 5, 595), true)
                    || front.skipContact(pos.set(-302, y + 2, 595))
                    || front.skipTick(pos.set(-383, y, 595), false)
                    || front.skipContact(pos.set(-302, y, 676))) throw new AssertionError("Arena bounds");
        }
        if (water != 19 * 161 * 161 * 4 || contact != 19 * 161 * 161) throw new AssertionError("Missed flood");
        for (int[] other : new int[][]{{-1,0,20,1},{3,0,20,1},{2,1,20,1},{2,0,15,1},{2,0,20,0}}) {
            front.configure(other[0], other[1], other[2], other[3], 50, 0, 0, 3);
            if (front.skipTick(pos.set(0,51,0), true) || front.skipContact(pos)) throw new AssertionError("Other mode");
        }
        System.out.println("PASS flooded arena model water=" + water + " contacts=" + contact);
    }
    private static void matchChecks(ClassLoader loader) throws Exception {
        var server = Class.forName("net.minecraft.client.server.IntegratedServer", false, loader);
        if (java.util.Arrays.stream(server.getDeclaredMethods()).noneMatch(m -> m.getName().contains("checkRound")))
            throw new AssertionError("Missing match return hook");
        var round = new MatchReturn();
        if (round.advance(3,true,1) || round.advance(3,true,7000)
            || round.advance(2,false,8000) || round.advance(3,true,9000)
            || round.advance(3,true,13999) || !round.advance(3,true,14000)
            || round.advance(3,true,24000)) throw new AssertionError("Match return timing");
        var game = java.nio.file.Files.createTempDirectory("mcvr-test-round").toRealPath();
        try {
            var storage = net.minecraft.world.level.storage.LevelStorageSource.createDefault(game.resolve("saves"));
            String id = "MCVR-" + java.util.UUID.randomUUID();
            var save = java.nio.file.Files.createDirectories(storage.getLevelPath(id));
            var token = java.util.UUID.randomUUID().toString();
            var permit = game.resolve(".temporary-" + id);
            java.nio.file.Files.writeString(save.resolve(".mcvr-round"), token);
            if (MatchReturn.removeTemporary(storage,save)) throw new AssertionError("Deleted an import");
            java.nio.file.Files.writeString(permit, java.util.UUID.randomUUID().toString());
            if (MatchReturn.removeTemporary(storage,save)) throw new AssertionError("Mismatched token");
            java.nio.file.Files.writeString(permit, token);
            if (!MatchReturn.removeTemporary(storage,save) || java.nio.file.Files.exists(save)
                || java.nio.file.Files.exists(permit)) throw new AssertionError("Temporary save not removed");
            System.out.println("PASS victory return, retained imports and temporary cleanup");
        } finally {
            try (var paths=java.nio.file.Files.walk(game)) {
                for (var path:paths.sorted(java.util.Comparator.reverseOrder()).toList()) java.nio.file.Files.deleteIfExists(path);
            }
        }
    }
    public void onPreLaunch() {
        try {
            SharedConstants.tryDetectVersion();
            Bootstrap.bootStrap();
            var loader = CreativeSmoke.class.getClassLoader();
            Class.forName("net.minecraft.client.Minecraft",false,loader);
            var commandListener = Class.forName("net.minecraft.server.network.ServerGamePacketListenerImpl", false, loader);
            if (java.util.Arrays.stream(commandListener.getDeclaredMethods()).noneMatch(m -> m.getName().contains("mcvr$allowCommand")))
                throw new AssertionError("Missing minigame command guard");
            var commandOwner = java.util.UUID.randomUUID();
            for (String line : java.util.List.of("help", "msg Alex hi", "kill @s", "function test:start")) {
                if (MinigameCommands.denial(commandOwner, java.util.UUID.fromString(commandOwner.toString()), line) != null
                    || MinigameCommands.denial(commandOwner, java.util.UUID.randomUUID(), line) == null
                    || MinigameCommands.denial(null, commandOwner, line) == null) throw new AssertionError(line);
            }
            for (String line : java.util.List.of("/kill all", "kill @a", "minecraft:kill @e", " kill  @a[team=red] "))
                if (MinigameCommands.denial(commandOwner, commandOwner, line) == null) throw new AssertionError(line);
            System.out.println("PASS minigame host commands and mass kill guard");
            var mc = Class.forName("net.minecraft.client.Minecraft",false,loader);
            if (java.util.Arrays.stream(mc.getDeclaredMethods()).noneMatch(m -> m.getName().contains("mcvr$watchLan")))
                throw new AssertionError("Missing LAN mixin");
            Class.forName("gg.playit.PlayitAgent",false,loader);
            var life = new dev.mcvr.lan.LanLifetime();
            var events = new java.util.ArrayList<Integer>();
            java.util.function.IntFunction<Runnable> start = port -> {
                events.add(port);
                return () -> events.add(-port);
            };
            life.update(mc, -1, start);
            life.update(mc, 1234, start);
            life.update(mc, 1234, start);
            life.update(mc, 5678, start);
            life.update(loader, 5678, start);
            life.update(null, -1, start);
            life.close();
            if (!events.equals(java.util.List.of(1234,-1234,5678,-5678,5678,-5678))) throw new AssertionError(events);
            System.out.println("PASS LAN lifecycle and mixin");
            var host = Class.forName("net.minecraft.client.server.IntegratedServer", false, loader);
            var options = Class.forName("net.minecraft.client.gui.screens.WorldOptionsScreen", false, loader);
            var lanListener = Class.forName("net.minecraft.server.network.ServerConnectionListener", false, loader);
            if (java.util.Arrays.stream(host.getDeclaredMethods()).noneMatch(m -> m.getName().contains("mcvr$bindLan"))
                || java.util.Arrays.stream(options.getDeclaredMethods()).noneMatch(m -> m.getName().contains("mcvr$publishedPort"))
                || java.util.Arrays.stream(lanListener.getDeclaredMethods()).noneMatch(m -> m.getName().contains("mcvr$listeners")))
                throw new AssertionError("Missing LAN port hooks");
            if (dev.mcvr.lan.LanBinding.start(25565, n -> n) != 25565) throw new AssertionError();
            try (var socket = java.nio.channels.ServerSocketChannel.open()) {
                int actual = dev.mcvr.lan.LanBinding.start(54321, n -> {
                    if (n == 54321) throw new java.net.BindException("Permission denied");
                    if (n != 0) throw new AssertionError();
                    socket.bind(new java.net.InetSocketAddress("127.0.0.1", n));
                    return socket.socket().getLocalPort();
                });
                if (actual <= 0 || actual != socket.socket().getLocalPort()) throw new AssertionError();
                try (var local = new java.net.Socket("127.0.0.1", actual); var accepted = socket.accept()) {
                    if (!accepted.isConnected()) throw new AssertionError();
                }
            }
            int[] retries = {0};
            try {
                dev.mcvr.lan.LanBinding.start(54321, n -> { retries[0]++; throw new java.net.BindException(); });
                throw new AssertionError();
            } catch (java.net.BindException expected) {
                if (retries[0] != 2) throw new AssertionError();
            }
            System.out.println("PASS LAN port fallback and loopback");
            matchChecks(loader);
            floodedArena(loader);
            if (Boolean.getBoolean("mcvr.floodTest")) FloodSmoke.run();
            var title = Class.forName("net.minecraft.client.gui.screens.TitleScreen", false, loader);
            if (java.util.Arrays.stream(title.getDeclaredMethods()).noneMatch(m -> m.getName().contains("mcvr$minigames")))
                throw new AssertionError("Missing Minigames button");
            Class.forName("dev.couchcraft.gui.MinigamesScreen", false, loader);
            var optionsType = Class.forName("net.minecraft.client.Options", false, loader);
            if (java.util.Arrays.stream(optionsType.getDeclaredMethods()).noneMatch(m -> m.getName().contains("mcvr$limitDistance")))
                throw new AssertionError("Missing Manhunt distance hook");
            var pause = Class.forName("net.minecraft.client.gui.screens.PauseScreen", false, loader);
            if (java.util.Arrays.stream(pause.getDeclaredMethods()).noneMatch(m -> m.getName().contains("mcvr$settings")))
                throw new AssertionError("Missing lobby settings button");
            if (!Class.forName("dev.couchcraft.context.MinigameCatalog$Access", false, loader)
                .isAssignableFrom(Class.forName("net.minecraft.client.server.IntegratedServer", false, loader)))
                throw new AssertionError("Missing lobby access");
            System.out.println("PASS Minigames title mixin, pause menu and lobby access");
            var border = Class.forName("net.minecraft.client.renderer.WorldBorderRenderer", false, loader);
            if (java.util.Arrays.stream(border.getDeclaredMethods()).noneMatch(m -> m.getName().contains("shareForcefield")))
                throw new AssertionError("Missing guest border redirect");
            if (PlayerContext.buildingGuestRenderer()) throw new AssertionError("Guest construction leaked");
            System.out.println("PASS shared forcefield texture mixin");
            var screen = Class.forName("net.minecraft.client.gui.screens.ConnectScreen",false,loader);
            if (!dev.couchcraft.mixin.access.ConnectScreenAccessor.class.isAssignableFrom(screen))
                throw new AssertionError("Missing transfer connection accessor");
            System.out.println("PASS transfer screen accessor");
            Class.forName("net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl",false,loader);
            Class.forName("net.minecraft.client.multiplayer.ClientPacketListener", false, loader);
            if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("voicechat")) {
                for (String pair : java.util.List.of("voice.client.ClientManager:keepPrimaryVoice",
                        "voice.client.camera.CameraTracker:primaryListener",
                        "voice.client.RenderEvents:primaryVoiceHud",
                        "voice.client.KeyEvents:primaryVoiceKeys",
                        "voice.client.PTTKeyHandler:primaryTalk",
                        "voice.client.microphone.ALMicrophone:originalInput",
                        "voice.client.microphone.ALMicrophone:observeInput",
                        "voice.client.AudioChannel:voiceLevel",
                        "voice.client.AudioChannel:voicePlayer",
                        "gui.widgets.MicTestButton$VoiceThread:localMonitor",
                        "gui.widgets.MicTestButton$VoiceThread:monitorLevel",
                        "voice.client.MicThread:voiceResult",
                        "net.ClientServerChannel:primaryVoicePackets")) {
                    var parts = pair.split(":");
                    var type = Class.forName("de.maxhenkel.voicechat." + parts[0], false, loader);
                    if (java.util.Arrays.stream(type.getDeclaredMethods()).noneMatch(m -> m.getName().contains(parts[1])))
                        throw new AssertionError("Missing voice hook " + parts[1]);
                }
                System.out.println("PASS shared voice manager and packet hooks");
            }
            if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("vitrail")) {
                var defines = Class.forName("dev.vitrail.render.PackDefines", false, loader);
                if (java.util.Arrays.stream(defines.getDeclaredMethods()).noneMatch(m -> m.getName().contains("shaderRegistryStamp")))
                    throw new AssertionError("Missing Vitrail registry stamp redirect");
                for (String pair : java.util.List.of("PackValues:playerFrame", "FrameState:oldHandLight",
                        "ShadowAmortisation:shadowInterval", "TemporalAccumulation:temporalHistory")) {
                    var parts = pair.split(":");
                    var target = Class.forName("dev.vitrail.render." + parts[0], false, loader);
                    if (java.util.Arrays.stream(target.getDeclaredMethods()).noneMatch(m -> m.getName().contains(parts[1])))
                        throw new AssertionError("Missing Vitrail integration " + pair);
                }
                verifyShaderViews(loader);
                System.out.println("PASS Vitrail per-player frame and shadow hooks");
                Object registry = new Object();
                if (PlayerContext.shaderRegistryKey(registry) != registry) throw new AssertionError("Solo registry changed");
                System.out.println("PASS Vitrail registry stamp redirect");
            }
            if (Boolean.getBoolean("mcvr.test.sodium")) {
                // World entry loads this class even when shader packs are off.
                Class.forName("net.caffeinemc.mods.sodium.client.render.chunk.ShaderChunkRenderer", false, loader);
                var extension = Class.forName("net.caffeinemc.mods.sodium.client.world.LevelRendererExtension", false, loader);
                if (!extension.isAssignableFrom(net.minecraft.client.renderer.LevelRenderer.class))
                    throw new AssertionError("Sodium level renderer mixin missing");
                Class.forName("net.minecraft.client.renderer.GameRenderer", false, loader);
                System.out.println("PASS Sodium level renderer hybrid=" + Hybrid.ENABLED);
            }
            if (Hybrid.ENABLED) {
                if (!net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("vivecraft"))
                    throw new AssertionError("missing Vivecraft");
                for (String name : java.util.List.of("renderer.GameRenderer", "renderer.LevelRenderer", "gui.Gui",
                        "player.LocalPlayer", "player.KeyboardInput", "MouseHandler", "KeyboardHandler"))
                    Class.forName("net.minecraft.client." + name, false, loader);
                Class.forName("com.mojang.blaze3d.platform.Window", false, loader);
                Hybrid.initialize();
                var bridge = Class.forName("org.vivecraft.client_vr.provider.psvr2.HybridTV");
                var state = Class.forName("org.vivecraft.client_vr.VRState");
                var running = state.getField("VR_RUNNING");
                // Exercise the actual Vivecraft bridge while VR is off. Nonsequential
                // guest controllers must keep their console seats on the TV.
                if (Hybrid.refresh() || Hybrid.usingHeadset() || Couch.guestSlot(2) != 1
                    || Couch.guestSlot(4) != 3) throw new AssertionError("Vivecraft blocked TV seats");
                var source = Hybrid.class.getDeclaredField("running");
                source.setAccessible(true);
                var originalSource = source.get(null);
                var signal = new java.util.concurrent.atomic.AtomicBoolean(true);
                source.set(null, (java.util.function.BooleanSupplier) signal::get);
                try {
                    if (!Hybrid.refresh() || !Hybrid.usingHeadset() || Hybrid.refresh()
                        || Couch.guestSlot(4) != 1) throw new AssertionError("headset assignment");
                    signal.set(false);
                    if (!Hybrid.refresh() || Hybrid.usingHeadset() || Hybrid.refresh()
                        || Couch.guestSlot(4) != 3) throw new AssertionError("return to TV");
                } finally {
                    source.set(null, originalSource);
                }
                System.out.println("PASS Vivecraft loaded, TV seats and headset transitions");
                running.setBoolean(null, true);
                for (int guests : new int[]{1, 2, 3, 2, 1}) {
                    var views = Layouts.compute(guests, 1920, 1080, Layouts.TwoPlayer.SIDE_BY_SIDE);
                    for (int i = 0; i < guests; i++) {
                        Hybrid.select(true);
                        if (running.getBoolean(null)) throw new AssertionError("guest inherited VR");
                        var view = views.get(i);
                        var frame = VirtualWindow.Frame.of(view, 1, 1, 2);
                        if (frame.framebufferWidth() != view.width() || frame.framebufferHeight() != view.height())
                            throw new AssertionError("bad TV frame");
                        Hybrid.select(false);
                        if (!running.getBoolean(null)) throw new AssertionError("VR lost between guests");
                    }
                }
                System.out.println("PASS hybrid one to three TV windows and back");
                Hybrid.select(true);
                if (running.getBoolean(null) || !Boolean.TRUE.equals(bridge.getMethod("guest").invoke(null)))
                    throw new AssertionError("guest still in VR");
                Hybrid.select(false);
                if (!running.getBoolean(null) || Boolean.TRUE.equals(bridge.getMethod("guest").invoke(null)))
                    throw new AssertionError("headset state lost");
                running.setBoolean(null, false);
                System.out.println("PASS hybrid renderer mixins and headset state restoration");
            }
            if (PadMath.direction(0.05f,0f)!=0 || PadMath.direction(0.3f,1f)!=0
                    || PadMath.direction(-0.7f,0.7f)!=-1 || PadMath.direction(1f,0.7f)!=1
                    || !PadMath.crouch(false,true,true,true) || !PadMath.crouch(true,true,false,false)
                    || PadMath.crouch(true,true,true,true) || PadMath.crouch(true,false,false,false)
                    || !PadMath.crouch(false,false,false,true)) throw new AssertionError("pad movement");
            System.out.println("PASS remote stick directions, crouch toggle and hold");
            var delay = new JoinDelay();
            long now = 0;
            if (delay.update(now, false, false) != -1 || delay.update(now, true, false) != 10)
                throw new AssertionError("hold while loading");
            if (delay.update(now += 20_000_000_000L, true, false) != 10)
                throw new AssertionError("long frame bypassed grace period");
            delay.update(now, true, true);
            delay.update(now += 30_000_000_000L, true, false);
            for (int i=0; i<38; i++) delay.update(now += 250_000_000L, true, false);
            if (delay.ready() || delay.update(now += 250_000_000L, true, false) != 0)
                throw new AssertionError("ten active seconds");
            delay.reset();
            if (delay.ready() || delay.update(now,true,false)!=10) throw new AssertionError("guest reset");
            System.out.println("PASS local join delay, loading, pause, freeze and guest reset");
            var joins = new Couch.JoinQueue<String>();
            if (joins.offer(0,"host") || joins.offer(4,"invalid")
                    || !joins.offer(3,"four") || !joins.offer(1,"two") || !joins.offer(2,"three")
                    || joins.offer(3,"replacement") || !joins.contains(3)
                    || !"four".equals(joins.next()) || !joins.offer(3,"retry")
                    || !"two".equals(joins.next()) || !"three".equals(joins.next())
                    || !"retry".equals(joins.next()) || joins.next()!=null) throw new AssertionError("guest queue");
            joins.offer(1,"pending");
            joins.clear();
            if (joins.next()!=null || joins.contains(1)) throw new AssertionError("host disconnect");
            for (int seat=1; seat<=3; seat++)
                if (!OnlineGuest.key(seat).equals("mcvr.online.guest."+seat)) throw new AssertionError("seat mapping");
            System.out.println("PASS out-of-order joins, duplicate press, retry and queued join cancellation");
            dev.couchcraft.input.PadSmoke.check();
            if (!dev.couchcraft.mixin.access.ChatAccess.class.isAssignableFrom(net.minecraft.client.gui.screens.ChatScreen.class)
                    || !dev.couchcraft.mixin.access.ContainerAccess.class.isAssignableFrom(net.minecraft.client.gui.screens.inventory.InventoryScreen.class))
                throw new AssertionError("chat and container access");
            String hash = "a".repeat(40);
            if (!dev.couchcraft.net.GuestPacks.matches(hash,hash,true,false)
                    || dev.couchcraft.net.GuestPacks.matches("", "", true, false)
                    || dev.couchcraft.net.GuestPacks.matches(hash,hash,false,false)
                    || dev.couchcraft.net.GuestPacks.matches(hash,hash,true,true)
                    || dev.couchcraft.net.GuestPacks.matches(hash,"b".repeat(40),true,false))
                throw new AssertionError("guest pack check");
            System.out.println("PASS chat and inventory mixins, shared pack identity and activation");
            var listener = Class.forName("net.minecraft.client.multiplayer.ClientHandshakePacketListenerImpl",false,loader);
            if (!OnlineGuest.Login.class.isAssignableFrom(listener)) throw new AssertionError("missing guest login binding");
            var p1 = java.util.UUID.randomUUID();
            var p2 = java.util.UUID.randomUUID();
            if (!OnlineGuest.allowed(true,false,false,p1,p2,p2)
                    || OnlineGuest.allowed(false,false,false,p1,p2,p2)
                    || OnlineGuest.allowed(true,true,false,p1,p2,p2)
                    || OnlineGuest.allowed(true,false,true,p1,p2,p2)
                    || OnlineGuest.allowed(true,false,false,p1,p1,p1)
                    || OnlineGuest.allowed(true,false,false,p1,p2,p1)) throw new AssertionError("online gate");
            System.out.println("PASS guest login mixins, multiplayer permissions and account isolation checks");
            var lookup = VanillaRegistries.createWorldLookup();
            // No world data packs in the headless harness. Use empty tags and omit
            // the optional instrument registry, which needs the bound goat horn tag.
            var bind = net.minecraft.core.Holder.Reference.class.getDeclaredMethod("bindTags",java.util.Collection.class);
            bind.setAccessible(true);
            for(var r : lookup.listRegistries().toList()) for(var item : r.listElements().toList()) bind.invoke(item,java.util.List.of());
            for (var pending : net.minecraft.core.registries.BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(lookup)) pending.apply();
            InventoryChecks.run();
            BedChecks.run();
            var arenaBorder = new net.minecraft.world.level.border.WorldBorder();
            arenaBorder.setCenter(268.5,12.5);
            arenaBorder.setSize(33);
            var safe = new net.minecraft.world.phys.Vec3(268.5,26,12.5);
            var hit = new net.minecraft.world.phys.BlockHitResult(safe,net.minecraft.core.Direction.UP,net.minecraft.core.BlockPos.containing(safe),false);
            assert !ArenaPearls.blocked(arenaBorder,hit,safe,0.3);
            assert ArenaPearls.blocked(arenaBorder,hit.hitBorder(),safe,0.3);
            assert ArenaPearls.blocked(arenaBorder,hit,safe.add(16.25,0,0),0.3);
            assert ArenaPearls.blocked(arenaBorder,hit,safe.add(0,0,-17),0.3);
            arenaBorder.setSize(153);
            assert !ArenaPearls.blocked(arenaBorder,hit,safe.add(16.25,0,0),0.3);
            System.out.println("PASS arena pearl border and normal impact checks");
            if (!SkyWarsCombat.Ally.class.isAssignableFrom(net.minecraft.world.entity.Mob.class))
                throw new AssertionError("Missing summon owner");
            for (var entry : java.util.Map.of(
                net.minecraft.world.entity.projectile.Projectile.class,"mcvr$arenaPearl",
                net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball.class,"mcvr$hit",
                net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEgg.class,"mcvr$hit",
                net.minecraft.world.entity.Entity.class,"mcvr$protectOwner",
                net.minecraft.server.level.ServerLevel.class,"mcvr$spawn",
                net.minecraft.world.entity.Mob.class,"mcvr$seek").entrySet()) {
                if (java.util.Arrays.stream(entry.getKey().getDeclaredMethods()).noneMatch(m -> m.getName().contains(entry.getValue())))
                    throw new AssertionError(entry.getValue());
            }
            System.out.println("PASS SkyWars owner, AI, explosion, snowball and egg mixins");
            var states = new CreativeState[4];
            var providers = new HolderLookup.Provider[4];
            var grids = new java.util.HashSet<>();
            var items = new Object[4];
            for (int i=0; i<4; i++) {
                var state = states[i] = new CreativeState();
                providers[i] = HolderLookup.Provider.create(lookup.listRegistries().filter(r -> !r.key().equals(net.minecraft.core.registries.Registries.INSTRUMENT)));
                state.load();
                if (!grids.add(CreativeScreenAccess.couchcraft$grid())) throw new AssertionError("grid");
                if (!CreativeModeTabs.tryRebuildTabContents(FeatureFlags.DEFAULT_FLAGS,i%2==0,providers[i])) throw new AssertionError("initial");
                if(i%2==0) CreativeScreenAccess.couchcraft$select(CreativeModeTabs.searchTab());
                items[i] = CreativeModeTabs.searchTab().getDisplayItems();
                state.save();
            }
            for (int i=0;i<400;i++) {
                int slot = i%4;
                states[slot].load();
                if (CreativeModeTabs.tryRebuildTabContents(FeatureFlags.DEFAULT_FLAGS,slot%2==0,providers[slot])) throw new AssertionError("rebuild");
                if (items[slot]!=CreativeModeTabs.searchTab().getDisplayItems()) throw new AssertionError("items");
                if ((CreativeScreenAccess.couchcraft$selected()==CreativeModeTabs.searchTab())!=(slot%2==0)) throw new AssertionError("selected");
                states[slot].save();
            }
            if (!CreativeModeTabs.tryRebuildTabContents(FeatureFlags.DEFAULT_FLAGS,true,providers[3])) throw new AssertionError("permission change");
            if (!CreativeModeTabs.tryRebuildTabContents(FeatureFlags.DEFAULT_FLAGS,true,providers[0])) throw new AssertionError("registry change");
            System.out.println("PASS four creative grids and 400 switches with zero redundant rebuilds, permission change rebuilt");
            System.exit(0);
        } catch(Throwable t) {t.printStackTrace(); System.exit(1);}
    }

    @SuppressWarnings("unchecked")
    private static void verifyShaderViews(ClassLoader loader) throws Exception {
        var values = Class.forName("dev.vitrail.render.PackValues", true, loader);
        var create = values.getDeclaredConstructor();
        create.setAccessible(true);
        Object pack = create.newInstance();
        var world = values.getMethod("world");
        Object main = world.invoke(pack);
        var active = Couch.class.getDeclaredField("current");
        var seats = Couch.class.getDeclaredField("CONTEXTS");
        active.setAccessible(true);
        seats.setAccessible(true);
        var players = (java.util.List<PlayerContext>) seats.get(null);
        if (!players.isEmpty() || active.get(null) != null) throw new AssertionError("Expected pre-launch");
        var ctor = PlayerContext.class.getDeclaredConstructors()[0];
        ctor.setAccessible(true);
        try {
            for (int i=0;i<3;i++) players.add((PlayerContext)ctor.newInstance(i,"Seat"+i,
                java.util.UUID.randomUUID(),null,null,null,null,null,null));
            var history = new Object[]{main,null,null};
            for (int i=0;i<600;i++) {
                int seat=i%3;
                active.set(null,players.get(seat));
                Object state=world.invoke(pack);
                if (history[seat]==null) history[seat]=state;
                if (state!=history[seat]) throw new AssertionError("Camera history lost");
            }
            if (history[0]==history[1] || history[0]==history[2] || history[1]==history[2])
                throw new AssertionError("Shared camera history");
            var shadows=Class.forName("dev.vitrail.render.ShadowAmortisation",true,loader);
            if (!Integer.valueOf(0).equals(shadows.getMethod("frames").invoke(null)))
                throw new AssertionError("Shared shadow reuse enabled");
            var temporal=Class.forName("dev.vitrail.render.TemporalAccumulation",true,loader);
            var wanted=temporal.getDeclaredMethod("wanted");
            wanted.setAccessible(true);
            if (!Boolean.FALSE.equals(wanted.invoke(null))) throw new AssertionError("Shared history enabled");
            values.getMethod("leaveWorld").invoke(pack);
            if (world.invoke(pack)==history[2]) throw new AssertionError("Stale guest history");
        } finally {
            active.set(null,null);
            players.clear();
        }
        if (world.invoke(pack)!=main) throw new AssertionError("Primary state lost");
    }
}
