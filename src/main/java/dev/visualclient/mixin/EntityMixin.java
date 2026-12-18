package dev.visualclient.mixin;

import dev.visualclient.Module;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Noweb: вы не замедляетесь в паутине (то же относится к ягодным кустам и снегу-порошку). */
@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "slowMovement", at = @At("HEAD"), cancellable = true, require = 0)
    private void visualclient$noWeb(CallbackInfo ci) {
        if (Module.NO_WEB.enabled && (Object) this instanceof ClientPlayerEntity) ci.cancel();
    }
}
