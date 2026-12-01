package com.carrot123.until_eternity.registry;

import com.carrot123.until_eternity.UntilEternity;
import com.carrot123.until_eternity.effect.*;
import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModMobEffects {
    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, UntilEternity.MODID);

    public static final RegistryObject<MobEffect> MANA_ERUPTION =
            MOB_EFFECTS.register("mana_eruption", ManaEruptionEffect::new);

    public static final RegistryObject<MobEffect> IMMORTAL_SCAR =
            MOB_EFFECTS.register("immortal_scar", ImmortalScarEffect::new);

    public static final RegistryObject<MobEffect> COOKING_FRENZY =
            MOB_EFFECTS.register("cooking_frenzy", CookingFrenzyEffect::new);

    public static final RegistryObject<MobEffect> VOID_CORROSION =
            MOB_EFFECTS.register("void_corrosion", VoidCorrosionEffect::new);

    public static final RegistryObject<MobEffect> CALAMITY =
            MOB_EFFECTS.register("calamity", CalamityEffect::new);

    public static final RegistryObject<MobEffect> KINGDOM_COME =
            MOB_EFFECTS.register("kingdom_come", KingdomComeEffect::new);

    private ModMobEffects() {
    }

    public static void register(IEventBus eventBus) {
        MOB_EFFECTS.register(eventBus);
    }
}
