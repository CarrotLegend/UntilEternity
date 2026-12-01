package com.carrot123.until_eternity;

import com.carrot123.until_eternity.block.ModBlocks;
import com.carrot123.until_eternity.block.entity.ModBlockEntities;
import com.carrot123.until_eternity.client.screen.EndCraftingTableScreen;
import com.carrot123.until_eternity.compat.bettercombat.HeadChefGlovesBetterCombatCompat;
import com.carrot123.until_eternity.compat.bettercombat.TarotStarBetterCombatCompat;
import com.carrot123.until_eternity.compat.enigmaticlegacy.EnigmaticLegacyCompat;
import com.carrot123.until_eternity.compat.legendarymonsters.SandstormCrystalCurioCompat;
import com.carrot123.until_eternity.compat.revelationfix.RevelationFixAbsoluteDamageBootstrap;
import com.carrot123.until_eternity.enchantment.ModEnchantments;
import com.carrot123.until_eternity.event.CurioEventHandler;
import com.carrot123.until_eternity.event.EnchantmentEventHandler;
import com.carrot123.until_eternity.item.ModCreativeModeTabs;
import com.carrot123.until_eternity.item.ModItems;
import com.carrot123.until_eternity.loot.ModLootModifiers;
import com.carrot123.until_eternity.menu.ModMenuTypes;
import com.carrot123.until_eternity.network.ModNetworking;
import com.carrot123.until_eternity.particle.ModParticles;
import com.carrot123.until_eternity.recipe.ModRecipeSerializers;
import com.carrot123.until_eternity.recipe.ModRecipeTypes;
import com.carrot123.until_eternity.registry.ModAttributes;
import com.carrot123.until_eternity.registry.ModEntities;
import com.carrot123.until_eternity.registry.ModMobEffects;
import com.carrot123.until_eternity.registry.ModPotions;
import com.carrot123.until_eternity.worldgen.ModFeatures;
import com.carrot123.until_eternity.worldgen.ModPoiTypes;
import com.carrot123.until_eternity.worldgen.structure.ModStructureTypes;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(UntilEternity.MODID)
public class UntilEternity {
    public static final String MODID = "until_eternity";
    public static final Logger LOGGER = LoggerFactory.getLogger("Util Eternity");

    public UntilEternity(FMLJavaModLoadingContext context) {
        IEventBus modEventBus = context.getModEventBus();
        modEventBus.addListener(this::commonSetup);
        ModBlocks.register(modEventBus);
        ModPoiTypes.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        ModItems.register(modEventBus);
        ModEntities.register(modEventBus);
        ModEnchantments.register(modEventBus);
        ModParticles.register(modEventBus);
        ModCreativeModeTabs.register(modEventBus);
        ModLootModifiers.register(modEventBus);
        ModRecipeSerializers.register(modEventBus);
        ModRecipeTypes.register(modEventBus);
        ModMenuTypes.register(modEventBus);
        ModAttributes.register(modEventBus);
        ModMobEffects.register(modEventBus);
        ModPotions.register(modEventBus);
        ModFeatures.register(modEventBus);
        ModStructureTypes.register(modEventBus);
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(new CurioEventHandler());
        MinecraftForge.EVENT_BUS.register(new EnchantmentEventHandler());
        RevelationFixAbsoluteDamageBootstrap.registerIfLoaded();
        EnigmaticLegacyCompat.registerIfLoaded();
        context.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        if (!FMLEnvironment.production) {
            MinecraftForge.EVENT_BUS.addListener((LivingDamageEvent event) -> {
                if (event.getEntity() instanceof ServerPlayer) {
                    event.setAmount(0.0001F);
                }
            });
        }
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            ModNetworking.register();
            SandstormCrystalCurioCompat.register();
        });
    }

    @SuppressWarnings("removal")
    @Mod.EventBusSubscriber(modid = MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModEvents {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.CHAOS_PORTAL.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.DIVINE_PORTAL.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.STORM_ALTAR.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.TRIAL_MONUMENT.get(), RenderType.cutout());
            event.enqueueWork(() -> {
                MenuScreens.register(ModMenuTypes.END_CRAFTING_TABLE.get(), EndCraftingTableScreen::new);
                if (ModList.get().isLoaded("bettercombat")) {
                    HeadChefGlovesBetterCombatCompat.register();
                    TarotStarBetterCombatCompat.register();
                }
            });
        }
    }
}
