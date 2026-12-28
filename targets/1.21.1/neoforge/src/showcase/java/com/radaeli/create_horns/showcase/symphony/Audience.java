package com.radaeli.create_horns.showcase.symphony;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

import com.simibubi.create.content.contraptions.actors.seat.SeatBlock;

import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.showcase.clip.Take;

/**
 * Who came to the concert: villagers, a few animals and a few monsters, each on a seat of its own. They only look: without
 * a mind nobody attacks, walks away or makes a sound.
 */
public final class Audience {
    private static final String TAG = "create_horns_showcase_audience";
    private static final double ANIMALS = 0.10, MONSTERS = 0.05, CHILDREN = 0.08;
    /** Part of each row that is taken. */
    private static final double LEAST = 0.7, MOST = 0.95;
    /** Ticks from a glance to the next one. */
    private static final int GLANCE = 7;
    private static final int BACK_ROWS = 3;

    private static final List<EntityType<? extends Mob>> ANIMAL = List.of(EntityType.CAT, EntityType.PIG, EntityType.SHEEP, EntityType.CHICKEN,
            EntityType.WOLF, EntityType.FOX, EntityType.COW, EntityType.GOAT, EntityType.RABBIT, EntityType.PARROT, EntityType.LLAMA, EntityType.FROG);
    private static final List<EntityType<? extends Mob>> MONSTER = List.of(EntityType.CREEPER, EntityType.ZOMBIE, EntityType.SKELETON, EntityType.WITCH,
            EntityType.PIGLIN, EntityType.PILLAGER, EntityType.HUSK, EntityType.DROWNED, EntityType.STRAY);
    private static final List<VillagerType> CLOTHES = List.of(VillagerType.PLAINS, VillagerType.SAVANNA, VillagerType.TAIGA, VillagerType.SNOW, VillagerType.DESERT);

    /**
     * Ids, because the game may put a guest away and bring back a copy while the hall appears. Only touched by the server.
     */
    private static final List<UUID> GUESTS = new ArrayList<>();

    private Audience() {}

    /** One of the guests to come. */
    public record Guest(BlockPos chair, EntityType<? extends Mob> type) {}

    /** The same people on every take: most seats of each row are taken, and most guests are villagers. */
    public static List<Guest> plan(List<BlockPos> chairs, boolean peaceful) {
        RandomSource random = RandomSource.create(5);
        Map<Integer, List<BlockPos>> rows = new TreeMap<>();
        chairs.forEach(chair -> rows.computeIfAbsent(chair.getY(), y -> new ArrayList<>()).add(chair));
        List<BlockPos> taken = new ArrayList<>();
        for (List<BlockPos> row : rows.values()) {
            Util.shuffle(row, random);
            taken.addAll(row.subList(0, (int) Math.ceil(row.size() * Mth.lerp(random.nextDouble(), LEAST, MOST))));
        }
        Util.shuffle(taken, random);
        // In peaceful the game takes the monsters away
        int monsters = peaceful ? 0 : (int) Math.round(taken.size() * MONSTERS), animals = (int) Math.round(taken.size() * ANIMALS);
        int back = chairs.get(0).getY() + BACK_ROWS;
        boolean tall = false;
        List<Guest> guests = new ArrayList<>();
        for (int i = 0; i < taken.size(); i++) {
            EntityType<? extends Mob> type = i < monsters ? MONSTER.get(i % MONSTER.size()) : i < monsters + animals ? ANIMAL.get((i - monsters) % ANIMAL.size())
                    : EntityType.VILLAGER;
            // Too tall to sit in front of somebody
            if (i < monsters && !tall && taken.get(i).getY() >= back) {
                type = EntityType.ENDERMAN;
                tall = true;
            }
            guests.add(new Guest(taken.get(i), type));
        }
        return guests;
    }

    /** @param stage what everybody looks at */
    static void enter(ServerLevel level, List<BlockPos> chairs, Vec3 stage) {
        leave(level);
        RandomSource random = RandomSource.create(8);
        for (Guest guest : plan(chairs, level.getDifficulty() == Difficulty.PEACEFUL)) {
            Mob mob = guest.type.create(level);
            if (mob == null) continue;
            dress(mob, random);
            sit(level, mob, guest.chair, stage);
        }
    }

    private static void dress(Mob guest, RandomSource random) {
        if (guest instanceof Villager villager) {
            VillagerProfession work = BuiltInRegistries.VILLAGER_PROFESSION.getRandom(random).orElseThrow().value();
            villager.setVillagerData(new VillagerData(CLOTHES.get(random.nextInt(CLOTHES.size())), work, 1 + random.nextInt(5)));
            villager.setBaby(random.nextDouble() < CHILDREN);
        } else if (guest instanceof Sheep sheep) {
            sheep.setColor(DyeColor.byId(random.nextInt(16)));
        } else if (guest instanceof AbstractPiglin piglin) {
            piglin.setImmuneToZombification(true);
        }
    }

    private static void sit(ServerLevel level, Mob guest, BlockPos chair, Vec3 stage) {
        guest.setNoAi(true);
        guest.setSilent(true);
        guest.setInvulnerable(true);
        guest.setPersistenceRequired();
        guest.addTag(TAG);
        float yaw = towards(chair, stage);
        guest.moveTo(chair.getX() + 0.5, chair.getY() + 0.5, chair.getZ() + 0.5, yaw, 0);
        guest.setYHeadRot(yaw);
        guest.setYBodyRot(yaw);
        level.addFreshEntity(guest);
        SeatBlock.sitDown(level, chair, guest);
        GUESTS.add(guest.getUUID());
    }

    private static float towards(BlockPos chair, Vec3 stage) {
        Vec3 way = stage.subtract(chair.getCenter());
        return (float) Math.toDegrees(Math.atan2(-way.x, way.z));
    }

    /** Now and then somebody looks at another horn. */
    static void watch(Take take) {
        for (int tick = GLANCE; tick < take.length(); tick += GLANCE) {
            int seed = tick;
            take.server(tick, (level, player) -> {
                RandomSource random = RandomSource.create(seed);
                for (int i = 0; i < 4 && !GUESTS.isEmpty(); i++) {
                    if (!(level.getEntity(GUESTS.get(random.nextInt(GUESTS.size()))) instanceof Mob guest)) continue;
                    guest.setYHeadRot(guest.yBodyRot + random.nextInt(51) - 25);
                    guest.setXRot(random.nextInt(18) - 13);
                }
            });
        }
    }

    /** Everybody turns to a place at once. */
    static void look(ServerLevel level, Vec3 place) {
        for (UUID id : GUESTS) {
            if (!(level.getEntity(id) instanceof Mob guest)) continue;
            Vec3 way = place.subtract(guest.getEyePosition());
            guest.setYHeadRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
            guest.setXRot((float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())));
        }
    }

    static void leave(ServerLevel level) {
        for (UUID id : GUESTS) if (level.getEntity(id) instanceof Mob guest) remove(guest);
        GUESTS.clear();
    }

    /** Guests of a take that never came to its end. */
    static void sweep(ServerLevel level, AABB hall) {
        level.getEntitiesOfClass(Mob.class, hall, mob -> mob.getTags().contains(TAG) && !GUESTS.contains(mob.getUUID())).forEach(Audience::remove);
    }

    private static void remove(Mob guest) {
        Entity seat = guest.getVehicle();
        guest.stopRiding();
        guest.discard();
        if (seat != null) seat.discard();
    }
}
