package com.wahfl2.bobbert.compat;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.gtnewhorizon.gtnhmixins.ILateMixinLoader;
import com.gtnewhorizon.gtnhmixins.LateMixin;

/** Mixins into normal mods, which are not there yet when the other ones are applied. */
@LateMixin
public class LateMixins implements ILateMixinLoader {

    @Override
    public String getMixinConfig() {
        return "mixins.bobbert.late.json";
    }

    @Override
    public List<String> getMixins(Set<String> loadedMods) {
        List<String> mixins = new ArrayList<>();
        if (loadedMods.contains("wayfarmap")) mixins.add("WayfarersMapMixin");
        if (loadedMods.contains("serverutilities")) mixins.add("ServerUtilitiesMixin");
        if (loadedMods.contains("hydroenergy")) mixins.add("HydroEnergyMixin");
        if (loadedMods.contains("DraconicEvolution")) mixins.add("ParticleGeneratorMixin");
        if (loadedMods.contains("BetterFoliage")) {
            mixins.add("BetterFoliageMixin");
            mixins.add("BetterFoliageCacheMixin");
        }
        return mixins;
    }
}
