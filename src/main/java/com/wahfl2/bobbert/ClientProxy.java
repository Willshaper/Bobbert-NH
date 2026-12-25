package com.wahfl2.bobbert;

import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.common.MinecraftForge;

import com.wahfl2.bobbert.client.DistanceSteadier;
import com.wahfl2.bobbert.client.InfoCommand;
import com.wahfl2.bobbert.compat.LoadedMods;

import cpw.mods.fml.common.event.FMLPreInitializationEvent;

public class ClientProxy extends CommonProxy {

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        Bobbert.LOG.info("Hello from Bobbert! " + Tags.VERSION);
        MinecraftForge.EVENT_BUS.register(Bobbert.INSTANCE);
        if (LoadedMods.ANGELICA) MinecraftForge.EVENT_BUS.register(new DistanceSteadier());
        ClientCommandHandler.instance.registerCommand(new InfoCommand());

        RenderDistance.loadConfig();
    }
}
