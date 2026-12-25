package com.wahfl2.bobbert.mixin.angelica;

import java.util.Collection;
import java.util.function.Function;

import org.embeddedt.embeddium.impl.util.collections.quadtree.QuadTree;
import org.embeddedt.embeddium.impl.util.collections.quadtree.Rect2i;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.wahfl2.bobbert.client.SpriteTable;

/** Angelica looks up the sprite of every face it builds in this tree, which took a third of the time. */
@Mixin(value = QuadTree.class, remap = false)
public class AngelicaQuadTreeMixin {

    /** Only on the whole tree, not on its branches. */
    @Unique
    private SpriteTable bobbert$table;

    @Inject(
        method = "<init>(Lorg/embeddedt/embeddium/impl/util/collections/quadtree/Rect2i;ILjava/util/Collection;Ljava/util/function/Function;)V",
        at = @At("RETURN"))
    private void bobbert$createTable(Rect2i atlas, int minSize, Collection<Object> sprites,
        Function<Object, Rect2i> area, CallbackInfo ci) {
        if (!sprites.isEmpty()) bobbert$table = SpriteTable.create(atlas, sprites, area);
    }

    @Inject(method = "find", at = @At("HEAD"), cancellable = true)
    private void bobbert$findInTable(int x, int y, CallbackInfoReturnable<Object> cir) {
        if (bobbert$table == null) return;
        Object sprite = bobbert$table.find(x, y);
        if (sprite != null) cir.setReturnValue(sprite);
    }
}
