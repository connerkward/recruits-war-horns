package io.github.connerkward.recruitswarhorns;

import com.mojang.logging.LogUtils;
import io.github.connerkward.recruitswarhorns.recruits.RecruitsOrders;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

/** War Horns for Recruits: officer's calls for Villager Recruits (required dependency). */
@Mod(RecruitsWarHornsMod.MOD_ID)
public class RecruitsWarHornsMod {
    public static final String MOD_ID = "tradewind_war_horns";
    public static final Logger LOG = LogUtils.getLogger();

    public RecruitsWarHornsMod(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, WarHornsConfig.SPEC);
        HornsRegistry.register(modBus);
        RecruitsOrders orders = new RecruitsOrders();
        HornService.orders = orders;
        NeoForge.EVENT_BUS.register(new HornService());
        NeoForge.EVENT_BUS.register(new HornCommands());
    }
}
