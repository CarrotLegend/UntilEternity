package com.carrot123.until_eternity.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.InclusiveRange;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BaseSpawner.class)
public abstract class BaseSpawnerMixin {
    @Unique
    private static final ResourceLocation UNTIL_ETERNITY$CURSED_INFUSER = ResourceLocation.fromNamespaceAndPath("goety", "cursed_infuser");
    @Unique
    private static final ResourceLocation UNTIL_ETERNITY$GRIM_INFUSER = ResourceLocation.fromNamespaceAndPath("goety", "grim_infuser");

    @Inject(method = "serverTick", at = @At("HEAD"), cancellable = true)
    private void untilEternity$disableUnderCursedInfuser(ServerLevel serverLevel, BlockPos pos, CallbackInfo ci) {
        if (untilEternity$hasInfuserAbove(serverLevel, pos)) {
            ci.cancel();
        }
    }

    @Inject(method = "clientTick", at = @At("HEAD"), cancellable = true)
    private void untilEternity$disableClientUnderCursedInfuser(Level level, BlockPos pos, CallbackInfo ci) {
        if (untilEternity$hasInfuserAbove(level, pos)) {
            ci.cancel();
        }
    }

    @Redirect(method = "serverTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/InclusiveRange;isValueInRange(Ljava/lang/Comparable;)Z"))
    private boolean untilEternity$ignoreCustomSpawnerLightRules(InclusiveRange<?> range, Comparable<?> value) {
        return true;
    }

    @Unique
    private static boolean untilEternity$hasInfuserAbove(Level level, BlockPos spawnerPos) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(level.getBlockState(spawnerPos.above()).getBlock());
        return UNTIL_ETERNITY$CURSED_INFUSER.equals(id) || UNTIL_ETERNITY$GRIM_INFUSER.equals(id);
    }
}
