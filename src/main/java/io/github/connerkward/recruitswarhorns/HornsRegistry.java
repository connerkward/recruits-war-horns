package io.github.connerkward.recruitswarhorns;

import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Two items and the call component. No sounds are registered: every note is a vanilla goat horn sound. */
public final class HornsRegistry {
    private HornsRegistry() {}

    static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath(RecruitsWarHornsMod.MOD_ID, path); }

    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(RecruitsWarHornsMod.MOD_ID);
    static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, RecruitsWarHornsMod.MOD_ID);

    /** Int ordinal of HornCall. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CALL = COMPONENTS.registerComponentType("horn_call",
            b -> b.persistent(Codec.intRange(0, HornCall.values().length - 1)).networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredItem<HornItem> OFFICER_HORN = ITEMS.register("officer_horn",
            () -> new HornItem(HornKind.OFFICER, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON).component(CALL.get(), HornCall.RALLY.ordinal())));
    public static final DeferredItem<HornItem> BOATSWAIN_WHISTLE = ITEMS.register("boatswain_whistle",
            () -> new HornItem(HornKind.WHISTLE, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON).component(CALL.get(), HornCall.RALLY.ordinal())));

    // Kit tags for the formation line (data/tradewind_war_horns/tags/item): other mods' items, all optional.
    public static final TagKey<Item> PIKES = TagKey.create(Registries.ITEM, id("pikes"));
    public static final TagKey<Item> RANGED_WEAPONS = TagKey.create(Registries.ITEM, id("ranged_weapons"));

    private static ResourceLocation old(String path) { return ResourceLocation.fromNamespaceAndPath(LegacyIds.OLD_NAMESPACE, path); }

    public static void register(IEventBus modBus) {
        LegacyIds.items().forEach((from, to) -> ITEMS.addAlias(old(from), id(to)));
        LegacyIds.components().forEach((from, to) -> COMPONENTS.addAlias(old(from), id(to)));
        ITEMS.register(modBus);
        COMPONENTS.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
                e.accept(OFFICER_HORN.get());
                e.accept(BOATSWAIN_WHISTLE.get());
            }
        });
    }
}
