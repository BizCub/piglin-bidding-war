package io.github.bizcub.piglinBiddingWar.mixin;

import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Display.class)
public interface DisplaySettings {
    @Invoker("setBillboardConstraints")
    void setBillboard(Display.BillboardConstraints billboard);

    @Invoker("setPosRotInterpolationDuration")
    void setMovementInterpolation(int ticks);
}