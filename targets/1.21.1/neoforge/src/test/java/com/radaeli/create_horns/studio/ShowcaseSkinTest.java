package com.radaeli.create_horns.studio;

import java.awt.image.BufferedImage;
import java.io.InputStream;

import javax.imageio.ImageIO;

import net.minecraft.client.resources.PlayerSkin;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.radaeli.create_horns.showcase.ShowcaseSkin;

import static org.junit.jupiter.api.Assertions.*;

class ShowcaseSkinTest {
    @Test
    @DisplayName("The skin of the player is in the showcase, and its arms are as wide as the model says")
    void skin() throws Exception {
        var texture = ShowcaseSkin.SKIN.texture();
        try (InputStream file = ShowcaseSkin.class.getResourceAsStream("/assets/" + texture.getNamespace() + "/" + texture.getPath())) {
            assertNotNull(file, texture.toString());
            BufferedImage image = ImageIO.read(file);
            assertEquals(64, image.getWidth());
            assertEquals(64, image.getHeight());
            // slim arms leave the last two columns of a wide one empty
            boolean slim = image.getRGB(54, 25) >>> 24 == 0 && image.getRGB(46, 57) >>> 24 == 0;
            assertEquals(slim ? PlayerSkin.Model.SLIM : PlayerSkin.Model.WIDE, ShowcaseSkin.SKIN.model());
        }
    }
}
