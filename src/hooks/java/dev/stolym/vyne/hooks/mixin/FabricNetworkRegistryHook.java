/*
 * This file is part of Stolym Studios project, licensed under the GPL-3.0 License.
 * Full license text is available in the LICENSE file in the project root.
 */

package dev.stolym.vyne.hooks.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.stolym.vyne.hooks.fabric.FabricSharedChannels;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientCommonPacketListener;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerCommonPacketListener;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.registration.NetworkChannel;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Mixin(NetworkRegistry.class)
public abstract class FabricNetworkRegistryHook {
    @Shadow(remap = false) @Final private static Map<ConnectionProtocol, Map<ResourceLocation, ?>> PAYLOAD_REGISTRATIONS;

    private static boolean vyne$fabricOnly(ConnectionProtocol protocol, PacketFlow flow, ResourceLocation id) {
        if (!FabricSharedChannels.isFabricPayload(protocol, flow, id)) return false;
        Map<ResourceLocation, ?> neoForge = PAYLOAD_REGISTRATIONS.get(protocol);
        return neoForge == null || !neoForge.containsKey(id);
    }

    @Inject(method = "checkPacket(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/protocol/common/ServerCommonPacketListener;)V",
            at = @At("HEAD"), cancellable = true)
    private static void vyne$sendFabricToClient(Packet<?> packet, ServerCommonPacketListener listener, CallbackInfo ci) {
        if (packet instanceof ClientboundCustomPayloadPacket custom
                && vyne$fabricOnly(listener.protocol(), PacketFlow.CLIENTBOUND, custom.payload().type().id())) ci.cancel();
    }

    @Inject(method = "checkPacket(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/protocol/common/ClientCommonPacketListener;)V",
            at = @At("HEAD"), cancellable = true)
    private static void vyne$sendFabricToServer(Packet<?> packet, ClientCommonPacketListener listener, CallbackInfo ci) {
        if (packet instanceof ServerboundCustomPayloadPacket custom
                && vyne$fabricOnly(listener.protocol(), PacketFlow.SERVERBOUND, custom.payload().type().id())) ci.cancel();
    }

    @Inject(method = "handleModdedPayload(Lnet/minecraft/network/protocol/common/ServerCommonPacketListener;Lnet/minecraft/network/protocol/common/ServerboundCustomPayloadPacket;)V",
            at = @At("HEAD"), cancellable = true)
    private static void vyne$unhandledFabricFromClient(ServerCommonPacketListener listener, ServerboundCustomPayloadPacket packet, CallbackInfo ci) {
        if (vyne$fabricOnly(listener.protocol(), PacketFlow.SERVERBOUND, packet.payload().type().id())) ci.cancel();
    }

    @Inject(method = "handleModdedPayload(Lnet/minecraft/network/protocol/common/ClientCommonPacketListener;Lnet/minecraft/network/protocol/common/ClientboundCustomPayloadPacket;)V",
            at = @At("HEAD"), cancellable = true)
    private static void vyne$unhandledFabricFromServer(ClientCommonPacketListener listener, ClientboundCustomPayloadPacket packet, CallbackInfo ci) {
        if (vyne$fabricOnly(listener.protocol(), PacketFlow.CLIENTBOUND, packet.payload().type().id())) ci.cancel();
    }

    @ModifyExpressionValue(method = "lambda:filterGameBundlePackets", at = @At(value = "INVOKE",
            target = "Lnet/neoforged/neoforge/network/registration/NetworkPayloadSetup;getChannel(Lnet/minecraft/network/ConnectionProtocol;Lnet/minecraft/resources/ResourceLocation;)Lnet/neoforged/neoforge/network/registration/NetworkChannel;"))
    private static NetworkChannel vyne$keepFabricInBundles(NetworkChannel channel, @Local ResourceLocation id) {
        if (channel != null || !vyne$fabricOnly(ConnectionProtocol.PLAY, PacketFlow.CLIENTBOUND, id)) return channel;
        return new NetworkChannel(id, "fabric");
    }
}
