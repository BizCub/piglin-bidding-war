package io.github.bizcub.piglinBiddingWar.mixin;

import io.github.bizcub.piglinBiddingWar.PiglinAuctions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PiglinAi.class)
abstract class PiglinAiMixin {
    @Inject(method = "mobInteract", at = @At("HEAD"), cancellable = true)
    private static void piglinBiddingWar$trade(ServerLevel level, Piglin body, Player player,
                                               InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        if (player instanceof ServerPlayer serverPlayer && player.getItemInHand(hand).is(Items.GOLD_INGOT)) {
            PiglinAuctions auctions = ((PiglinAuctions.Host) level).piglinBiddingWar$auctions();
            InteractionResult result = auctions.trade(serverPlayer, body, hand);
            if (result != InteractionResult.PASS) {
                cir.setReturnValue(result);
            }
        }
    }
}