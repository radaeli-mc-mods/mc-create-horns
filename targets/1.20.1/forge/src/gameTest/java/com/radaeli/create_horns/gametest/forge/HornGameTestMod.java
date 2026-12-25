package com.radaeli.create_horns.gametest.forge;

import java.io.File;
import java.util.List;

import javax.xml.parsers.ParserConfigurationException;

import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GlobalTestReporter;
import net.minecraft.gametest.framework.JUnitLikeTestReporter;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.gametest.GameTestHolder;

import com.radaeli.create_horns.gametest.HornGameTests;
import com.radaeli.create_horns.gametest.client.ClientTests;

@Mod("create_horns_gametest")
@GameTestHolder("create_horns_gametest")
public final class HornGameTestMod {
    public HornGameTestMod() throws ParserConfigurationException {
        String report = System.getProperty("create_horns.gameTestReport");
        if (report != null) GlobalTestReporter.replaceWith(new JUnitLikeTestReporter(new File(report)));
        if (FMLEnvironment.dist == Dist.CLIENT) ClientTests.start();
    }

    @GameTestGenerator
    public static List<TestFunction> all() {
        return HornGameTests.all();
    }
}
