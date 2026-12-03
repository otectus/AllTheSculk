package com.otectus.allthesculk.test;

import com.otectus.allthesculk.AllTheSculk;
import com.otectus.allthesculk.Upstream;
import com.otectus.allthesculk.portal.DonorDimensions;
import com.otectus.allthesculk.portal.OthersidePortals;
import com.otectus.allthesculk.portal.PortalKey;
import com.otectus.allthesculk.portal.PortalLinks;
import net.minecraft.BlockUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.Direction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.UUID;

import static com.otectus.allthesculk.test.TestSupport.*;

/**
 * The single-entrance contract: ignition through the real server interaction path, refusal of the other igniters,
 * removed donor dimensions and their old portals, linked returns for two players from two nearby cities, unsafe destinations and escape.
 */
@GameTestHolder(AllTheSculk.MOD_ID)
@PrefixGameTestTemplate(false)
public class PortalGameTests {
    private static final BlockPos A = new BlockPos(4, 2, 4);
    private static final BlockPos B = new BlockPos(16, 2, 4);

    @GameTest(template = "platform")
    public static void keyLightsFrameOnceAndIsReusable(GameTestHelper h) {
        frame(h, A);
        ServerPlayer p = player(h, "KeyMain", A.offset(0, 0, 2));
        p.setItemInHand(InteractionHand.MAIN_HAND, stack(Upstream.DEPTHS_KEY.toString(), 1));
        useOnFrame(h, p, A, InteractionHand.MAIN_HAND);
        for (int x = 0; x < 2; x++) for (int y = 0; y < 3; y++) {
            h.assertTrue(isOthersidePortal(h, A.offset(x, y, 0)), "portal at " + A.offset(x, y, 0));
        }
        ItemStack key = p.getMainHandItem();
        h.assertTrue(Upstream.is(key, Upstream.DEPTHS_KEY) && key.getCount() == 1 && key.getDamageValue() == 0,
                "key kept, undamaged: " + key + " dmg " + key.getDamageValue());
        // A second click on an open frame changes nothing.
        useOnFrame(h, p, A, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getMainHandItem().getCount() == 1 && p.getMainHandItem().getDamageValue() == 0, "second click keeps key");
        remove(p);
        h.succeed();
    }

    @GameTest(template = "platform")
    public static void keyWorksFromOffHand(GameTestHelper h) {
        frame(h, A);
        ServerPlayer p = player(h, "KeyOff", A.offset(0, 0, 2));
        p.setItemInHand(InteractionHand.OFF_HAND, stack(Upstream.DEPTHS_KEY.toString(), 1));
        useOnFrame(h, p, A, InteractionHand.OFF_HAND);
        h.assertTrue(isOthersidePortal(h, A), "off-hand key lights the frame");
        h.assertTrue(Upstream.is(p.getOffhandItem(), Upstream.DEPTHS_KEY), "off-hand key kept");
        remove(p);
        h.succeed();
    }

    @GameTest(template = "platform")
    public static void obstructedOrIncompleteFrameStaysUnlit(GameTestHelper h) {
        frame(h, A);
        h.setBlock(A.offset(1, 2, 0), Blocks.DIRT);
        frame(h, B);
        h.setBlock(B.offset(2, 1, 0), Blocks.AIR); // gap in the right column
        ServerPlayer p = player(h, "KeyBad", A.offset(0, 0, 2));
        p.setItemInHand(InteractionHand.MAIN_HAND, stack(Upstream.DEPTHS_KEY.toString(), 1));
        useOnFrame(h, p, A, InteractionHand.MAIN_HAND);
        useOnFrame(h, p, B, InteractionHand.MAIN_HAND);
        h.assertTrue(!isOthersidePortal(h, A) && !isOthersidePortal(h, B), "no portal in an obstructed or broken frame");
        h.assertTrue(p.getMainHandItem().getCount() == 1, "key kept after failures");
        remove(p);
        h.succeed();
    }

