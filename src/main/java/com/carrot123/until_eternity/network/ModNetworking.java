package com.carrot123.until_eternity.network;

import com.carrot123.until_eternity.UntilEternity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ModNetworking {

    private static final String PROTOCOL_VERSION = "4";

    public static final SimpleChannel CHANNEL =
            NetworkRegistry.newSimpleChannel(
                    ResourceLocation.fromNamespaceAndPath(
                            UntilEternity.MODID,
                            "main"
                    ),
                    () -> PROTOCOL_VERSION,
                    PROTOCOL_VERSION::equals,
                    PROTOCOL_VERSION::equals
            );

    private static int packetId = 0;
    private static boolean registered = false;

    private ModNetworking() {
    }

    public static void register() {
        if (registered) {
            return;
        }

        registered = true;

        CHANNEL.registerMessage(
                packetId++,
                TrueBedrockActivationS2CPacket.class,
                TrueBedrockActivationS2CPacket::encode,
                TrueBedrockActivationS2CPacket::decode,
                TrueBedrockActivationS2CPacket::handle
        );

        CHANNEL.registerMessage(
                packetId++,
                SyncTarotDeckS2CPacket.class,
                SyncTarotDeckS2CPacket::encode,
                SyncTarotDeckS2CPacket::decode,
                SyncTarotDeckS2CPacket::handle
        );

        CHANNEL.registerMessage(
                packetId++,
                EntityHurtAnimS2CPacket.class,
                EntityHurtAnimS2CPacket::encode,
                EntityHurtAnimS2CPacket::decode,
                EntityHurtAnimS2CPacket::handle
        );

        CHANNEL.registerMessage(packetId++, OpenTrialDialogueS2CPacket.class,
                OpenTrialDialogueS2CPacket::encode, OpenTrialDialogueS2CPacket::decode, OpenTrialDialogueS2CPacket::handle);
        CHANNEL.registerMessage(packetId++, SelectTrialDifficultyC2SPacket.class,
                SelectTrialDifficultyC2SPacket::encode, SelectTrialDifficultyC2SPacket::decode, SelectTrialDifficultyC2SPacket::handle);

        CHANNEL.registerMessage(packetId++, OpenStormPriestessDialogueS2CPacket.class,
                OpenStormPriestessDialogueS2CPacket::encode,
                OpenStormPriestessDialogueS2CPacket::decode,
                OpenStormPriestessDialogueS2CPacket::handle);
        CHANNEL.registerMessage(packetId++, SelectStormPriestessExchangeC2SPacket.class,
                SelectStormPriestessExchangeC2SPacket::encode,
                SelectStormPriestessExchangeC2SPacket::decode,
                SelectStormPriestessExchangeC2SPacket::handle);
    }

    public static void sendHurtAnimation(
            LivingEntity entity
    ) {
        if (entity.level().isClientSide) {
            return;
        }

        CHANNEL.send(
                PacketDistributor.TRACKING_ENTITY_AND_SELF
                        .with(() -> entity),
                new EntityHurtAnimS2CPacket(
                        entity.getId()
                )
        );
    }
}
