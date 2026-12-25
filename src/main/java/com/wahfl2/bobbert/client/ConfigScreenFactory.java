package com.wahfl2.bobbert.client;

import net.minecraft.client.gui.GuiScreen;

import com.gtnewhorizon.gtnhlib.config.SimpleGuiFactory;

/** Named in {@link com.wahfl2.bobbert.Bobbert}, for the Config button in the mod list. */
public class ConfigScreenFactory implements SimpleGuiFactory {

    @Override
    public Class<? extends GuiScreen> mainConfigGuiClass() {
        return ConfigScreen.class;
    }
}
