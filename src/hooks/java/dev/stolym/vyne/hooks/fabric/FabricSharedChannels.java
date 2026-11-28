/*
 * This file is part of Stolym Studios project, licensed under the GPL-3.0 License.
 * Full license text is available in the LICENSE file in the project root.
 */

package dev.stolym.vyne.hooks.fabric;

import net.fabricmc.fabric.impl.networking.PayloadTypeRegistryImpl;
import net.fabricmc.fabric.impl.networking.RegistrationPayload;
import net.minecraft.network.Connection;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.payload.CommonRegisterPayload;
import net.neoforged.neoforge.network.payload.CommonVersionPayload;
import net.neoforged.neoforge.network.payload.MinecraftRegisterPayload;
import net.neoforged.neoforge.network.payload.MinecraftUnregisterPayload;
import net.neoforged.neoforge.network.registration.ChannelAttributes;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.List;
import java.util.Set;

public final class FabricSharedChannels {
    private static final Set<ResourceLocation> SHARED = Set.of(MinecraftRegisterPayload.ID, MinecraftUnregisterPayload.ID,
            CommonVersionPayload.ID, CommonRegisterPayload.ID);

    private FabricSharedChannels() {}

    @SuppressWarnings({"unchecked", "rawtypes"})
    static CustomPacketPayload.TypeAndCodec acceptBothLoaders(ResourceLocation id, CustomPacketPayload.TypeAndCodec fabric) {
        if (fabric == null || !SHARED.contains(id)) return fabric;
        StreamCodec<FriendlyByteBuf, CustomPacketPayload> codec = fabric.codec();
        return new CustomPacketPayload.TypeAndCodec(fabric.type(), StreamCodec.<FriendlyByteBuf, CustomPacketPayload>of(
                (buf, payload) -> codec.encode(buf, toFabric(payload)), codec::decode));
    }

    private static CustomPacketPayload toFabric(CustomPacketPayload payload) {
        return switch (payload) {
            case MinecraftRegisterPayload register ->
                    new RegistrationPayload(RegistrationPayload.REGISTER, List.copyOf(register.newChannels()));
            case MinecraftUnregisterPayload unregister ->
                    new RegistrationPayload(RegistrationPayload.UNREGISTER, List.copyOf(unregister.forgottenChannels()));
            case CommonVersionPayload version -> new net.fabricmc.fabric.impl.networking.CommonVersionPayload(
                    version.versions().stream().mapToInt(Integer::intValue).toArray());
            case CommonRegisterPayload register -> new net.fabricmc.fabric.impl.networking.CommonRegisterPayload(
                    register.version(), register.protocol().id(), register.channels());
            default -> payload;
        };
    }

    public static void tellNeoForge(Connection connection, Packet<?> packet) {
        CustomPacketPayload payload;
        if (packet instanceof ServerboundCustomPayloadPacket serverbound) payload = serverbound.payload();
        else if (packet instanceof ClientboundCustomPayloadPacket clientbound) payload = clientbound.payload();
        else return;

        if (payload instanceof RegistrationPayload registration) {
            Set<ResourceLocation> channels = Set.copyOf(registration.channels());
            if (registration.id().id().equals(MinecraftRegisterPayload.ID)) NetworkRegistry.onMinecraftRegister(connection, channels);
            else NetworkRegistry.onMinecraftUnregister(connection, channels);
        } else if (payload instanceof net.fabricmc.fabric.impl.networking.CommonRegisterPayload register) {
            for (ConnectionProtocol protocol : ConnectionProtocol.values()) {
                if (!protocol.id().equals(register.phase())) continue;
                Set<ResourceLocation> known = ChannelAttributes.getOrCreateCommonChannels(connection, protocol);
                known.clear();
                known.addAll(register.channels());
            }
        }
    }

    public static boolean isFabricPayload(ConnectionProtocol protocol, PacketFlow flow, ResourceLocation id) {
        boolean clientbound = flow == PacketFlow.CLIENTBOUND;
        PayloadTypeRegistryImpl<?> registry = switch (protocol) {
            case PLAY -> clientbound ? PayloadTypeRegistryImpl.PLAY_S2C : PayloadTypeRegistryImpl.PLAY_C2S;
            case CONFIGURATION -> clientbound ? PayloadTypeRegistryImpl.CONFIGURATION_S2C : PayloadTypeRegistryImpl.CONFIGURATION_C2S;
            default -> null;
        };
        return registry != null && registry.get(id) != null;
    }
}
