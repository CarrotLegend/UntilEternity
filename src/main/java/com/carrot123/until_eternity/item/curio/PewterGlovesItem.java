package com.carrot123.until_eternity.item.curio;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

public class PewterGlovesItem extends BaseModCurioItem {
    private static final ResourceLocation ITEM_ID =
            ResourceLocation.fromNamespaceAndPath("until_eternity", "pewter_gloves");

    public PewterGlovesItem() {
        super(
                new Properties().rarity(Rarity.EPIC).fireResistant(),
                ITEM_ID,
                List.of(CurioAttributeSpec.slot(
                        "warped_ring",
                        "warped_ring_slots",
                        8.0D,
                        AttributeModifier.Operation.ADDITION))
        );
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.until_eternity.pewter_gloves.line1")
                .withStyle(ChatFormatting.DARK_PURPLE));
        tooltip.add(Component.translatable("tooltip.until_eternity.pewter_gloves.line2")
                .withStyle(ChatFormatting.GRAY));
    }
}