    @GameTest(template = "platform")
    public static void heartAndArdaIgniterDoNotOpenPortals(GameTestHelper h) {
        frame(h, A);
        frame(h, B);
        ServerPlayer p = player(h, "Igniters", A.offset(0, 0, 2));
        p.setItemInHand(InteractionHand.MAIN_HAND, stack(Upstream.HEART_OF_THE_DEEP.toString(), 1));
        useOnFrame(h, p, A, InteractionHand.MAIN_HAND);
        h.assertTrue(!isOthersidePortal(h, A), "Heart of the Deep refused");
        h.assertTrue(Upstream.is(p.getMainHandItem(), Upstream.HEART_OF_THE_DEEP), "heart not consumed");
        p.setItemInHand(InteractionHand.MAIN_HAND, stack(Upstream.ARDA_IGNITER.toString(), 1));
        useOnFrame(h, p, B, InteractionHand.MAIN_HAND);
        BlockState inside = h.getBlockState(B);
        h.assertTrue(inside.isAir(), "Arda igniter lights nothing: " + inside);
        h.assertTrue(p.getMainHandItem().getDamageValue() == 0, "igniter not damaged");
        remove(p);
        h.succeed();
    }

    @GameTest(template = "platform")
    public static void keyRelightsLegacyDepthPortal(GameTestHelper h) {
        frame(h, A);
        BlockState depth = ForgeRegistries.BLOCKS.getValue(Upstream.DEPTH_PORTAL).defaultBlockState()
                .setValue(NetherPortalBlock.AXIS, Direction.Axis.X);
        for (int x = 0; x < 2; x++) for (int y = 0; y < 3; y++) h.getLevel().setBlock(h.absolutePos(A.offset(x, y, 0)), depth, 2 | 16);
        ServerPlayer p = player(h, "Relight", A.offset(0, 0, 2));
        p.setItemInHand(InteractionHand.MAIN_HAND, stack(Upstream.DEPTHS_KEY.toString(), 1));
        BlockPos clicked = h.absolutePos(A.offset(0, -1, 0));
        // Clicking the frame's top face targets the legacy portal block above it.
        useOnFrame(h, p, A, InteractionHand.MAIN_HAND);
        h.assertTrue(isOthersidePortal(h, A) && isOthersidePortal(h, A.offset(1, 2, 0)), "legacy Depth portal relit as Otherside " + clicked);
        remove(p);
        h.succeed();
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void steppingIntoLegacyPortalIsSealedAndRelit(GameTestHelper h) {
        frame(h, A);
        BlockState depth = ForgeRegistries.BLOCKS.getValue(Upstream.DEPTH_PORTAL).defaultBlockState()
                .setValue(NetherPortalBlock.AXIS, Direction.Axis.X);
        for (int x = 0; x < 2; x++) for (int y = 0; y < 3; y++) h.getLevel().setBlock(h.absolutePos(A.offset(x, y, 0)), depth, 2 | 16);
        ServerPlayer p = player(h, "Sealed", A);
        BlockPos portal = h.absolutePos(A);
        h.getBlockState(A).entityInside(h.getLevel(), portal, p);
        h.assertTrue(p.level().dimension().equals(Level.OVERWORLD), "player stays in the Overworld (no crash on the removed dimension)");
        h.assertTrue(isOthersidePortal(h, A), "frame now holds an Otherside portal");
        remove(p);
        h.succeed();
    }

    /** Two cities 12 blocks apart: Deeper and Darker alone would send both players back to the same portal. */
    @GameTest(template = "platform", timeoutTicks = 400, batch = "travel_two_cities")
    public static void linkedReturnsForTwoNearbyCities(GameTestHelper h) {
        frame(h, A);
        frame(h, B);
        ServerPlayer one = player(h, "TravellerA", A);
        ServerPlayer two = player(h, "TravellerB", B);
        for (ServerPlayer p : new ServerPlayer[]{one, two}) p.setItemInHand(InteractionHand.MAIN_HAND, stack(Upstream.DEPTHS_KEY.toString(), 1));
        useOnFrame(h, one, A, InteractionHand.MAIN_HAND);
        useOnFrame(h, two, B, InteractionHand.MAIN_HAND);
        BlockPos absA = h.absolutePos(A), absB = h.absolutePos(B);
        h.startSequence()
                .thenExecute(() -> enter(one))
                .thenIdle(3)
                .thenExecute(() -> {
                    h.assertTrue(one.level().dimension().equals(Upstream.OTHERSIDE), "A reached the Otherside, now in " + one.level().dimension());
                    enter(two);
                })
                .thenIdle(3)
                .thenExecute(() -> {
                    h.assertTrue(two.level().dimension().equals(Upstream.OTHERSIDE), "B reached the Otherside");
                    h.assertTrue(OthersidePortals.isSafeArrival((ServerLevel) one.level(), OthersidePortals.rectangle((ServerLevel) one.level(),
                            portalUnder(one)).orElseThrow()), "arrival portal is safe");
                    // Walk back in the opposite order.
                    enter(two);
                })
                .thenIdle(3)
                .thenExecute(() -> enter(one))
                .thenIdle(3)
                .thenExecute(() -> {
                    h.assertTrue(one.level().dimension().equals(Level.OVERWORLD) && two.level().dimension().equals(Level.OVERWORLD), "both home");
                    h.assertTrue(one.blockPosition().distManhattan(absA) <= 4, "A back at A: " + one.blockPosition() + " vs " + absA);
                    h.assertTrue(two.blockPosition().distManhattan(absB) <= 4, "B back at B: " + two.blockPosition() + " vs " + absB);
                    remove(one);
                    remove(two);
                })
                .thenSucceed();
    }

    /** A recorded destination that is lava-flooded is refused: the traveller stays at the source with feedback. */
    @GameTest(template = "platform", timeoutTicks = 200, batch = "travel_unsafe")
    public static void unsafeDestinationLeavesPlayerAtSource(GameTestHelper h) {
        frame(h, A);
        ServerPlayer p = player(h, "Careful", A);
        p.setItemInHand(InteractionHand.MAIN_HAND, stack(Upstream.DEPTHS_KEY.toString(), 1));
        useOnFrame(h, p, A, InteractionHand.MAIN_HAND);
        ServerLevel otherside = h.getLevel().getServer().getLevel(Upstream.OTHERSIDE);
        BlockPos far = new BlockPos(h.absolutePos(A).getX() + 4000, 60, h.absolutePos(A).getZ());
        // Build a lit exit in the Otherside with lava in front of it, and link the test portal to it.
        for (int x = -1; x <= 2; x++) for (int y = -1; y <= 3; y++) for (int z = -2; z <= 2; z++) otherside.setBlock(far.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
        for (int x = -1; x <= 2; x++) { otherside.setBlock(far.offset(x, -1, 0), Blocks.REINFORCED_DEEPSLATE.defaultBlockState(), 2);
            otherside.setBlock(far.offset(x, 3, 0), Blocks.REINFORCED_DEEPSLATE.defaultBlockState(), 2); }
        for (int y = 0; y < 3; y++) { otherside.setBlock(far.offset(-1, y, 0), Blocks.REINFORCED_DEEPSLATE.defaultBlockState(), 2);
            otherside.setBlock(far.offset(2, y, 0), Blocks.REINFORCED_DEEPSLATE.defaultBlockState(), 2); }
        h.assertTrue(OthersidePortals.block().spawnPortal(otherside, far), "test exit lit");
        otherside.setBlock(far.offset(0, 0, 1), Blocks.LAVA.defaultBlockState(), 2);
        PortalKey src = OthersidePortals.keyOf(h.getLevel(), h.absolutePos(A)).orElseThrow();
        PortalKey dst = OthersidePortals.keyOf(otherside, far).orElseThrow();
        PortalLinks.get(h.getLevel().getServer()).recordCrossing(src, dst);
        h.startSequence()
                .thenExecute(() -> enter(p))
                .thenIdle(3)
                .thenExecute(() -> {
                    h.assertTrue(p.level().dimension().equals(Level.OVERWORLD), "stayed at the source");
                    PortalLinks.get(h.getLevel().getServer()).forget(dst);
                    remove(p);
                })
                .thenSucceed();
    }

    @GameTest(template = "platform")
    public static void portalLinksSurviveSaveAndLoad(GameTestHelper h) {
        PortalLinks links = new PortalLinks();
        PortalKey a = new PortalKey(Level.OVERWORLD, new BlockPos(10, 20, 30));
        PortalKey b = new PortalKey(Upstream.OTHERSIDE, new BlockPos(11, 40, 31));
        UUID who = UUID.randomUUID();
        links.recordCrossing(a, b);
        links.recordAnchor(who, a, b);
        PortalLinks copy = PortalLinks.load(links.save(new CompoundTag()));
        h.assertTrue(copy.link(a).orElseThrow().equals(b) && copy.link(b).orElseThrow().equals(a), "links round-trip");
        h.assertTrue(copy.anchor(who).orElseThrow().origin().equals(a), "anchor round-trip");
        copy.forget(b);
        h.assertTrue(copy.link(a).isEmpty() && copy.anchor(who).isEmpty(), "forget removes every reference");
        h.succeed();
    }

    @GameTest(template = "platform")
    public static void donorDimensionsAreRemoved(GameTestHelper h) {
        var server = h.getLevel().getServer();
        h.assertTrue(server.getLevel(Upstream.CALL_DEPTH) == null, "callfromthedepth_:depth removed");
        h.assertTrue(server.getLevel(Upstream.ARDA_WORLD) == null, "sculks_of_arda:sculk_world removed");
        h.assertTrue(DonorDimensions.absent(server), "status sees them absent");
        h.assertTrue(server.getLevel(Upstream.OTHERSIDE) != null, "the Otherside stays");
        h.succeed();
    }

    /** A player whose save names a removed dimension is detected from the file and moved to safe ground. */
    @GameTest(template = "platform", batch = "relocate")
    public static void playerSavedInRemovedDimensionIsRelocated(GameTestHelper h) {
        ServerPlayer p = player(h, "Stranded", A);
        var dir = h.getLevel().getServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.PLAYER_DATA_DIR);
        var file = dir.resolve(p.getStringUUID() + ".dat");
        try {
            java.nio.file.Files.createDirectories(dir);
            CompoundTag tag = new CompoundTag();
            tag.putString("Dimension", "callfromthedepth_:depth");
            net.minecraft.nbt.NbtIo.writeCompressed(tag, file.toFile());
            h.assertTrue(DonorDimensions.savedDimension(p).orElse("").equals("callfromthedepth_:depth"), "saved dimension read from playerdata");
            var to = DonorDimensions.relocate(p);
            h.assertTrue(p.level().dimension().equals(Level.OVERWORLD) && p.position().distanceTo(to) < 1.0, "moved to " + to);
            h.assertTrue(!p.level().getBlockState(p.blockPosition()).isSuffocating(p.level(), p.blockPosition()), "not inside a block");
        } catch (java.io.IOException e) {
            throw new net.minecraft.gametest.framework.GameTestAssertException(e.toString());
        } finally {
            file.toFile().delete();
            remove(p);
        }
        h.succeed();
    }

    /** Simulates stepping into the portal block the player stands in, exactly as Deeper and Darker's block does. */
    private static void enter(ServerPlayer p) {
        p.setPortalCooldown(0);
        BlockPos at = portalUnder(p);
        if (at == null) throw new net.minecraft.gametest.framework.GameTestAssertException("no portal block at " + p.blockPosition() + " in " + p.level().dimension());
        p.level().getBlockState(at).entityInside(p.level(), at, p);
    }

    private static BlockPos portalUnder(ServerPlayer p) {
        for (BlockPos q : BlockPos.betweenClosed(p.blockPosition().offset(-1, -1, -1), p.blockPosition().offset(1, 2, 1))) {
            if (OthersidePortals.isPortal(p.level().getBlockState(q))) return q.immutable();
        }
        return null;
    }

    static ResourceLocation id(BlockState s) {
        return ForgeRegistries.BLOCKS.getKey(s.getBlock());
    }

    static BlockUtil.FoundRectangle rect(ServerLevel l, BlockPos p) {
        return OthersidePortals.rectangle(l, p).orElseThrow();
    }
}
