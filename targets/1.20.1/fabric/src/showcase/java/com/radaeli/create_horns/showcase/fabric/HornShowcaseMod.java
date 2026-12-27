package com.radaeli.create_horns.showcase.fabric;

import java.util.List;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import com.radaeli.create_horns.showcase.clip.ClipCommand;
import com.radaeli.create_horns.showcase.clip.ClipDirector;
import com.radaeli.create_horns.showcase.clip.ClipRehearsal;
import com.radaeli.create_horns.showcase.clip.Clips;

public final class HornShowcaseMod implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) ->
                ClipCommand.register(dispatcher, List.of(Clips.PORT_FABRIC)));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            ClipDirector.tick(pos -> mc.levelRenderer.isChunkCompiled(pos));
            ClipRehearsal.tick(ClipDirector::playing);
        });
    }
}
