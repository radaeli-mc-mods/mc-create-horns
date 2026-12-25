package com.radaeli.create_horns.client.tuning;

import java.util.List;

import com.simibubi.create.CreateClient;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.content.HornBlock;
import com.radaeli.create_horns.content.HornBlockEntity;

/** Tells whoever points a Wrench at a horn how it is tuned, where Create shows the tips of its value panels. */
@EventBusSubscriber(modid = CreateHorns.MOD_ID, value = Dist.CLIENT)
final class TuningHint {
    private TuningHint() {}

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        List<MutableComponent> hint = hint(Minecraft.getInstance());
        if (!hint.isEmpty()) CreateClient.VALUE_SETTINGS_HANDLER.showHoverTip(hint);
    }

    static List<MutableComponent> hint(Minecraft mc) {
        if (mc.level == null || mc.player == null || !(mc.hitResult instanceof BlockHitResult hit)
                || !mc.player.getMainHandItem().is(HornBlock.WRENCHES)
                || !(mc.level.getBlockEntity(hit.getBlockPos()) instanceof HornBlockEntity horn)) return List.of();
        HornDefinition definition = horn.definition();
        if (definition == null || !definition.isTunable()) return List.of();
        return List.of(horn.tuningText(definition), Component.translatable("create_horns.tuning.edit"));
    }
}
