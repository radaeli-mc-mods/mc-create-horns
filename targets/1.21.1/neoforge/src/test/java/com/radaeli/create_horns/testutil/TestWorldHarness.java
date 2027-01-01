package com.radaeli.create_horns.testutil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import com.radaeli.create_horns.compat.VehicleHornHolds;
import com.radaeli.create_horns.compat.loconautics.LoconauticsCompat;
import com.radaeli.create_horns.content.HornBlock;
import com.radaeli.create_horns.content.HornBlockEntity;
import com.radaeli.create_horns.content.HornPart;
import com.radaeli.create_horns.content.LargeHornBlock;
import com.radaeli.create_horns.server.HornServerHooks;
import com.radaeli.create_horns.server.HornService;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Controlled in-memory {@link ServerLevel} harness for deterministic server-side tick, block, entity,
 * redstone, and multiplayer listener tests.
 */
public final class TestWorldHarness {
    private final MinecraftServer server;
    private final PlayerList playerList;
    private final ServerLevel level;
    private final ResourceKey<Level> dimension;
    private final WorldBorder worldBorder = new WorldBorder();

    private final Map<BlockPos, BlockState> blocks = new HashMap<>();
    private final Map<BlockPos, BlockEntity> blockEntities = new HashMap<>();
    private final Map<BlockPos, Boolean> signals = new HashMap<>();
    private final Set<BlockPos> unloaded = new HashSet<>();
    private final Set<BlockPos> waterBlocks = new HashSet<>();
    private final List<ServerPlayer> players = new ArrayList<>();
    private final Map<Integer, Entity> entitiesById = new HashMap<>();
    private final Map<UUID, Entity> entitiesByUuid = new HashMap<>();

    private long time;
    private int nextEntityId = 1;

    public TestWorldHarness() {
        this(Level.OVERWORLD, mock(MinecraftServer.class), mock(PlayerList.class));
    }

    private TestWorldHarness(ResourceKey<Level> dimension, MinecraftServer server, PlayerList playerList) {
        this.dimension = dimension;
        this.server = server;
        this.playerList = playerList;
        this.level = mock(ServerLevel.class);

        when(server.getPlayerList()).thenReturn(playerList);
        when(playerList.getPlayer(any(UUID.class))).thenAnswer(inv -> {
            UUID id = inv.getArgument(0);
            for (ServerPlayer p : players) {
                if (p.getUUID().equals(id)) return p;
            }
            return null;
        });

        when(level.dimension()).thenReturn(dimension);
        when(level.getServer()).thenReturn(server);
        when(level.getGameTime()).thenAnswer(inv -> time);
        when(level.isClientSide()).thenReturn(false);
        when(level.getWorldBorder()).thenReturn(worldBorder);
        when(level.isLoaded(any(BlockPos.class))).thenAnswer(inv -> !unloaded.contains(inv.getArgument(0)));
        when(level.getBlockState(any(BlockPos.class))).thenAnswer(inv ->
                blocks.getOrDefault(inv.getArgument(0), Blocks.AIR.defaultBlockState()));
        when(level.getBlockEntity(any(BlockPos.class))).thenAnswer(inv ->
                blockEntities.get(inv.getArgument(0)));
        when(level.getFluidState(any(BlockPos.class))).thenAnswer(inv -> {
            BlockPos pos = inv.getArgument(0);
            if (waterBlocks.contains(pos)) return Fluids.WATER.getSource(false);
            BlockState state = blocks.get(pos);
            if (state != null && state.hasProperty(BlockStateProperties.WATERLOGGED)
                    && state.getValue(BlockStateProperties.WATERLOGGED)) {
                return Fluids.WATER.getSource(false);
            }
            return Fluids.EMPTY.defaultFluidState();
        });
        when(level.hasNeighborSignal(any(BlockPos.class))).thenAnswer(inv ->
                signals.getOrDefault(inv.getArgument(0), false));
        when(level.setBlock(any(BlockPos.class), any(BlockState.class), anyInt())).thenAnswer(inv -> {
            setBlock(inv.getArgument(0), inv.getArgument(1));
            return true;
        });
        when(level.destroyBlock(any(BlockPos.class), anyBoolean(), any())).thenAnswer(inv -> {
            setBlock(inv.getArgument(0), Blocks.AIR.defaultBlockState());
            return true;
        });
        when(level.players()).thenAnswer(inv -> List.copyOf(players));
        when(level.getPlayerByUUID(any(UUID.class))).thenAnswer(inv -> {
            UUID id = inv.getArgument(0);
            for (ServerPlayer p : players) {
                if (p.getUUID().equals(id)) return p;
            }
            return null;
        });
        when(level.getEntity(anyInt())).thenAnswer(inv -> entitiesById.get(inv.getArgument(0)));
        when(level.getEntity(any(UUID.class))).thenAnswer(inv -> entitiesByUuid.get(inv.getArgument(0)));
        when(level.getEntitiesOfClass(any(), any(AABB.class), any())).thenAnswer(inv -> {
            Class<?> cls = inv.getArgument(0);
            AABB box = inv.getArgument(1);
            @SuppressWarnings("unchecked")
            Predicate<Entity> filter = inv.getArgument(2);
            List<Object> out = new ArrayList<>();
            for (Entity e : entitiesById.values()) {
                if (cls.isInstance(e) && box.intersects(e.getBoundingBox()) && filter.test(e)) {
                    out.add(e);
                }
            }
            return out;
        });
    }

