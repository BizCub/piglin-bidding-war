package io.github.bizcub.piglinBiddingWar;

import com.mojang.datafixers.util.Pair;
import io.github.bizcub.piglinBiddingWar.mixin.PiglinBarter;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;

import java.util.ArrayList;
import java.util.List;

final class Offer {
    final ServerPlayer player;
    final Piglin piglin;
    final List<ItemStack> items;
    boolean withdrawn;
    private final ServerLevel level;
    private final BidPosition position;
    private final int offerLimit;
    private OfferPreview preview;
    private int offersMade;

    Offer(ServerPlayer player, Piglin piglin, int side, int offerLimit) {
        this.player = player;
        this.piglin = piglin;
        this.level = player.level();
        this.position = new BidPosition(player, piglin, side);
        this.offerLimit = offerLimit;
        items = PiglinBarter.rollOffer(piglin).stream().filter(stack -> !stack.isEmpty()).toList();
    }

    void begin() {
        piglin.getBrain().stopAll(player.level(), piglin);
        piglin.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        piglin.getBrain().eraseMemory(MemoryModuleType.LOOK_TARGET);
        piglin.getNavigation().stop();
        if (offersMade > 0) {
            sendOffhand(items.getFirst().copyWithCount(1));
        }
    }

    void respond() {
        withdrawn = offersMade >= offerLimit;
        piglin.swing(InteractionHand.OFF_HAND, SwingAnimation.DEFAULT);
        if (withdrawn) {
            return;
        }
        offersMade++;
        if (offersMade == 1) {
            sendOffhand(items.getFirst().copyWithCount(1));
        }
        if (preview != null) {
            preview.setDescription(description());
        }
    }

    void update() {
        if (!position.update() || offersMade == 0) {
            removePreview();
            return;
        }
        if (preview == null) {
            sendOffhand(items.getFirst().copyWithCount(1));
            preview = new OfferPreview(player, piglin, description());
        }
        preview.move(piglin);
    }

    boolean canAccept() {
        return preview != null && !withdrawn && BidPosition.canPresent(player, piglin);
    }

    void end() {
        piglin.getNavigation().stop();
        if (offersMade > 0 && !player.isRemoved() && player.level() == level
                && piglin.level() == level && !piglin.isRemoved()) {
            sendOffhand(piglin.getOffhandItem());
        }
        removePreview();
    }

    private void sendOffhand(ItemStack stack) {
        player.connection.send(new ClientboundSetEquipmentPacket(piglin.getId(),
                List.of(Pair.of(EquipmentSlot.OFFHAND, stack.copy()))));
    }

    private void removePreview() {
        if (preview != null) {
            if (!player.isRemoved() && player.level() == level) {
                preview.remove();
            }
            preview = null;
        }
    }

    List<ItemStack> goods() {
        List<ItemStack> goods = new ArrayList<>();
        for (ItemStack item : items) {
            int remaining = quantity(item);
            while (remaining > 0) {
                int count = Math.min(remaining, item.getMaxStackSize());
                goods.add(item.copyWithCount(count));
                remaining -= count;
            }
        }
        return goods;
    }

    private Component description() {
        MutableComponent label = Component.empty();
        for (ItemStack item : items) {
            if (!label.getSiblings().isEmpty()) {
                label.append("\n");
            }
            label.append(Component.literal(quantity(item) + " × ").append(item.getHoverName()));
        }
        return label;
    }

    private int quantity(ItemStack item) {
        return item.getCount() + (offersMade - 1) * Math.max(1, item.getCount() / 2);
    }
}
