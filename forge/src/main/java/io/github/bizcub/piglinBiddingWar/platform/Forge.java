package io.github.bizcub.piglinBiddingWar.platform;

import io.github.bizcub.piglinBiddingWar.PiglinBiddingWar;
import net.minecraftforge.fml.IExtensionPoint.DisplayTest;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(PiglinBiddingWar.MOD_ID)
public final class Forge {
    public Forge(FMLJavaModLoadingContext context) {
        context.registerExtensionPoint(DisplayTest.class, DisplayTest.IGNORE_SERVER_VERSION);
    }
}
