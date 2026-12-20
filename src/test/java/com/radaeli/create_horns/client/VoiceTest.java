package com.radaeli.create_horns.client;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.radaeli.create_horns.api.*;
import com.radaeli.create_horns.client.render.HornParticles;
import com.radaeli.create_horns.client.sound.HornSoundInstance;
import com.radaeli.create_horns.network.HornStartPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static com.radaeli.create_horns.api.HornPhase.*;
import static com.radaeli.create_horns.registry.HornDefinitions.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class VoiceTest {
    @Test
    void crossfadeAndRelease() {
        var mc = mock(Minecraft.class);
        var sounds = mock(SoundManager.class);
        when(mc.getSoundManager()).thenReturn(sounds);
        List<HornSoundInstance> clips = new ArrayList<>();
        doAnswer(call -> {
            HornSoundInstance clip = call.getArgument(0);
            clip.resolve(sounds);
            clips.add(clip);
            return null;
        }).when(sounds).play(any(HornSoundInstance.class));
        when(sounds.isActive(any())).thenAnswer(call -> !((HornSoundInstance)call.getArgument(0)).isStopped());
        try (var minecraft = mockStatic(Minecraft.class); var particles = mockStatic(HornParticles.class)) {
            minecraft.when(Minecraft::getInstance).thenReturn(mc);
            var h = SCOOTER_BEEP;
            var start = new HornStartPayload(HornSource.fixed(UUID.randomUUID()), h.id(), Vec3.ZERO, 1, 1, ATTACK, 0, 32, 1, false);
            var voice = new HornVoice(h, start, 0);
            voice.begin(null, Vec3.ZERO);
            assertEquals(.85f, voice.gain());
            for (int i = 1; i <= 3; i++) voice.tick(null, Vec3.ZERO, i);
            assertEquals(SUSTAIN, voice.state().phase());
            assertEquals(2, clips.size());
            var attack = clips.getFirst();
            var loop = clips.getLast();
            assertEquals(h.soundId("start"), attack.getLocation());
            assertEquals(h.soundId("loop"), loop.getLocation());
            assertTrue(loop.isLooping());
            for (int i = 1; i <= 3; i++) {
                attack.tick();
                loop.tick();
                assertEquals(.85, Math.hypot(attack.getVolume(), loop.getVolume()), .0001);
            }
            assertEquals(0, attack.getVolume());
            voice.onServerPhase(RELEASE, 6);
            var end = clips.getLast();
            assertEquals(h.soundId("end"), end.getLocation());
            assertFalse(end.isLooping());
            assertTrue(loop.isFading());
            for (int i = 7; i <= 11; i++) {
                clips.forEach(HornSoundInstance::tick);
                voice.tick(null, Vec3.ZERO, i);
            }
            assertTrue(loop.isStopped());
            end.stopNow();
            voice.tick(null, Vec3.ZERO, 12);
            assertTrue(voice.isFinished());
            assertEquals(IDLE, voice.state().phase());
        }
    }
}
