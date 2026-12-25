package com.radaeli.create_horns.client.render;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Package bridge exposing package-private {@link BulbHornPose} lifecycle hooks to tests. */
public final class ClientRenderBridge {
    private ClientRenderBridge() {}

    public static void tickPose() {
        BulbHornPose.tick();
    }

    public static void clearPose() {
        BulbHornPose.clear();
    }

    public static boolean isPoseActive(LivingEntity entity, InteractionHand hand) {
        return BulbHornPose.active(entity, hand);
    }

    public static void onRightClickItem(Player player, InteractionHand hand) {
        BulbHornPose.onUse(player, hand);
    }
}
