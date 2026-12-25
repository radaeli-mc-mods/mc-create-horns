package com.radaeli.create_horns.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.electronwill.nightconfig.core.CommentedConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.config.ConfigTracker;
import net.minecraftforge.fml.config.ModConfig;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornsApi;
import com.radaeli.create_horns.config.HornsServerConfig;
import com.radaeli.create_horns.content.HornBlockEntity;
import com.radaeli.create_horns.registry.ModBlocks;

import static com.radaeli.create_horns.gametest.Check.equal;

/**
 * One test in its own 16x12x16 place. Horns and players advance with the real ticks of the server, and a step that runs
 * {@code n} ticks later runs after exactly {@code n} ticks of the horns.
 */
final class Scene {
    private static final int WIDTH = 16, HEIGHT = 12;

    final ServerLevel level;
    private final GameTestHelper helper;
    private final GameTestSequence steps;
    private final List<TestPlayer> players = new ArrayList<>();
    private CommentedConfig savedConfig;
    private CommentedConfig config;

    Scene(GameTestHelper helper) {
        this.helper = helper;
        level = helper.getLevel();
        steps = helper.startSequence();
    }

    // --- time ---

    Scene after(int ticks, Runnable step) {
        steps.thenExecuteAfter(ticks, step);
        return this;
    }

    Scene until(Runnable check) {
        steps.thenWaitUntil(check);
        return this;
    }

    /** Leaves nothing behind that could be heard by the tests that come next. */
    void end() {
        steps.thenExecute(this::clean).thenSucceed();
    }

    void onEachTick(Runnable check) {
        helper.onEachTick(check);
    }

    private void clean() {
        players.forEach(TestPlayer::leave);
        BlockPos.betweenClosed(at(0, 0, 0), at(WIDTH - 1, HEIGHT - 1, WIDTH - 1)).forEach(pos -> {
            if (!level.getBlockState(pos).isAir()) level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        });
        if (savedConfig != null) HornsServerConfig.SPEC.spec().setConfig(savedConfig);
    }

    // --- place ---

    BlockPos at(int x, int y, int z) {
        return helper.absolutePos(new BlockPos(x, y, z));
    }

    Vec3 center(int x, int y, int z) {
        return Vec3.atCenterOf(at(x, y, z));
    }

    void set(BlockPos pos, BlockState state) {
        level.setBlockAndUpdate(pos, state);
    }

    void power(BlockPos pos, boolean on) {
        set(pos, (on ? Blocks.REDSTONE_BLOCK : Blocks.AIR).defaultBlockState());
    }

    HornBlockEntity horn(HornDefinition horn, BlockPos pos) {
        return horn(ModBlocks.get(horn).defaultBlockState(), pos);
    }

    HornBlockEntity horn(BlockState state, BlockPos pos) {
        set(pos, state);
        state.getBlock().setPlacedBy(level, pos, state, null, net.minecraft.world.item.ItemStack.EMPTY);
        return hornAt(pos);
    }

    HornBlockEntity hornAt(BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof HornBlockEntity horn) return horn;
        throw new net.minecraft.gametest.framework.GameTestAssertException("no horn at " + pos + " but " + level.getBlockState(pos));
    }

    TestPlayer player(int x, int y, int z) {
        TestPlayer player = new TestPlayer(level, Vec3.atBottomCenterOf(at(x, y, z)));
        players.add(player);
        return player;
    }

    // --- horns ---

    static HornSource anywhere() {
        return HornSource.fixed(UUID.randomUUID());
    }

    HornPhase phase(HornSource source) {
        return HornsApi.phase(level, source);
    }

    void phase(HornPhase expected, HornSource source, String when) {
        equal(expected, phase(source), when);
    }

    // --- configuration, only in a batch with no other test ---

    /** Changes the server configuration in memory until the test ends. The file and its watcher are left out of it. */
    void config(Map<String, ?> values) {
        if (config == null) {
            savedConfig = ConfigTracker.INSTANCE.configSets().get(ModConfig.Type.SERVER).stream()
                    .filter(c -> c.getSpec() == HornsServerConfig.SPEC.spec()).findFirst().orElseThrow().getConfigData();
            config = CommentedConfig.inMemory();
        }
        values.forEach(config::set);
        HornsServerConfig.SPEC.spec().setConfig(config);
    }
}
