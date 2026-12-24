package com.wahfl2.bobbert.compat;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import codechicken.lib.packet.PacketCustom;
import codechicken.multipart.MultiPartRegistry;
import codechicken.multipart.MultipartGenerator$;
import codechicken.multipart.TMultiPart;
import codechicken.multipart.TileMultipart;
import codechicken.multipart.handler.MultipartSaveLoad$;
import scala.collection.JavaConversions;

/** Saved multiparts only load as server parts, which cannot be drawn. */
public class MultipartCompat {

    /** Makes the client parts like a server would: from the packet that describes the server parts. */
    public static TileEntity createTile(World world, NBTTagCompound tag) {
        TileMultipart serverTile = loadServerTile(world, tag);
        if (serverTile == null) {
            return null;
        }

        PacketCustom packet = new PacketCustom("bobbert", 1);
        List<TMultiPart> parts = new ArrayList<>();
        for (TMultiPart part : serverTile.jPartList()) {
            MultiPartRegistry.writePartID(packet, part);
            part.writeDesc(packet);
        }
        PacketCustom input = new PacketCustom(packet.getByteBuf());
        for (int i = serverTile.jPartList()
            .size(); i > 0; i--) {
            TMultiPart part = MultiPartRegistry.readPart(input);
            part.readDesc(input);
            parts.add(part);
        }

        TileMultipart tile = MultipartGenerator$.MODULE$
            .generateCompositeTile(null, JavaConversions.asScalaBuffer(parts), true);
        tile.xCoord = serverTile.xCoord;
        tile.yCoord = serverTile.yCoord;
        tile.zCoord = serverTile.zCoord;
        tile.loadParts(JavaConversions.asScalaBuffer(parts));
        tile.setWorldObj(world);
        for (TMultiPart part : parts) {
            part.onWorldJoin();
        }
        tile.internalPartChange(null);
        return tile;
    }

    /** Some parts, like ProjectRed's timers, ask for the world's time while they load. */
    private static TileMultipart loadServerTile(World world, NBTTagCompound tag) {
        MultipartSaveLoad$ loader = MultipartSaveLoad$.MODULE$;
        World previous = loader.loadingWorld();
        loader.loadingWorld_$eq(world);
        try {
            return TileMultipart.createFromNBT(tag);
        } finally {
            loader.loadingWorld_$eq(previous);
        }
    }
}
