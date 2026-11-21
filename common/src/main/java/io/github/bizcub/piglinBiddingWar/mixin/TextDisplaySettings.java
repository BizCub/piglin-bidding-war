package io.github.bizcub.piglinBiddingWar.mixin;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Display.TextDisplay.class)
public interface TextDisplaySettings {
    @Invoker("setText")
    void setDisplayText(Component text);
}