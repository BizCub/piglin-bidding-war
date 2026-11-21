package io.github.bizcub.piglinBiddingWar.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import io.github.bizcub.piglinBiddingWar.PiglinAuctions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Piglin.class)
abstract class PiglinBiddingBehavior {
    @WrapWithCondition(method = "customServerAiStep", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/ai/Brain;tick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;)V"))
    private boolean piglinBiddingWar$shouldTickBrain(Brain<Piglin> brain, ServerLevel level, LivingEntity body) {
        Piglin piglin = (Piglin) body;
        PiglinAuctions auctions = ((PiglinAuctions.Host) level).piglinBiddingWar$auctions();
        return !auctions.guideBidder(piglin);
    }

    @Inject(method = "wantsToPickUp", at = @At("HEAD"), cancellable = true)
    private void piglinBiddingWar$keepOffer(ServerLevel level, ItemStack itemStack, CallbackInfoReturnable<Boolean> cir) {
        PiglinAuctions auctions = ((PiglinAuctions.Host) level).piglinBiddingWar$auctions();
        if (auctions.isBidding((Piglin) (Object) this)) {
            cir.setReturnValue(false);
        }
    }
}
