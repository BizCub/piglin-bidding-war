package io.github.bizcub.piglinBiddingWar;

import io.github.bizcub.piglinBiddingWar.mixin.PiglinBarter;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class PiglinAuctions {
    static final int UPDATE_INTERVAL = 5;
    private static final int RECRUIT_RANGE = 10;
    private static final int TRADE_RANGE = 12;
    private static final int COUNTEROFFER_INTERVAL = 40;
    private final Map<ServerPlayer, Round> rounds = new HashMap<>();
    private final Map<Piglin, Offer> activeBidders = new HashMap<>();

    public interface Host {
        PiglinAuctions piglinBiddingWar$auctions();
    }

    public void tick(ServerLevel level) {
        if (level.getGameTime() % UPDATE_INTERVAL != 0) {
            return;
        }

        rounds.entrySet().removeIf(entry -> {
            ServerPlayer player = entry.getKey();
            Round round = entry.getValue();
            if (!player.isRemoved() && player.level() == level && canTrade(player)
                    && (!round.closed || !heldGold(player).isEmpty())
                    && round.offers.stream().anyMatch(offer -> isNearby(player, offer.piglin, TRADE_RANGE))) {
                return false;
            }
            release(round);
            return true;
        });

        for (ServerPlayer player : level.players()) {
            Round round = rounds.get(player);
            ItemStack gold = heldGold(player);
            if (gold.isEmpty() || !canTrade(player)) {
                if (round != null) {
                    release(round);
                }
                continue;
            }
            if (round == null) {
                round = startRound(level, player, gold);
                if (round == null) {
                    continue;
                }
                rounds.put(player, round);
            }
            if (!round.closed) {
                update(round, gold);
            }
        }
    }

    public boolean isBidding(Piglin piglin) {
        Offer offer = activeBidders.get(piglin);
        return offer != null && canTrade(offer.player) && canBid(offer.player, piglin, heldGold(offer.player));
    }

    public boolean guideBidder(Piglin piglin) {
        if (!isBidding(piglin)) {
            return false;
        }
        piglin.getLookControl().setLookAt(activeBidders.get(piglin).player);
        return true;
    }

    public InteractionResult trade(ServerPlayer player, Piglin piglin, InteractionHand hand) {
        Offer offer = activeBidders.get(piglin);
        if (offer == null) {
            Round round = rounds.get(player);
            return round != null && !round.closed
                    && round.offers.stream().anyMatch(bid -> bid.piglin == piglin && bid.withdrawn)
                    ? InteractionResult.FAIL : InteractionResult.PASS;
        }
        if (offer.player != player || !isBidding(piglin) || !offer.canAccept()) {
            return InteractionResult.FAIL;
        }

        List<ItemStack> goods = offer.goods();
        player.getItemInHand(hand).consume(1, player);
        release(rounds.remove(player));
        PiglinBarter.deliverOffer(piglin, player, goods);
        return InteractionResult.SUCCESS_SERVER;
    }

    private Round startRound(ServerLevel level, ServerPlayer player, ItemStack gold) {
        List<Piglin> candidates = level.getEntitiesOfClass(Piglin.class, player.getBoundingBox().inflate(RECRUIT_RANGE),
                piglin -> !activeBidders.containsKey(piglin) && isNearby(player, piglin, RECRUIT_RANGE)
                        && canBid(player, piglin, gold));
        if (candidates.size() < 2) {
            return null;
        }
        candidates.sort(Comparator.comparingDouble((Piglin piglin) -> piglin.distanceToSqr(player))
                .thenComparingInt(Piglin::getId));

        Piglin left = findBidder(candidates, player, -1, null);
        Piglin right = findBidder(candidates, player, 1, left);
        if (right == null) {
            right = findBidder(candidates, player, 1, null);
            left = findBidder(candidates, player, -1, right);
        }
        if (left == null || right == null) {
            return null;
        }

        int offerLimit = 3 + player.getRandom().nextInt(3);
        List<Offer> offers = List.of(new Offer(player, left, -1, offerLimit), new Offer(player, right, 1, offerLimit));
        return offers.stream().anyMatch(offer -> offer.items.isEmpty())
                ? null : new Round(offers, player.getRandom().nextInt(2));
    }

    private static Piglin findBidder(List<Piglin> candidates, ServerPlayer player, int side, Piglin other) {
        for (Piglin piglin : candidates) {
            if (piglin != other && BidPosition.canApproach(player, piglin, side)) {
                return piglin;
            }
        }
        return null;
    }

    private void update(Round round, ItemStack gold) {
        int activeCount = 0;
        for (Offer offer : round.offers) {
            if (offer.withdrawn || !canBid(offer.player, offer.piglin, gold)) {
                release(offer);
                continue;
            }
            Offer current = activeBidders.putIfAbsent(offer.piglin, offer);
            if (current == null) {
                offer.begin();
            }
            if (current == null || current == offer) {
                offer.update();
                activeCount++;
            }
        }

        if (activeCount < round.offers.size()) {
            round.finalOfferTicks += UPDATE_INTERVAL;
            if (round.finalOfferTicks >= COUNTEROFFER_INTERVAL) {
                round.closed = true;
                release(round);
            }
            return;
        }

        round.finalOfferTicks = 0;
        if (!round.opened) {
            round.offers.forEach(this::respond);
            round.opened = true;
            round.ticksUntilBid = COUNTEROFFER_INTERVAL;
            return;
        }

        round.ticksUntilBid -= UPDATE_INTERVAL;
        if (round.ticksUntilBid <= 0) {
            respond(round.offers.get(round.nextBidder));
            round.nextBidder = 1 - round.nextBidder;
            round.ticksUntilBid = COUNTEROFFER_INTERVAL;
        }
    }

    private void respond(Offer offer) {
        offer.respond();
        if (offer.withdrawn) {
            release(offer);
        }
    }

    private void release(Round round) {
        round.offers.forEach(this::release);
    }

    private void release(Offer offer) {
        if (activeBidders.remove(offer.piglin, offer)) {
            offer.end();
        }
    }

    private static boolean canTrade(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && PiglinAi.isWearingSafeArmor(player);
    }

    private static ItemStack heldGold(ServerPlayer player) {
        if (player.getMainHandItem().is(Items.GOLD_INGOT)) {
            return player.getMainHandItem();
        }
        return player.getOffhandItem().is(Items.GOLD_INGOT) ? player.getOffhandItem() : ItemStack.EMPTY;
    }

    private static boolean isNearby(ServerPlayer player, Piglin piglin, int range) {
        return piglin.isAlive() && piglin.level() == player.level() && piglin.distanceToSqr(player) <= range * range;
    }

    private static boolean canBid(ServerPlayer player, Piglin piglin, ItemStack gold) {
        return !gold.isEmpty() && player.isAlive() && isNearby(player, piglin, TRADE_RANGE)
                && piglin.hurtTime == 0 && !piglin.isNoAi() && !piglin.isPassenger() && PiglinBarter.canAdmire(piglin, gold)
                && !piglin.getBrain().hasMemoryValue(MemoryModuleType.ATTACK_TARGET);
    }

    private static final class Round {
        private final List<Offer> offers;
        private int nextBidder;
        private int ticksUntilBid;
        private int finalOfferTicks;
        private boolean opened;
        private boolean closed;

        private Round(List<Offer> offers, int firstBidder) {
            this.offers = offers;
            this.nextBidder = firstBidder;
        }
    }
}