    public TestWorldHarness newDimension(ResourceKey<Level> otherDimension) {
        return new TestWorldHarness(otherDimension, server, playerList);
    }

    public ServerLevel level() {
        return level;
    }

    public MinecraftServer server() {
        return server;
    }

    public WorldBorder worldBorder() {
        return worldBorder;
    }

    public long time() {
        return time;
    }

    public void setTime(long time) {
        this.time = time;
    }

    public void tickServer() {
        time++;
        HornServerHooks.tick(level);
        HornServerHooks.tick(server);
        if (ModList.get().isLoaded("loconautics")) LoconauticsCompat.onTick(new ServerTickEvent.Post(() -> true, server));
    }

    public void advance(int ticks) {
        for (int i = 0; i < ticks; i++) tickServer();
    }

    public void setBlock(BlockPos pos, BlockState state) {
        BlockPos key = pos.immutable();
        BlockState prev = blocks.getOrDefault(key, Blocks.AIR.defaultBlockState());
        if (prev.getBlock() instanceof HornBlock || prev.getBlock() instanceof LargeHornBlock) {
            if (!prev.is(state.getBlock())) {
                HornService.stop(level, com.radaeli.create_horns.api.PositionResolvers.blockSource(level, key));
                blockEntities.remove(key);
            }
        }
        if (state.isAir()) {
            blocks.remove(key);
            blockEntities.remove(key);
        } else {
            blocks.put(key, state);
            if (state.getBlock() instanceof HornBlock || state.getBlock() instanceof LargeHornBlock) {
                HornBlockEntity be = (HornBlockEntity) ((EntityBlock) state.getBlock()).newBlockEntity(key, state);
                be.setLevel(level);
                blockEntities.put(key, be);
            }
        }
    }

    public HornBlockEntity placeHorn(BlockPos pos, BlockState state) {
        setBlock(pos, state);
        if (state.getBlock() instanceof LargeHornBlock && state.getValue(LargeHornBlock.PART) == HornPart.BACK) {
            BlockPos front = pos.relative(state.getValue(LargeHornBlock.FACING));
            setBlock(front, state.setValue(LargeHornBlock.PART, HornPart.FRONT));
        }
        return (HornBlockEntity) blockEntities.get(pos.immutable());
    }

    /** Places a horn with a block entity of the test's own. */
    public HornBlockEntity placeHorn(HornBlockEntity be) {
        setBlock(be.getBlockPos(), be.getBlockState());
        be.setLevel(level);
        blockEntities.put(be.getBlockPos(), be);
        return be;
    }

    /** Places the block entity of another mod, with its block. */
    public <T extends BlockEntity> T placeBlockEntity(T be) {
        setBlock(be.getBlockPos(), be.getBlockState());
        be.setLevel(level);
        blockEntities.put(be.getBlockPos(), be);
        return be;
    }

