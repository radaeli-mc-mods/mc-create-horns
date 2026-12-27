package com.radaeli.create_horns.showcase.symphony;

import java.util.UUID;
import java.util.function.Function;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

import com.radaeli.create_horns.showcase.CreateHornsShowcaseMod;
import com.radaeli.create_horns.showcase.clip.ClipDirector;

/**
 * The player on the podium, with a stick in each hand. The real one is behind the camera, so this is a double that only
 * this client knows, with a renderer of its own: how the game draws players does not change.
 */
public final class Conductor {
    private static final int ID = -20_260;
    /** From the feet to the shoulders. */
    static final double SHOULDERS = 1.35;
    /** Bends the stick from across the hand to almost along the arm. */
    private static final float GRIP = 38;

    private static @Nullable Double player;
    private static @Nullable Drawer regular, slim;

    private Conductor() {}

    /**
     * @param feet  where to stand, facing north
     * @param lead  ticks of the clip before the first note
     * @param horns where a kind of horn is
     */
    static void enter(Minecraft mc, Vec3 feet, Conducting score, int lead, Function<String, Vec3> horns) {
        leave();
        if (mc.level == null || mc.player == null) return;
        player = new Double(mc.level, mc.player, new Baton(score, feet.add(0, SHOULDERS, 0), horns), lead);
        player.setId(ID);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.STICK));
        player.absMoveTo(feet.x, feet.y, feet.z, 180, 0);
        player.yHeadRot = player.yHeadRotO = player.yBodyRot = player.yBodyRotO = 180;
        mc.level.addEntity(player);
    }

    static void leave() {
        if (player != null && player.level() instanceof ClientLevel level) level.removeEntity(ID, Entity.RemovalReason.DISCARDED);
        player = null;
    }

    private static final class Double extends RemotePlayer {
        private final LocalPlayer real;
        private final Baton baton;
        private final int lead;

        private Double(ClientLevel level, LocalPlayer real, Baton baton, int lead) {
            super(level, new GameProfile(UUID.randomUUID(), "Conductor"));
            this.real = real;
            this.baton = baton;
            this.lead = lead;
        }

        @Override
        public PlayerSkin getSkin() {
            return real.getSkin();
        }

        @Override
        public boolean isModelPartShown(PlayerModelPart part) {
            return real.isModelPartShown(part);
        }

        @Override
        public boolean shouldShowName() {
            return false;
        }
    }

    /** Draws a player in the stance of the score. */
    private static final class Drawer extends PlayerRenderer {
        private Baton.@Nullable Stance stance;

        private Drawer(EntityRendererProvider.Context context, boolean slim) {
            super(context, slim);
            model = new Body(context.bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER), slim, this);
        }

        @Override
        public void render(AbstractClientPlayer player, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
            if (player instanceof Double it) stance = it.baton.at(ClipDirector.time(partialTick) - it.lead);
            super.render(player, yaw, partialTick, pose, buffers, light);
        }

        @Override
        protected void setupRotations(AbstractClientPlayer player, PoseStack pose, float bob, float yaw, float partialTick, float scale) {
            super.setupRotations(player, pose, bob, yaw, partialTick, scale);
            if (stance == null) return;
            pose.mulPose(Axis.YP.rotationDegrees((float) stance.turn()));
            pose.mulPose(Axis.XP.rotationDegrees((float) -stance.lean()));
            pose.mulPose(Axis.ZP.rotationDegrees((float) stance.sway()));
        }
    }

    private static final class Body extends PlayerModel<AbstractClientPlayer> {
        private final Drawer drawer;

        private Body(ModelPart root, boolean slim, Drawer drawer) {
            super(root, slim);
            this.drawer = drawer;
        }

        @Override
        public void setupAnim(AbstractClientPlayer player, float walk, float speed, float age, float yaw, float pitch) {
            super.setupAnim(player, walk, speed, age, yaw, pitch);
            Baton.Stance stance = drawer.stance;
            if (stance == null) return;
            head.setRotation(radians(stance.nod()), radians(-stance.look()), 0);
            arm(rightArm, stance.right(), 1);
            arm(leftArm, stance.left(), -1);
            rightLeg.setRotation(-0.1F, 0.12F, 0.05F);
            leftLeg.setRotation(0.1F, -0.12F, -0.05F);
            hat.copyFrom(head);
            rightSleeve.copyFrom(rightArm);
            leftSleeve.copyFrom(leftArm);
            rightPants.copyFrom(rightLeg);
            leftPants.copyFrom(leftLeg);
        }

        private static void arm(ModelPart part, Baton.Arm arm, int side) {
            part.setRotation(radians(-arm.raise()), side * radians(arm.out()), 0);
        }

        private static float radians(double degrees) {
            return (float) degrees * Mth.DEG_TO_RAD;
        }

        @Override
        public void translateToHand(HumanoidArm side, PoseStack pose) {
            super.translateToHand(side, pose);
            if (drawer.stance == null) return;
            Baton.Arm arm = side == HumanoidArm.RIGHT ? drawer.stance.right() : drawer.stance.left();
            pose.translate(0, 0.625F, 0);
            pose.mulPose(Axis.XP.rotationDegrees(GRIP + (float) arm.wrist()));
            pose.translate(0, -0.625F, 0);
        }
    }

    @EventBusSubscriber(modid = CreateHornsShowcaseMod.MOD_ID, value = Dist.CLIENT)
    static final class Hooks {
        private Hooks() {}

        @SubscribeEvent
        static void onPlayerRender(RenderPlayerEvent.Pre event) {
            if (!(event.getEntity() instanceof Double it) || event.getRenderer() instanceof Drawer) return;
            Drawer drawer = it.getSkin().model() == PlayerSkin.Model.SLIM ? slim : regular;
            if (drawer == null) return;
            event.setCanceled(true);
            drawer.render(it, it.yBodyRot, event.getPartialTick(), event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight());
        }

        @SubscribeEvent
        static void onClientTick(ClientTickEvent.Post event) {
            if (player != null && !ClipDirector.playing()) leave();
        }
    }

    @EventBusSubscriber(modid = CreateHornsShowcaseMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    static final class Setup {
        private Setup() {}

        @SubscribeEvent
        static void onRenderers(EntityRenderersEvent.AddLayers event) {
            regular = new Drawer(event.getContext(), false);
            slim = new Drawer(event.getContext(), true);
        }
    }
}
