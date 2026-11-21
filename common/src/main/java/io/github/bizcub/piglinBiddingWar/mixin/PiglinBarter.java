package io.github.bizcub.piglinBiddingWar.mixin;

import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.List;

@Mixin(PiglinAi.class)
public interface PiglinBarter {
    @Invoker("getBarterResponseItems")
    static List<ItemStack> rollOffer(Piglin piglin) {
        throw new AssertionError();
    }

    @Invoker("canAdmire")
    static boolean canAdmire(Piglin piglin, ItemStack gold) {
        throw new AssertionError();
    }

    @Invoker("throwItemsTowardPlayer")
    static void deliverOffer(Piglin piglin, Player player, List<ItemStack> items) {
        throw new AssertionError();
    }
}