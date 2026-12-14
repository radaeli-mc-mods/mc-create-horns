package com.radaeli.create_horns.client;

import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;

import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.actors.trainControls.ControlsHandler;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.foundation.utility.ControlsUtil;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.compat.VehicleHornSessions;
import com.radaeli.create_horns.compat.network.TrainWhistlePayload;
import com.radaeli.create_horns.compat.network.VehicleHornPayload;

/**
 * Client inputs for horns on vehicles:
 * <ul>
 *   <li>The vehicle horn key (default {@code H}, rebindable, category of the mod): while seated at Create
 *       train/contraption controls or on a seat of a Sable sublevel, holding it holds every horn of the vehicle.</li>
 *   <li>The train whistle: the same input Create uses to honk its Steam Whistle (sprint key while at train
 *       controls), re-sent every 5 ticks while held and released on key up, like Create's {@code TrainHUD}.</li>
 * </ul>
 * The server validates the seat; the client only avoids sending packets when the player is clearly not seated.
 */
public final class VehicleHornKeys {
    public static final String CATEGORY = "key.categories." + CreateHorns.MOD_ID;
    public static final KeyMapping VEHICLE_HORN = new KeyMapping("key." + CreateHorns.MOD_ID + ".vehicle_horn",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, CATEGORY);

    private static boolean hornHeld;
    private static int hornCooldown;
    private static @Nullable UUID whistleTrain;
    private static int whistleCooldown;

    private VehicleHornKeys() {}

    @EventBusSubscriber(modid = CreateHorns.MOD_ID, value = Dist.CLIENT)
    public static final class Registration {
        private Registration() {}

        @SubscribeEvent
        public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
            event.register(VEHICLE_HORN);
        }
    }

    @EventBusSubscriber(modid = CreateHorns.MOD_ID, value = Dist.CLIENT)
    public static final class Ticker {
        private Ticker() {}

        @SubscribeEvent
        public static void onClientTick(ClientTickEvent.Post event) {
            tick();
        }
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.getConnection() == null) {
            hornHeld = false;
            whistleTrain = null;
            return;
        }
        AbstractContraptionEntity controlled = ControlsHandler.getContraption();
        tickVehicleKey(player, controlled);
        tickWhistle(mc, controlled);
    }

    private static void tickVehicleKey(LocalPlayer player, @Nullable AbstractContraptionEntity controlled) {
        boolean seated = controlled != null || player.isPassenger();
        boolean down = seated && mc().screen == null && VEHICLE_HORN.isDown();
        int contraptionId = controlled == null ? -1 : controlled.getId();
        if (down) {
            if (!hornHeld || --hornCooldown <= 0) {
                PacketDistributor.sendToServer(new VehicleHornPayload(true, contraptionId));
                hornCooldown = VehicleHornSessions.KEEPALIVE_TICKS;
            }
            hornHeld = true;
        } else if (hornHeld) {
            PacketDistributor.sendToServer(new VehicleHornPayload(false, contraptionId));
            hornHeld = false;
        }
    }

    /** Mirrors {@code TrainHUD#tick}: sprint key at train controls, honk packet every 5 ticks, release on key up. */
    private static void tickWhistle(Minecraft mc, @Nullable AbstractContraptionEntity controlled) {
        UUID train = controlled instanceof CarriageContraptionEntity carriage ? carriage.trainId : null;
        boolean pressed = train != null && ControlsUtil.isActuallyPressed(mc.options.keySprint);
        if (pressed) {
            if (whistleTrain == null || !whistleTrain.equals(train) || --whistleCooldown <= 0) {
                PacketDistributor.sendToServer(new TrainWhistlePayload(train, true));
                whistleCooldown = VehicleHornSessions.KEEPALIVE_TICKS;
            }
            whistleTrain = train;
        } else if (whistleTrain != null) {
            PacketDistributor.sendToServer(new TrainWhistlePayload(whistleTrain, false));
            whistleTrain = null;
        }
    }

    private static Minecraft mc() {
        return Minecraft.getInstance();
    }
}
