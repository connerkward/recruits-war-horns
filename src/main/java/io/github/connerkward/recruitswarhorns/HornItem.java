package io.github.connerkward.recruitswarhorns;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.List;

/** Hold right-click for a 2 s channel (the note sounds at the start, the order lands at the end); sneak + right-click cycles the call. */
public class HornItem extends Item {
    public final HornKind kind;

    public HornItem(HornKind kind, Properties props) {
        super(props);
        this.kind = kind;
    }

    public static HornCall call(ItemStack stack) {
        Integer i = stack.get(HornsRegistry.CALL.get());
        return HornCall.byIndex(i == null ? HornCall.RALLY.ordinal() : i);
    }

    private String itemKey() { return kind == HornKind.OFFICER ? "officer_horn" : "boatswain_whistle"; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            HornCall next = call(stack).next();
            stack.set(HornsRegistry.CALL.get(), next.ordinal());
            if (player instanceof ServerPlayer sp)
                sp.displayClientMessage(Component.translatable("tradewind_war_horns.call_set", Component.translatable("tradewind_war_horns.call." + next.key()))
                        .withStyle(ChatFormatting.GOLD), true);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        player.startUsingItem(hand);
        if (player instanceof ServerPlayer sp) HornService.startBlow(sp, stack, kind);
        return InteractionResultHolder.consume(stack);
    }

    @Override public int getUseDuration(ItemStack stack, LivingEntity entity) { return HornKind.CHANNEL_TICKS; }

    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.TOOT_HORN; }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer sp) HornService.completeBlow(sp, stack, kind);
        return stack;
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (timeLeft > 0 && entity instanceof ServerPlayer sp) HornService.cancelBlow(sp, stack, kind);
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("tradewind_war_horns.named_call", super.getName(stack), Component.translatable("tradewind_war_horns.call." + call(stack).key()));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("item.recruitswarhorns." + itemKey() + ".desc").withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tradewind_war_horns.cycle_hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
