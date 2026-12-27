package com.example.windkatana.mixin;

import com.example.windkatana.network.WindPackets;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityJumpMixin {
    @Inject(method = "jump", at = @At("HEAD"), cancellable = true)
    private void windkatana$blockJumpWhenBuried(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!self.world.isClient && WindPackets.isJumpBlocked(self)) ci.cancel();
    }
}
