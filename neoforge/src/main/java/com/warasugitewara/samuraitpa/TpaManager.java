package com.warasugitewara.samuraitpa;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * TPA 申請・クールダウン・PvP 制限の状態とロジック。
 * コマンドとイベントはすべてサーバースレッドで呼ばれるため同期は不要。状態はメモリのみ。
 */
public final class TpaManager {
    public enum Type { TPA, TPAHERE }

    private record Request(UUID requester, String requesterName, UUID target, String targetName,
                           Type type, long createdAt, long expiresAt) {
    }

    /** key = 申請者。申請者 1 人につき有効な申請は 1 件。 */
    private static final Map<UUID, Request> REQUESTS = new HashMap<>();
    /** 申請者のクールダウン終了時刻 (ms)。 */
    private static final Map<UUID, Long> COOLDOWN_UNTIL = new HashMap<>();
    /** 他プレイヤー由来のダメージを最後に受けた時刻 (ms)。 */
    private static final Map<UUID, Long> LAST_PVP_HURT = new HashMap<>();

    private static int tickCounter;

    private TpaManager() {
    }

    // ---- コマンド処理 ----

    public static int request(ServerPlayer requester, ServerPlayer target, Type type) {
        if (requester.getUUID().equals(target.getUUID())) {
            error(requester, "自分自身には申請できません。");
            return 0;
        }
        long now = System.currentTimeMillis();
        long cooldown = remainingSeconds(COOLDOWN_UNTIL.get(requester.getUUID()), now);
        if (cooldown > 0) {
            error(requester, "クールダウン中です。あと " + cooldown + " 秒お待ちください。");
            return 0;
        }
        long pvp = pvpRemainingSeconds(requester.getUUID(), now);
        if (pvp > 0) {
            error(requester, "他プレイヤーから攻撃を受けたため申請できません。あと " + pvp + " 秒お待ちください。");
            return 0;
        }

        Request old = REQUESTS.remove(requester.getUUID());
        if (old != null) {
            info(requester, old.targetName() + " への申請は新しい申請で置き換えられました。");
            ServerPlayer oldTarget = requester.server.getPlayerList().getPlayer(old.target());
            if (oldTarget != null && !old.target().equals(target.getUUID())) {
                info(oldTarget, old.requesterName() + " からの申請は取り消されました。");
            }
        }

        int timeout = TpaConfig.REQUEST_TIMEOUT_SECONDS.get();
        String requesterName = name(requester);
        String targetName = name(target);
        REQUESTS.put(requester.getUUID(), new Request(requester.getUUID(), requesterName, target.getUUID(), targetName,
                type, now, now + timeout * 1000L));

        String label = type == Type.TPA ? "TPA" : "TPAHERE";
        info(requester, targetName + " に " + label + " 申請を送りました（" + timeout + " 秒で期限切れ）。/tpacancel で取り消せます。");

        String detail = type == Type.TPA
                ? "（" + requesterName + " があなたのところへテレポートします）"
                : "（あなたが " + requesterName + " のところへテレポートします）";
        MutableComponent msg = Component.literal(requesterName + " から " + label + " 申請が届きました" + detail + "。")
                .withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" "))
                .append(clickable("[承認]", "/tpaccept " + requesterName, ChatFormatting.GREEN, "クリックで承認（/tpaccept " + requesterName + "）"))
                .append(Component.literal(" "))
                .append(clickable("[拒否]", "/tpdeny " + requesterName, ChatFormatting.RED, "クリックで拒否（/tpdeny " + requesterName + "）"))
                .append(Component.literal("（/tpaccept・/tpdeny でも可。" + timeout + " 秒で期限切れ）").withStyle(ChatFormatting.YELLOW));
        target.sendSystemMessage(prefix().append(msg));
        return 1;
    }

    /** @param from null なら最新の 1 件 */
    public static int accept(ServerPlayer target, ServerPlayer from) {
        long now = System.currentTimeMillis();
        Request r = findIncoming(target.getUUID(), from, now);
        if (r == null) {
            error(target, from != null ? name(from) + " からの有効な申請はありません。" : "承認できる申請はありません。");
            return 0;
        }
        REQUESTS.remove(r.requester());

        ServerPlayer requester = target.server.getPlayerList().getPlayer(r.requester());
        if (requester == null) {
            error(target, r.requesterName() + " はオフラインのため、申請は無効になりました。");
            return 0;
        }

        ServerPlayer mover = r.type() == Type.TPA ? requester : target;
        ServerPlayer destination = r.type() == Type.TPA ? target : requester;

        long pvp = pvpRemainingSeconds(mover.getUUID(), now);
        if (pvp > 0) {
            String msg = name(mover) + " は他プレイヤーから攻撃を受けた直後のため、テレポートを中止しました（あと " + pvp + " 秒）。";
            error(target, msg);
            error(requester, msg);
            return 0;
        }

        mover.teleportTo(destination.serverLevel(), destination.getX(), destination.getY(), destination.getZ(),
                destination.getYRot(), destination.getXRot());

        COOLDOWN_UNTIL.put(requester.getUUID(), now + TpaConfig.COOLDOWN_SECONDS.get() * 1000L);
        applyCost(requester);

        info(target, r.requesterName() + " の申請を承認しました。");
        info(requester, r.targetName() + " が申請を承認しました。テレポートの代償を受けます。");
        return 1;
    }

    /** @param from null なら最新の 1 件 */
    public static int deny(ServerPlayer target, ServerPlayer from) {
        Request r = findIncoming(target.getUUID(), from, System.currentTimeMillis());
        if (r == null) {
            error(target, from != null ? name(from) + " からの有効な申請はありません。" : "拒否できる申請はありません。");
            return 0;
        }
        REQUESTS.remove(r.requester());
        info(target, r.requesterName() + " の申請を拒否しました。");
        ServerPlayer requester = target.server.getPlayerList().getPlayer(r.requester());
        if (requester != null) {
            info(requester, r.targetName() + " が申請を拒否しました。");
        }
        return 1;
    }

    public static int cancel(ServerPlayer requester) {
        Request r = REQUESTS.remove(requester.getUUID());
        if (r == null) {
            error(requester, "取り消せる申請はありません。");
            return 0;
        }
        info(requester, r.targetName() + " への申請を取り消しました。");
        ServerPlayer target = requester.server.getPlayerList().getPlayer(r.target());
        if (target != null) {
            info(target, r.requesterName() + " からの申請は取り消されました。");
        }
        return 1;
    }

    // ---- イベント ----

    /** 他プレイヤー由来のダメージ（直接攻撃・投射物の owner など）を記録する。自傷・非プレイヤーは対象外。 */
    public static void onLivingDamage(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer victim) || event.getNewDamage() <= 0) {
            return;
        }
        // DamageSource#getEntity は投射物の場合 owner を返す
        if (event.getSource().getEntity() instanceof Player attacker && attacker != victim) {
            LAST_PVP_HURT.put(victim.getUUID(), System.currentTimeMillis());
        }
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        if (REQUESTS.isEmpty() || ++tickCounter < 20) {
            return;
        }
        tickCounter = 0;
        long now = System.currentTimeMillis();
        MinecraftServer server = event.getServer();
        Iterator<Request> it = REQUESTS.values().iterator();
        while (it.hasNext()) {
            Request r = it.next();
            if (r.expiresAt() > now) {
                continue;
            }
            it.remove();
            ServerPlayer requester = server.getPlayerList().getPlayer(r.requester());
            if (requester != null) {
                info(requester, r.targetName() + " への申請は期限切れになりました。");
            }
            ServerPlayer target = server.getPlayerList().getPlayer(r.target());
            if (target != null) {
                info(target, r.requesterName() + " からの申請は期限切れになりました。");
            }
        }
    }

    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        UUID id = player.getUUID();
        Iterator<Request> it = REQUESTS.values().iterator();
        while (it.hasNext()) {
            Request r = it.next();
            if (r.requester().equals(id)) {
                it.remove();
                ServerPlayer target = player.server.getPlayerList().getPlayer(r.target());
                if (target != null && target != player) {
                    info(target, r.requesterName() + " がログアウトしたため、申請は無効になりました。");
                }
            } else if (r.target().equals(id)) {
                it.remove();
                ServerPlayer requester = player.server.getPlayerList().getPlayer(r.requester());
                if (requester != null && requester != player) {
                    info(requester, r.targetName() + " がログアウトしたため、申請は無効になりました。");
                }
            }
        }
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        REQUESTS.clear();
        COOLDOWN_UNTIL.clear();
        LAST_PVP_HURT.clear();
        tickCounter = 0;
    }

    // ---- 内部処理 ----

    /** 自分宛ての有効な申請を探す。from が null なら最新の 1 件。 */
    private static Request findIncoming(UUID target, ServerPlayer from, long now) {
        Request found = null;
        for (Request r : REQUESTS.values()) {
            if (!r.target().equals(target) || r.expiresAt() <= now) {
                continue;
            }
            if (from != null) {
                if (r.requester().equals(from.getUUID())) {
                    return r;
                }
            } else if (found == null || r.createdAt() > found.createdAt()) {
                found = r;
            }
        }
        return found;
    }

    private static long pvpRemainingSeconds(UUID player, long now) {
        Long last = LAST_PVP_HURT.get(player);
        if (last == null) {
            return 0;
        }
        return remainingSeconds(last + TpaConfig.PVP_RESTRICT_SECONDS.get() * 1000L, now);
    }

    private static long remainingSeconds(Long until, long now) {
        if (until == null || until <= now) {
            return 0;
        }
        return (until - now + 999) / 1000;
    }

    private static void applyCost(ServerPlayer player) {
        addEffect(player, MobEffects.POISON, TpaConfig.POISON_SECONDS.get(), TpaConfig.POISON_AMPLIFIER.get());
        addEffect(player, MobEffects.DARKNESS, TpaConfig.DARKNESS_SECONDS.get(), TpaConfig.DARKNESS_AMPLIFIER.get());
    }

    private static void addEffect(ServerPlayer player, Holder<MobEffect> effect, int seconds, int amplifier) {
        if (seconds > 0) {
            player.addEffect(new MobEffectInstance(effect, seconds * 20, amplifier));
        }
    }

    private static String name(ServerPlayer player) {
        return player.getGameProfile().getName();
    }

    private static MutableComponent prefix() {
        return Component.literal("[TPA] ").withStyle(ChatFormatting.GOLD);
    }

    private static MutableComponent clickable(String text, String command, ChatFormatting color, String hover) {
        return Component.literal(text).withStyle(color, ChatFormatting.UNDERLINE)
                .withStyle(style -> style
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(hover))));
    }

    private static void info(ServerPlayer player, String message) {
        player.sendSystemMessage(prefix().append(Component.literal(message).withStyle(ChatFormatting.YELLOW)));
    }

    private static void error(ServerPlayer player, String message) {
        player.sendSystemMessage(prefix().append(Component.literal(message).withStyle(ChatFormatting.RED)));
    }
}
