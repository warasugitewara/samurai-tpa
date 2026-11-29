package com.warasugitewara.samuraitpa;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.IExtensionPoint;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(SamuraiTPA.MOD_ID)
public final class SamuraiTPA {
    public static final String MOD_ID = "samuraitpa";

    public SamuraiTPA(FMLJavaModLoadingContext context) {
        // サーバー専用: クライアント側に MOD が無くても接続できるようにする
        context.registerExtensionPoint(IExtensionPoint.DisplayTest.class,
                () -> new IExtensionPoint.DisplayTest(() -> IExtensionPoint.DisplayTest.IGNORESERVERONLY, (a, b) -> true));
        context.registerConfig(ModConfig.Type.SERVER, TpaConfig.SPEC);

        MinecraftForge.EVENT_BUS.addListener(TpaCommands::register);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, TpaManager::onLivingHurt);
        MinecraftForge.EVENT_BUS.addListener(TpaManager::onServerTick);
        MinecraftForge.EVENT_BUS.addListener(TpaManager::onPlayerLoggedOut);
        MinecraftForge.EVENT_BUS.addListener(TpaManager::onServerStopped);
    }
}
