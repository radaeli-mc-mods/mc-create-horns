package com.radaeli.create_horns.studio;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.radaeli.create_horns.showcase.symphony.Audience;
import com.radaeli.create_horns.showcase.symphony.Audience.Guest;
import com.radaeli.create_horns.showcase.symphony.MovementHall;
import com.radaeli.create_horns.showcase.symphony.SymphonyHall;

import static org.junit.jupiter.api.Assertions.*;

class AudienceTest {
    @Test
    @DisplayName("Both halls are at least half full on every row, with 85% villagers, 10% peaceful mobs and 5% monsters")
    void fullHouse() {
        for (List<BlockPos> chairs : List.of(MovementHall.chairs(), SymphonyHall.chairs())) {
            assertEquals(chairs.size(), new HashSet<>(chairs).size());
            List<Guest> guests = Audience.plan(chairs, false);
            assertEquals(guests.size(), guests.stream().map(Guest::chair).distinct().count(), "One guest on each seat");
            Map<Integer, Long> seats = chairs.stream().collect(Collectors.groupingBy(BlockPos::getZ, Collectors.counting()));
            Map<Integer, Long> taken = guests.stream().collect(Collectors.groupingBy(guest -> guest.chair().getZ(), Collectors.counting()));
            seats.forEach((row, count) -> assertTrue(taken.getOrDefault(row, 0L) * 2 >= count, "Row " + row + ": " + taken.get(row) + " of " + count));
            double villagers = guests.stream().filter(guest -> guest.type() == EntityType.VILLAGER).count();
            double monsters = guests.stream().filter(guest -> guest.type().getCategory() == MobCategory.MONSTER).count();
            assertEquals(0.85, villagers / guests.size(), 0.02);
            assertEquals(0.05, monsters / guests.size(), 0.02);
        }
    }

    @Test
    @DisplayName("Each row is one block higher than the one in front, with two free blocks between them")
    void rowsRise() {
        for (List<BlockPos> chairs : List.of(MovementHall.chairs(), SymphonyHall.chairs())) {
            List<BlockPos> rows = chairs.stream().filter(chair -> chair.getX() == chairs.get(0).getX()).toList();
            assertTrue(rows.size() >= 3);
            for (int i = 1; i < rows.size(); i++) assertEquals(rows.get(i - 1).offset(0, 1, 3), rows.get(i));
        }
    }
}
