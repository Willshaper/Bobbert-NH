package com.wahfl2.bobbert.mixin;

import net.minecraft.client.settings.GameSettings;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.wahfl2.bobbert.RenderDistance;

@Mixin(GameSettings.class)
public class GameSettingsMixin {

    /** The limit of the slider. It has to be set this early: other mods size their tables by it when they load. */
    @ModifyArg(
        method = "<init>(Lnet/minecraft/client/Minecraft;Ljava/io/File;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/settings/GameSettings$Options;setValueMax(F)V"))
    private float bobbert$raiseMaximum(float max) {
        return RenderDistance.raiseMaximum(max);
    }

    /** Servers never see more than they would without this mod. */
    @ModifyExpressionValue(
        method = "sendSettingsToServer",
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/client/settings/GameSettings;renderDistanceChunks:I"))
    private int bobbert$limitSent(int distance) {
        return RenderDistance.limit(distance);
    }
}
