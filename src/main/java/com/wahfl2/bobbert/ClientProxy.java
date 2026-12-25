package com.wahfl2.bobbert;

import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.common.MinecraftForge;

import com.wahfl2.bobbert.client.InfoCommand;

import cpw.mods.fml.common.event.FMLPreInitializationEvent;

public class ClientProxy extends CommonProxy {

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        Bobbert.LOG.info("Hello from Bobbert! " + Tags.VERSION);
        MinecraftForge.EVENT_BUS.register(Bobbert.INSTANCE);
        ClientCommandHandler.instance.registerCommand(new InfoCommand());

        RenderDistance.loadConfig();
    }
}
