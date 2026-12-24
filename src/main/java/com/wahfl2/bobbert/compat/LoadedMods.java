package com.wahfl2.bobbert.compat;

public class LoadedMods {
    private static Boolean multipart;

    public static boolean isMultipartLoaded() {
        if (multipart == null) {
            multipart = cpw.mods.fml.common.Loader.isModLoaded("ForgeMultipart");
        }
        return multipart;
    }

    public static boolean ANGELICA;

    static {
        try {
            Class.forName("com.gtnewhorizons.angelica.loading.AngelicaTweaker");
            ANGELICA = true;
        } catch (NoClassDefFoundError | ClassNotFoundException ignored) {
        }
    }
}