    /** Signals come from the blocks around, as in the game, instead of from {@link #setPowered}. */
    public void useBlockSignals() {
        when(level.getSignal(any(BlockPos.class), any(Direction.class))).thenCallRealMethod();
        when(level.getDirectSignal(any(BlockPos.class), any(Direction.class))).thenCallRealMethod();
        when(level.getDirectSignalTo(any(BlockPos.class))).thenCallRealMethod();
        when(level.hasNeighborSignal(any(BlockPos.class))).thenCallRealMethod();
        when(level.getBestNeighborSignal(any(BlockPos.class))).thenCallRealMethod();
    }

    public void setWater(BlockPos pos, boolean hasWater) {
        if (hasWater) waterBlocks.add(pos.immutable());
        else waterBlocks.remove(pos.immutable());
    }

    public void setLoaded(BlockPos pos, boolean loaded) {
        if (loaded) unloaded.remove(pos.immutable());
        else unloaded.add(pos.immutable());
    }

    public void setPowered(BlockPos pos, boolean powered) {
        signals.put(pos.immutable(), powered);
        BlockState state = blocks.get(pos.immutable());
        if (state != null && state.getBlock() instanceof HornBlock) {
            if (blockEntities.get(pos.immutable()) instanceof HornBlockEntity be) {
                be.updateRedstone(powered);
            }
        } else if (state != null && state.getBlock() instanceof LargeHornBlock) {
            BlockPos back = LargeHornBlock.backPos(pos, state);
            BlockPos front = back.relative(state.getValue(LargeHornBlock.FACING));
            if (blockEntities.get(back) instanceof HornBlockEntity be) {
                be.updateRedstone(signals.getOrDefault(back, false) || signals.getOrDefault(front, false));
            }
        }
    }

    public ServerPlayer addPlayer(UUID uuid, Vec3 pos) {
        ServerPlayer player = mock(ServerPlayer.class);
        int id = nextEntityId++;
        when(player.getUUID()).thenReturn(uuid);
        when(player.getId()).thenReturn(id);
        when(player.level()).thenReturn(level);
        when(player.serverLevel()).thenReturn(level);
        when(player.isAlive()).thenReturn(true);
        when(player.isSpectator()).thenReturn(false);
        when(player.getMainHandItem()).thenReturn(net.minecraft.world.item.ItemStack.EMPTY);
        when(player.getOffhandItem()).thenReturn(net.minecraft.world.item.ItemStack.EMPTY);
        when(player.getItemInHand(any())).thenReturn(net.minecraft.world.item.ItemStack.EMPTY);
        net.minecraft.world.entity.player.Inventory inv = mock(net.minecraft.world.entity.player.Inventory.class);
        when(inv.getItem(anyInt())).thenReturn(net.minecraft.world.item.ItemStack.EMPTY);
        when(player.getInventory()).thenReturn(inv);
        movePlayer(player, pos);
        players.add(player);
        entitiesById.put(id, player);
        entitiesByUuid.put(uuid, player);
        return player;
    }

    public void movePlayer(ServerPlayer player, Vec3 pos) {
        when(player.position()).thenReturn(pos);
        when(player.getEyePosition()).thenReturn(pos.add(0, 1.62, 0));
        when(player.getBbHeight()).thenReturn(1.8f);
        when(player.getBoundingBox()).thenReturn(new AABB(pos.x - 0.3, pos.y, pos.z - 0.3, pos.x + 0.3, pos.y + 1.8, pos.z + 0.3));
    }

    public void removePlayer(ServerPlayer player) {
        players.remove(player);
        entitiesById.remove(player.getId());
        entitiesByUuid.remove(player.getUUID());
    }

    public void registerEntity(Entity entity, int id, UUID uuid) {
        when(entity.getId()).thenReturn(id);
        when(entity.getUUID()).thenReturn(uuid);
        entitiesById.put(id, entity);
        entitiesByUuid.put(uuid, entity);
    }

    public static void resetGlobalState() {
        HornServerHooks.stopped();
        VehicleHornHolds.clear();
        if (ModList.get().isLoaded("loconautics")) LoconauticsCompat.onStopped(null);
    }
}
