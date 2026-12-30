package com.wahfl2.bobbert.mixin;

import java.awt.image.BufferedImage;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.data.AnimationMetadataSection;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.wahfl2.bobbert.BobbertConfig;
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

    /** The smallest texture of all decides how many mipmap levels the game uses, and this empty one has a single pixel. */
    @Inject(method = "loadSprite", at = @At("HEAD"))
    private void bobbert$enlargeEmptyTexture(BufferedImage[] images, AnimationMetadataSection animation,
        boolean anisotropic, CallbackInfo ci) {
        if (BobbertConfig.keepMipmaps && "betterfoliage:empty".equals(iconName) && images[0].getWidth() < 16) {
            images[0] = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        }
    }

    @Override
    public boolean bobbert$isBetterFoliage() {
        return bobbert$betterFoliage;
    }
}
