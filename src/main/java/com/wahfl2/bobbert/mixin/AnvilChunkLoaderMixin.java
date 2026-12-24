package com.wahfl2.bobbert.mixin;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import net.minecraft.world.chunk.storage.AnvilChunkLoader;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.wahfl2.bobbert.chunk.FakeChunkStorage;

/** The cache writes the blocks of a chunk on its own thread. Tile entities are not safe there, entities not wanted. */
@Mixin(AnvilChunkLoader.class)
public class AnvilChunkLoaderMixin {

    @Unique
    private static final List<?>[] bobbert$NO_ENTITIES = {};

    @ModifyExpressionValue(
        method = "writeChunkToNBT",
        at = @At(value = "FIELD", target = "Lnet/minecraft/world/chunk/Chunk;entityLists:[Ljava/util/List;"))
    private List<?>[] bobbert$noEntities(List<?>[] entityLists) {
        return (Object) this instanceof FakeChunkStorage ? bobbert$NO_ENTITIES : entityLists;
    }

    @ModifyExpressionValue(
        method = "writeChunkToNBT",
        at = @At(value = "FIELD", target = "Lnet/minecraft/world/chunk/Chunk;chunkTileEntityMap:Ljava/util/Map;"))
    private Map<?, ?> bobbert$noTileEntities(Map<?, ?> tileEntities) {
        return (Object) this instanceof FakeChunkStorage ? Collections.emptyMap() : tileEntities;
    }
}
