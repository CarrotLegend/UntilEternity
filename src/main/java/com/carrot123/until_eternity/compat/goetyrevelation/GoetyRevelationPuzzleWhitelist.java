package com.carrot123.until_eternity.compat.goetyrevelation;

import com.carrot123.until_eternity.UntilEternity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Field;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public final class GoetyRevelationPuzzleWhitelist {
    private static final String PUZZLE_ITEMS_CLASS =
            "com.mega.revelationfix.common.odamane.common.TheEndPuzzleItems";
    private static final int REQUIRED_PUZZLE_COUNT = 4;

    public static final Set<ResourceLocation> ALLOWED_PUZZLES = Set.of(
            ResourceLocation.fromNamespaceAndPath("minecraft", "chorus_flower"),
            ResourceLocation.fromNamespaceAndPath("goety", "blazing_horn"),
            ResourceLocation.fromNamespaceAndPath("goety", "shadow_essence"),
            ResourceLocation.fromNamespaceAndPath("minecraft", "totem_of_undying"),
            ResourceLocation.fromNamespaceAndPath("goety", "withered_manuscript"),
            ResourceLocation.parse("minecraft:sniffer_egg"),
            ResourceLocation.parse("goety:philosophers_stone"),
            ResourceLocation.parse("minecraft:end_stone"),
            ResourceLocation.parse("goety:night_beacon"),
            ResourceLocation.parse("goety:pithos"),
            ResourceLocation.parse("minecraft:echo_shard"),
            ResourceLocation.parse("minecraft:bed"),
            ResourceLocation.parse("goety:arca"),
            ResourceLocation.parse("goety:animation_core"),
            ResourceLocation.parse("minecraft:glow_lichen"),
            ResourceLocation.parse("goety:totem_of_souls"),
            ResourceLocation.parse("minecraft:beacon"),
            ResourceLocation.parse("goety:forbidden_piece"),
            ResourceLocation.parse("minecraft:end_crystal"),
            ResourceLocation.parse("minecraft:bone"),
            ResourceLocation.parse("minecraft:iron_ingot"),
            ResourceLocation.parse("minecraft:red_flower"),
            ResourceLocation.parse("goety:shriek_obelisk"),
            ResourceLocation.parse("goety:animator"),
            ResourceLocation.parse("goety:ectoplasm"),
            ResourceLocation.parse("goety:tunnel_focus"),
            ResourceLocation.parse("goety:black_book"),
            ResourceLocation.parse("goety:infernal_tome"),
            ResourceLocation.parse("goety:raging_matter"),
            ResourceLocation.parse("minecraft:deadbush"),
            ResourceLocation.parse("minecraft:recovery_compass"),
            ResourceLocation.parse("irons_spellbooks:tarnished_helmet"),
            ResourceLocation.parse("irons_spellbooks:permafrost_shard"),
            ResourceLocation.parse("irons_spellbooks:invisibility_ring"),
            ResourceLocation.parse("irons_spellbooks:arcane_debris"),
            ResourceLocation.parse("irons_spellbooks:ruined_book"),
            ResourceLocation.parse("cataclysm:ignitium_block"),
            ResourceLocation.parse("cataclysm:aptrgangr_head"),
            ResourceLocation.parse("cataclysm:void_lantern_block"),
            ResourceLocation.parse("aquamirae:rune_of_the_storm"),
            ResourceLocation.parse("enigmaticlegacy:cosmic_cake")
    );

    private GoetyRevelationPuzzleWhitelist() {
    }

    public static void filterBakedPuzzlePool() {
        try {
            Class<?> puzzleItemsClass = Class.forName(PUZZLE_ITEMS_CLASS);
            Field puzzleItemsField = puzzleItemsClass.getField("puzzleItems");
            Object fieldValue = puzzleItemsField.get(null);
            if (!(fieldValue instanceof Map<?, ?> puzzleItems)) {
                UntilEternity.LOGGER.error(
                        "Goety Revelation puzzleItems field is not a Map; puzzle whitelist was not applied");
                return;
            }

            Set<ResourceLocation> availableAllowedIds = new LinkedHashSet<>();
            for (Object key : puzzleItems.keySet()) {
                if (key instanceof Item item) {
                    ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
                    if (id != null && ALLOWED_PUZZLES.contains(id)) {
                        availableAllowedIds.add(id);
                    }
                }
            }

            if (availableAllowedIds.size() < REQUIRED_PUZZLE_COUNT) {
                Set<ResourceLocation> unavailableIds =
                        new LinkedHashSet<>(ALLOWED_PUZZLES);
                unavailableIds.removeAll(availableAllowedIds);
                UntilEternity.LOGGER.error(
                        "Goety Revelation puzzle whitelist has only {} valid entries; at least {} are required. "
                                + "The original puzzle pool will be used. Missing or unavailable entries: {}",
                        availableAllowedIds.size(),
                        REQUIRED_PUZZLE_COUNT,
                        unavailableIds);
                return;
            }

            puzzleItems.keySet().removeIf(key -> {
                if (!(key instanceof Item item)) {
                    return true;
                }
                ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
                return id == null || !availableAllowedIds.contains(id);
            });

            UntilEternity.LOGGER.info(
                    "Applied Goety Revelation puzzle whitelist with {} entries: {}",
                    puzzleItems.size(),
                    availableAllowedIds);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            UntilEternity.LOGGER.error(
                    "Failed to apply the Goety Revelation puzzle whitelist; the original puzzle pool will be used",
                    exception);
        }
    }
}
