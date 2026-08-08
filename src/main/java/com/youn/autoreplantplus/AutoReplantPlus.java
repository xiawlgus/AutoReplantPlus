package com.youn.autoreplantplus;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;

@Mod(AutoReplantPlus.MODID)
public class AutoReplantPlus
{
    public static final String MODID = "autoreplantplus";

    public AutoReplantPlus()
    {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        CropUtil.init();
        MinecraftForge.EVENT_BUS.register(new CropHarvestHandler());
    }
}
