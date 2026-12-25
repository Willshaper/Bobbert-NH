package com.wahfl2.bobbert.mixin;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.wahfl2.bobbert.ext.SpriteExt;

@Mixin(TextureAtlasSprite.class)
public class TextureAtlasSpriteMixin implements SpriteExt {

    @Shadow
    @Final
    private String iconName;

    @Unique
    private boolean bobbert$betterFoliage;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void bobbert$checkOwner(CallbackInfo ci) {
        bobbert$betterFoliage = iconName != null && iconName.startsWith("betterfoliage");
    }

    @Override
    public boolean bobbert$isBetterFoliage() {
        return bobbert$betterFoliage;
    }
}
