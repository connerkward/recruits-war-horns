package io.github.connerkward.recruitswarhorns;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Locale;

/**
 * Op commands (level 2): {@code /recruitswarhorns blow <player> <officer|whistle> [call]} runs a full blow (note + order),
 * {@code /recruitswarhorns recruits <player>} lists the player's recruits and their orders.
 */
public final class HornCommands {
    @SubscribeEvent
    public void register(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("tradewind_war_horns").requires(s -> s.hasPermission(2))
                .then(Commands.literal("blow").then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("kind", StringArgumentType.word())
                                .executes(c -> blow(c.getSource(), EntityArgument.getPlayer(c, "player"), StringArgumentType.getString(c, "kind"), null))
                                .then(Commands.argument("call", StringArgumentType.word())
                                        .executes(c -> blow(c.getSource(), EntityArgument.getPlayer(c, "player"), StringArgumentType.getString(c, "kind"),
                                                StringArgumentType.getString(c, "call")))))))
                .then(Commands.literal("recruits").then(Commands.argument("player", EntityArgument.player()).executes(c -> {
                    ServerPlayer p = EntityArgument.getPlayer(c, "player");
                    for (String line : HornService.orders.debug(p)) c.getSource().sendSuccess(() -> Component.literal(line), false);
                    return 1;
                }))));
    }

    static int blow(CommandSourceStack src, ServerPlayer p, String kindName, String callName) {
        HornKind kind = switch (kindName) { case "officer" -> HornKind.OFFICER; case "whistle" -> HornKind.WHISTLE; default -> null; };
        if (kind == null) { src.sendFailure(Component.literal("kind: officer|whistle")); return 0; }
        HornCall parsed = null;
        if (callName != null) {
            try { parsed = HornCall.valueOf(callName.toUpperCase(Locale.ROOT)); }
            catch (IllegalArgumentException ex) { src.sendFailure(Component.literal("call: volley|line|rally|hold|charge")); return 0; }
        }
        ItemStack held = p.getMainHandItem();
        ItemStack stack = held.getItem() instanceof HornItem h && h.kind == kind ? held
                : new ItemStack(kind == HornKind.OFFICER ? HornsRegistry.OFFICER_HORN.get() : HornsRegistry.BOATSWAIN_WHISTLE.get());
        if (parsed != null) stack.set(HornsRegistry.CALL.get(), parsed.ordinal());
        HornService.startBlow(p, stack, kind);
        HornService.completeBlow(p, stack, kind);
        src.sendSuccess(() -> Component.literal("blew " + kindName + " " + HornItem.call(stack)), true);
        return 1;
    }
}
