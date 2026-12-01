package com.carrot123.until_eternity.loot;

import com.carrot123.until_eternity.UntilEternity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootTableReference;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Set;

@Mod.EventBusSubscriber(
        modid = UntilEternity.MODID,
        bus = Mod.EventBusSubscriber.Bus.FORGE
)
public final class AccessoryLootInjection {

    private static final float INJECTION_CHANCE = 0.75F;

    private static final ResourceLocation ACCESSORY_LOOT_TABLE =
            ResourceLocation.fromNamespaceAndPath(
                    UntilEternity.MODID,
                    "chests/accessory_cache"
            );

    private static final Set<ResourceLocation> TARGET_TABLES = Set.of(
            ResourceLocation.fromNamespaceAndPath(
                    "minecraft",
                    "chests/simple_dungeon"
            ),
            ResourceLocation.fromNamespaceAndPath(
                    "minecraft",
                    "chests/abandoned_mineshaft"
            ),
            ResourceLocation.fromNamespaceAndPath(
                    "minecraft",
                    "chests/ancient_city"
            ),
            ResourceLocation.fromNamespaceAndPath(
                    "minecraft",
                    "chests/ancient_city_ice_box"
            ),
            ResourceLocation.fromNamespaceAndPath(
                    "minecraft",
                    "chests/stronghold_corridor"
            ),
            ResourceLocation.fromNamespaceAndPath(
                    "minecraft",
                    "chests/stronghold_crossing"
            ),
            ResourceLocation.fromNamespaceAndPath(
                    "minecraft",
                    "chests/stronghold_library"
            )
    );

    private AccessoryLootInjection() {
    }

    @SubscribeEvent
    public static void onLootTableLoad(
            LootTableLoadEvent event
    ) {
        if (!TARGET_TABLES.contains(event.getName())) {
            return;
        }

        LootPool pool = LootPool.lootPool()
                .name("until_eternity_accessory_cache")
                .setRolls(ConstantValue.exactly(1.0F))
                .when(
                        LootItemRandomChanceCondition.randomChance(
                                INJECTION_CHANCE
                        )
                )
                .add(
                        LootTableReference.lootTableReference(
                                ACCESSORY_LOOT_TABLE
                        )
                )
                .build();

        event.getTable().addPool(pool);
    }
}