package com.radaeli.create_horns.content.contraption;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;

import com.simibubi.create.api.behaviour.interaction.MovingInteractionBehaviour;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornNote;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornTrigger;
import com.radaeli.create_horns.api.HornsApi;
import com.radaeli.create_horns.compat.create.ContraptionHorns;
import com.radaeli.create_horns.config.HornsServerConfig;
import com.radaeli.create_horns.content.HornBlock;
import com.radaeli.create_horns.content.LargeHornBlock;

/**
 * Right-click on a horn riding a contraption or train: a short tap, like on a placed block (PRD §4.1). With the
 * Wrench (not sneaking) it cycles the note stored in the contraption, so the tuning travels with the vehicle.
 */
public class HornMovingInteraction extends MovingInteractionBehaviour {
    private static final Map<HornSource, Long> LAST_CLICK = new HashMap<>();

    @Override
    public boolean handlePlayerInteraction(Player player, InteractionHand hand, BlockPos localPos, AbstractContraptionEntity entity) {
        StructureBlockInfo clicked = ContraptionHorns.blockInfo(entity, localPos);
        if (clicked == null) return false;
        boolean wrench = player.getItemInHand(hand).is(HornBlock.WRENCHES);
        if (wrench && player.isShiftKeyDown()) return false;
        BlockState clickedState = clicked.state();
        BlockPos controllerPos = clickedState.getBlock() instanceof LargeHornBlock ? LargeHornBlock.backPos(localPos, clickedState) : localPos;
        StructureBlockInfo info = ContraptionHorns.blockInfo(entity, controllerPos);
        HornDefinition def = info == null ? null : ContraptionHorns.definition(info.state());
        if (def == null) return false;
        if (!(entity.level() instanceof ServerLevel level)) return true;

        HornSource source = ContraptionHorns.source(entity, controllerPos);
        int note = ContraptionHorns.note(info.nbt(), def);
        if (wrench) {
            note = (note + 1) % def.notes().size();
            CompoundTag nbt = info.nbt() == null ? new CompoundTag() : info.nbt().copy();
            nbt.putInt("Note", note);
            setContraptionBlockData(entity, controllerPos, new StructureBlockInfo(controllerPos, info.state(), nbt));
            HornNote selected = def.note(note);
            player.displayClientMessage(Component.translatable("create_horns.message.note",
                    Component.translatable("create_horns.note." + selected.key()), note + 1, def.notes().size()), true);
            if (!HornsApi.isActive(level, source)) {
                HornsApi.start(level, source, entity.toGlobalVector(controllerPos.getCenter(), 1f), def.id(), note, HornTrigger.PREVIEW);
            }
            return true;
        }

        long now = level.getGameTime();
        int cooldown = HornsServerConfig.SPEC.isLoaded() ? HornsServerConfig.CLICK_COOLDOWN_TICKS.get() : 4;
        Long last = LAST_CLICK.get(source);
        if (last != null && now - last < cooldown && now >= last) return true;
        if (LAST_CLICK.size() > 256) LAST_CLICK.clear();
        LAST_CLICK.put(source, now);
        HornsApi.start(level, source, entity.toGlobalVector(controllerPos.getCenter(), 1f), def.id(), note, HornTrigger.CLICK);
        return true;
    }
}
