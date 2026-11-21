package io.github.bizcub.piglinBiddingWar.mixin;

import io.github.bizcub.piglinBiddingWar.PiglinAuctions;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;

@Mixin(ServerLevel.class)
abstract class ServerLevelMixin implements PiglinAuctions.Host {
    @Unique
    private final PiglinAuctions piglinBiddingWar$auctions = new PiglinAuctions();

    @Override
    public PiglinAuctions piglinBiddingWar$auctions() {
        return piglinBiddingWar$auctions;
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void piglinBiddingWar$tick(CallbackInfo ci) {
        piglinBiddingWar$auctions.tick((ServerLevel) (Object) this);
    }
}