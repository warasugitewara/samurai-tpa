package com.warasugitewara.samuraitpa;

import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

@Mod(SamuraiTPA.MOD_ID)
public final class SamuraiTPA {
    public static final String MOD_ID = "samuraitpa";

    public SamuraiTPA(ModContainer container) {
        // サーバー専用: ブロック・アイテム・ネットワークペイロード等を一切登録しないため、
        // バニラクライアントも接続できる。
        container.registerConfig(ModConfig.Type.SERVER, TpaConfig.SPEC);

        NeoForge.EVENT_BUS.addListener(TpaCommands::register);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, TpaManager::onLivingDamage);
        NeoForge.EVENT_BUS.addListener(TpaManager::onServerTick);
        NeoForge.EVENT_BUS.addListener(TpaManager::onPlayerLoggedOut);
        NeoForge.EVENT_BUS.addListener(TpaManager::onServerStopped);
    }
}
