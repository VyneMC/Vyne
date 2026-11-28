/*
 * This file is part of Stolym Studios project, licensed under the GPL-3.0 License.
 * Full license text is available in the LICENSE file in the project root.
 */

package dev.stolym.vyne.hooks.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.neoforged.neoforge.network.ConfigurationInitialization;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ConfigurationInitialization.class)
public abstract class FabricCommonHandshakeHook {
    @ModifyExpressionValue(method = "configureModdedClient", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/network/protocol/configuration/ServerConfigurationPacketListener;hasChannel(Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload$Type;)Z"))
    private static boolean vyne$fabricRunsCommonHandshake(boolean hasCommonVersion) {
        return false;
    }
}
