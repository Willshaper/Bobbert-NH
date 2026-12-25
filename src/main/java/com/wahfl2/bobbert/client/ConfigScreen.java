package com.wahfl2.bobbert.client;

import net.minecraft.client.gui.GuiScreen;

import com.gtnewhorizon.gtnhlib.config.ConfigException;
import com.gtnewhorizon.gtnhlib.config.SimpleGuiConfig;
import com.wahfl2.bobbert.Bobbert;
import com.wahfl2.bobbert.BobbertConfig;

public class ConfigScreen extends SimpleGuiConfig {

    public ConfigScreen(GuiScreen parent) throws ConfigException {
        super(parent, BobbertConfig.class, Bobbert.MODID, Bobbert.NAME);
    }
}
