package com.radaeli.create_horns.showcase.symphony;

import java.util.UUID;
import java.util.function.DoubleFunction;

import com.simibubi.create.AllItems;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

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
 * The player who conducts, with a stick in each hand. The real one is behind the camera, so this is a double that only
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

    /** @param acts what to do at a time of the clip, in ticks */
    static void enter(Minecraft mc, DoubleFunction<Act> acts) {
        leave();
        if (mc.level == null || mc.player == null) return;
        player = new Double(mc.level, mc.player, acts);
        player.setId(ID);
        player.follow();
        mc.level.addEntity(player);
    }

    static void leave() {
        if (player != null && player.level() instanceof ClientLevel level) level.removeEntity(ID, Entity.RemovalReason.DISCARDED);
        player = null;
    }

    private static final class Double extends RemotePlayer {
        private final LocalPlayer real;
        private final DoubleFunction<Act> acts;
        private Act.@Nullable Prop prop;

        private Double(ClientLevel level, LocalPlayer real, DoubleFunction<Act> acts) {
            super(level, new GameProfile(UUID.randomUUID(), "Conductor"));
            this.real = real;
            this.acts = acts;
        }

        private Act act(float partialTick) {
            return acts.apply(ClipDirector.time(partialTick));
        }

        /** The place of the entity, for its light and shadow, and what is in its hands. */
        private void follow() {
            Act before = act(0), now = act(1);
            setPos(now.feet());
            xo = xOld = before.feet().x;
            yo = yOld = before.feet().y;
            zo = zOld = before.feet().z;
            setYRot(180);
            yRotO = yHeadRot = yHeadRotO = yBodyRot = yBodyRotO = 180;
            if (now.prop() == prop) return;
            prop = now.prop();
            ItemStack stick = prop == Act.Prop.STICKS ? new ItemStack(Items.STICK) : ItemStack.EMPTY;
            setItemInHand(InteractionHand.MAIN_HAND, prop == Act.Prop.WRENCH ? AllItems.WRENCH.asStack() : stick);
            setItemInHand(InteractionHand.OFF_HAND, stick.copy());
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

    /** Draws a player in the middle of an act. */
    private static final class Drawer extends PlayerRenderer {
        private @Nullable Act act;

        private Drawer(EntityRendererProvider.Context context, boolean slim) {
            super(context, slim);
            model = new Body(context.bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER), slim, this);
        }

        @Override
        public void render(AbstractClientPlayer player, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
            if (player instanceof Double it) act = it.act(partialTick);
            super.render(player, yaw, partialTick, pose, buffers, light);
        }

        @Override
        protected void setupRotations(AbstractClientPlayer player, PoseStack pose, float bob, float yaw, float partialTick, float scale) {
            super.setupRotations(player, pose, bob, act == null ? yaw : (float) act.yaw(), partialTick, scale);
            if (act == null) return;
            Baton.Stance stance = act.stance();
            pose.mulPose(Axis.YP.rotationDegrees((float) stance.turn()));
            pose.mulPose(Axis.XP.rotationDegrees((float) -stance.lean()));
            pose.mulPose(Axis.ZP.rotationDegrees((float) stance.sway()));
        }
    }

    private static final class Body extends PlayerModel<AbstractClientPlayer> {
        private static final float HIPS = 12;

        private final Drawer drawer;

        private Body(ModelPart root, boolean slim, Drawer drawer) {
            super(root, slim);
            this.drawer = drawer;
        }

        @Override
        public void setupAnim(AbstractClientPlayer player, float walk, float speed, float age, float yaw, float pitch) {
            super.setupAnim(player, walk, speed, age, yaw, pitch);
            Act act = drawer.act;
            if (act == null) return;
            Baton.Stance stance = act.stance();
            head.setRotation(radians(stance.nod()), radians(-stance.look()), 0);
            float bow = radians(act.bow());
            arm(rightArm, stance.right(), 1, bow);
            arm(leftArm, stance.left(), -1, bow);
            body.xRot = bow;
            for (ModelPart part : new ModelPart[] {head, body, rightArm, leftArm}) bend(part, bow);
            float still = 1 - (float) act.pace(), step = 0.6F * (float) (act.pace() * act.stride());
            rightLeg.setRotation(-0.1F * still + step, 0.12F * still, 0.05F * still);
            leftLeg.setRotation(0.1F * still - step, -0.12F * still, -0.05F * still);
            hat.copyFrom(head);
            jacket.copyFrom(body);
            rightSleeve.copyFrom(rightArm);
            leftSleeve.copyFrom(leftArm);
            rightPants.copyFrom(rightLeg);
            leftPants.copyFrom(leftLeg);
        }

        /** The arm belongs to the upper body, so it bends with it. */
        private static void arm(ModelPart part, Baton.Arm arm, int side, float bow) {
            Vector3f angles = new Quaternionf().rotationX(bow).rotateY(side * radians(arm.out())).rotateX(radians(-arm.raise())).getEulerAnglesZYX(new Vector3f());
            part.setRotation(angles.x, angles.y, angles.z);
        }

        /** Takes a part of the upper body around the hips. The game puts back its height before each picture, but not its depth. */
        private static void bend(ModelPart part, float bow) {
            float up = HIPS - part.y;
            part.y = HIPS - up * Mth.cos(bow);
            part.z = -up * Mth.sin(bow);
        }

        private static float radians(double degrees) {
            return (float) degrees * Mth.DEG_TO_RAD;
        }

        @Override
        public void translateToHand(HumanoidArm side, PoseStack pose) {
            super.translateToHand(side, pose);
            if (drawer.act == null) return;
            Baton.Stance stance = drawer.act.stance();
            Baton.Arm arm = side == HumanoidArm.RIGHT ? stance.right() : stance.left();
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
            if (player == null) return;
            if (ClipDirector.playing()) player.follow();
            else leave();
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
