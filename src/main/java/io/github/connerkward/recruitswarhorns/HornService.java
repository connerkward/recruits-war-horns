package io.github.connerkward.recruitswarhorns;

import io.github.connerkward.recruitswarhorns.logic.Hearing;
import io.github.connerkward.recruitswarhorns.recruits.RecruitsOrders;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Instrument;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Blow lifecycle (start / complete / cancel), the attack lock, goat-horn calls, compass hints. */
public final class HornService {
    /** Players beyond this distance get the compass line. */
    static final double COMPASS_MIN = 24;

    static RecruitsOrders orders;

    /** Who is mid-blow, until which game tick: a backstop for the use state (a real client landed a hit mid-blow). */
    static final Map<UUID, Long> BLOWING = new ConcurrentHashMap<>();

    static void startBlow(ServerPlayer p, ItemStack stack, HornKind kind) {
        BLOWING.put(p.getUUID(), p.level().getGameTime() + HornKind.CHANNEL_TICKS + 2);
        HornCall call = HornItem.call(stack);
        playNote(p, call, kind.volume(), kind.pitch);
        String label = Component.translatable("item.recruitswarhorns." + (kind == HornKind.OFFICER ? "officer_horn" : "boatswain_whistle")).getString()
                + " - " + Component.translatable("tradewind_war_horns.call." + call.key()).getString();
        RecruitsWarHornsMod.LOG.info("[recruitswarhorns] {} blows {} at {} {} {}", p.getGameProfile().getName(), label, p.getBlockX(), p.getBlockY(), p.getBlockZ());
        compassHints(p, label, kind.soundRange);
    }

    /** The call's vanilla goat horn note, played at the blower with volume = range / 16 so the server sends it that far. */
    static void playNote(ServerPlayer p, HornCall call, float volume, float pitch) {
        Holder<SoundEvent> snd = SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(call.goatVariant);
        ServerLevel level = p.serverLevel();
        level.playSeededSound(null, p.getX(), p.getEyeY(), p.getZ(), snd, SoundSource.PLAYERS, volume, pitch, level.random.nextLong());
    }

    static void completeBlow(ServerPlayer p, ItemStack stack, HornKind kind) {
        BLOWING.remove(p.getUUID());
        issueCall(p, HornItem.call(stack));
        p.getCooldowns().addCooldown(stack.getItem(), kind.cooldownTicks);
    }

    static void cancelBlow(ServerPlayer p, ItemStack stack, HornKind kind) {
        BLOWING.remove(p.getUUID());
        p.getCooldowns().addCooldown(stack.getItem(), HornKind.CANCEL_COOLDOWN);
        p.displayClientMessage(Component.translatable("tradewind_war_horns.broke_off").withStyle(ChatFormatting.GRAY), true);
    }

    /** Officer's call to the blower's recruits; returns how many answered. Public for the command and the goat-horn hook. */
    public static int issueCall(ServerPlayer p, HornCall call) {
        int n = orders.order(p, call, WarHornsConfig.orderRange());
        Component callName = Component.translatable("tradewind_war_horns.call." + call.key());
        p.displayClientMessage(Component.translatable("tradewind_war_horns.answered", callName, n).withStyle(n > 0 ? ChatFormatting.GOLD : ChatFormatting.GRAY), true);
        RecruitsWarHornsMod.LOG.info("[recruitswarhorns] call {} by {}: {} recruits answered", call, p.getGameProfile().getName(), n);
        return n;
    }

    public static void logVolley(ServerPlayer p, int shooters, int targets) {
        RecruitsWarHornsMod.LOG.info("[recruitswarhorns] volley by {}: {} shooters presenting on {} targets", p.getGameProfile().getName(), shooters, targets);
    }

    static void compassHints(ServerPlayer blower, String label, double range) {
        if (!WarHornsConfig.COMPASS_HINT.get()) return;
        for (ServerPlayer o : blower.serverLevel().players()) {
            if (o == blower) continue;
            double dx = blower.getX() - o.getX(), dz = blower.getZ() - o.getZ();
            double d = Math.sqrt(dx * dx + dz * dz + Math.pow(blower.getY() - o.getY(), 2));
            if (d < COMPASS_MIN || d > range) continue;
            o.displayClientMessage(Component.translatable("tradewind_war_horns.heard", label, Hearing.compass(dx, dz), Hearing.roughDistance(d))
                    .withStyle(ChatFormatting.GRAY), true);
        }
    }

    // ------------------------------------------------------------------ events

    static boolean channelling(Player p) {
        if (p.isUsingItem() && p.getUseItem().getItem() instanceof HornItem) return true;
        Long until = BLOWING.get(p.getUUID());
        if (until == null) return false;
        if (p.level().getGameTime() <= until) return true;
        BLOWING.remove(p.getUUID());
        return false;
    }

    /** Backstop for any damage path that skips AttackEntityEvent: a blowing player deals none. */
    @SubscribeEvent
    public void onIncomingDamage(LivingIncomingDamageEvent e) {
        if (e.getSource().getEntity() instanceof Player p && !p.level().isClientSide && channelling(p)) e.setCanceled(true);
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent e) { BLOWING.remove(e.getEntity().getUUID()); }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent e) { if (channelling(e.getEntity())) e.setCanceled(true); }

    @SubscribeEvent
    public void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock e) { if (channelling(e.getEntity())) e.setCanceled(true); }

    /** Vanilla goat horns issue the mapped call, instantly, with the vanilla sound. */
    @SubscribeEvent
    public void onRightClickItem(PlayerInteractEvent.RightClickItem e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !WarHornsConfig.GOAT_HORN_CALLS.get()) return;
        ItemStack stack = e.getItemStack();
        if (!stack.is(Items.GOAT_HORN) || p.getCooldowns().isOnCooldown(Items.GOAT_HORN)) return;
        Holder<Instrument> ins = stack.get(DataComponents.INSTRUMENT);
        if (ins == null) return;
        HornCall call = ins.unwrapKey().map(k -> HornCall.forGoatHorn(k.location().getPath())).orElse(null);
        if (call == null) return;
        issueCall(p, call);
    }

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post e) { orders.tick(e.getServer()); }
}
