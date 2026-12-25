package com.wahfl2.bobbert.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.profiler.Profiler;
import net.minecraft.util.Timer;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.wahfl2.bobbert.chunk.ChunkSpreader;
import com.wahfl2.bobbert.chunk.FakeChunkManager;
import com.wahfl2.bobbert.chunk.ServerId;
import com.wahfl2.bobbert.ext.IChunkProviderClient;

@Mixin(Minecraft.class)
public class MinecraftMixin {

    @Final
    @Shadow
    public Profiler mcProfiler;

    @Shadow
    public WorldClient theWorld;

    @Shadow
    public GameSettings gameSettings;

    @Shadow
    private Timer timer;

    @Unique
    private long bobbert$lastUpdate;

    @Inject(
        method = "loadWorld(Lnet/minecraft/client/multiplayer/WorldClient;Ljava/lang/String;)V",
        at = @At("HEAD"))
    private void bobbyLeaveWorld(WorldClient world, String message, CallbackInfo ci) {
        if (world == null) {
            ChunkSpreader.clear();
            FakeChunkManager.closeCurrent();
            ServerId.set(null);
        }
    }

    @Inject(
        method = "loadWorld(Lnet/minecraft/client/multiplayer/WorldClient;Ljava/lang/String;)V",
        at = @At("RETURN"))
    private void bobbert$afterSwitch(WorldClient world, String message, CallbackInfo ci) {
        FakeChunkManager.dropLast();
    }

    @Inject(method = "runGameLoop", at = @At(value = "CONSTANT", args = "stringValue=tick"))
    private void bobbyUpdate(CallbackInfo ci) {
        ChunkSpreader.onFrame(timer.elapsedTicks > 0, timer.renderPartialTicks);
        if (theWorld == null) {
            return;
        }
        FakeChunkManager bobbyChunkManager = ((IChunkProviderClient) theWorld.getChunkProvider())
            .chunkbert$getChunkManager();
        if (bobbyChunkManager == null) {
            return;
        }

        mcProfiler.startSection("bobbyUpdate");

        int maxFps = gameSettings.limitFramerate;
        boolean unlimited = maxFps <= 0 || maxFps >= GameSettings.Options.FRAMERATE_LIMIT.getValueMax();
        long frameTime = 1_000_000_000L / (unlimited ? 120 : maxFps);
        // Arbitrarily choosing 1/4 of frame time as our max budget, that way we're hopefully not noticeable.
        long now = System.nanoTime();
        // In a frame that is long anyway, as after joining, a tenth more is not noticeable either
        long lastFrame = Math.min(now - bobbert$lastUpdate, 500_000_000L);
        bobbert$lastUpdate = now;
        long timeLimit = now + Math.max(frameTime / 4, lastFrame / 10);
        bobbyChunkManager.update(() -> System.nanoTime() - timeLimit < 0);

        mcProfiler.endSection();
    }
}
