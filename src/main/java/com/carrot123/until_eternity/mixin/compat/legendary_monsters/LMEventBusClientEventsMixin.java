package com.carrot123.until_eternity.mixin.compat.legendary_monsters;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.miauczel.legendary_monsters.event.ModEventBusClientEvents;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = ModEventBusClientEvents.class, remap = false)
public abstract class LMEventBusClientEventsMixin {
    @WrapMethod(method = "onClientSetup")
    private static void enqueueWork(FMLClientSetupEvent event, Operation<Void> original) {
        event.enqueueWork(() -> original.call(event));
    }
}
