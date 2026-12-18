package dev.visualclient.mixin;

import dev.visualclient.Module;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Noslow: в расчёте движения игрок «не использует предмет», поэтому еда, щит и лук не замедляют ходьбу.
 * Сам предмет при этом используется как обычно: щит блокирует, еда съедается.
 * require = 0: если в этой версии вызов называется иначе, игра не упадёт, функция просто не сработает.
 */
@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerEntityMixin {
    @Redirect(method = "tickMovement",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/ClientPlayerEntity;isUsingItem()Z"),
            require = 0)
    private boolean visualclient$noSlow(ClientPlayerEntity self) {
        return !Module.NO_SLOW.enabled && self.isUsingItem();
    }
}
