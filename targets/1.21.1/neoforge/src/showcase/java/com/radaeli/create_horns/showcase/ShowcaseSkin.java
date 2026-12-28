package com.radaeli.create_horns.showcase;

import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;

/** What the player of this client wears in the showcase. The game started by Gradle has no account to take a skin from. */
public final class ShowcaseSkin {
    public static final PlayerSkin SKIN = new PlayerSkin(
            ResourceLocation.fromNamespaceAndPath(CreateHornsShowcaseMod.MOD_ID, "textures/entity/player/radaeli.png"),
            null, null, null, PlayerSkin.Model.SLIM, true);

    private ShowcaseSkin() {}
}
