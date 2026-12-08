package com.carrot123.until_eternity.item;

import com.carrot123.until_eternity.UntilEternity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * 调试棒注册辅助：由 ModItems 静态初始化调用 registerInto，直接挂到 mod 的 ITEMS 注册器；
 * 由 ModCreativeModeTabs 的 displayItems 调用 acceptInto，保证出现在创造模式标签页/搜索里。
 */
public final class DebugStickRegistry {
    public static final ResourceLocation ID =
            new ResourceLocation(UntilEternity.MODID, "debug_stick");

    private static RegistryObject<Item> itemObject;

    private DebugStickRegistry() {
    }

    public static void registerInto(DeferredRegister<Item> items) {
        itemObject = items.register("debug_stick", () -> new DebugStickItem(new Item.Properties()
                .stacksTo(1)
                .fireResistant()));
    }

    public static Item get() {
        if (itemObject != null) {
            return itemObject.get();
        }
        return ForgeRegistries.ITEMS.getValue(ID);
    }

    public static void acceptInto(CreativeModeTab.Output output) {
        Item current = get();
        if (current != null) {
            output.accept(current);
        }
    }
}
