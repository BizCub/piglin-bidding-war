package io.github.bizcub.piglinBiddingWar;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

final class BidPosition {
    private static final double PRESENTATION_DISTANCE_SQUARED = 5.7 * 5.7;
    private static final double FRONT_DISTANCE = 3.25;
    private static final double MIN_FORMATION_DISTANCE_SQUARED = 3 * 3;
    private static final double MAX_FORMATION_DISTANCE_SQUARED = 4 * 4;
    private static final double FRONT_CONE_COSINE = 0.5;
    private static final int REPOSITION_DELAY = 30;
    private static final int PATH_RETRY_INTERVAL = 20;
    private final ServerPlayer player;
    private final Piglin piglin;
    private final int side;
    private int outsideTicks = REPOSITION_DELAY;
    private long nextPathAttempt;
    private boolean positioned;

    BidPosition(ServerPlayer player, Piglin piglin, int side) {
        this.player = player;
        this.piglin = piglin;
        this.side = side;
    }

    static boolean canApproach(ServerPlayer player, Piglin piglin, int side) {
        Vec3 forward = forward(player);
        Vec3 point = point(player, forward, side);
        return (canPresent(player, piglin) && isInFront(player, piglin, forward)
                && lateral(forward).dot(piglin.position().subtract(player.position())) * side > 0)
                || pathTo(piglin, BlockPos.containing(point)) != null;
    }

    boolean update() {
        boolean nearby = canPresent(player, piglin);
        PathNavigation navigation = piglin.getNavigation();
        if (navigation.isInProgress()) {
            return nearby;
        }

        Vec3 forward = forward(player);
        double distanceSquared = piglin.distanceToSqr(player);
        boolean atFormationDistance = distanceSquared >= MIN_FORMATION_DISTANCE_SQUARED
                && distanceSquared <= MAX_FORMATION_DISTANCE_SQUARED;
        if (nearby && isInFront(player, piglin, forward) && (positioned || atFormationDistance)) {
            positioned = true;
            outsideTicks = 0;
            return true;
        }

        outsideTicks = Math.min(REPOSITION_DELAY, outsideTicks + PiglinAuctions.UPDATE_INTERVAL);
        long now = player.level().getGameTime();
        if (outsideTicks >= REPOSITION_DELAY && now >= nextPathAttempt) {
            nextPathAttempt = now + PATH_RETRY_INTERVAL;
            Path path = pathTo(piglin, BlockPos.containing(point(player, forward, side)));
            if (path != null && !path.isDone()) {
                positioned |= navigation.moveTo(path, 0.85);
            }
        }
        return nearby;
    }

    static boolean canPresent(ServerPlayer player, Piglin piglin) {
        return piglin.distanceToSqr(player) <= PRESENTATION_DISTANCE_SQUARED && player.hasLineOfSight(piglin);
    }

    private static boolean isInFront(ServerPlayer player, Piglin piglin, Vec3 forward) {
        Vec3 towards = piglin.position().subtract(player.position());
        return forward.dot(towards) >= FRONT_CONE_COSINE * towards.horizontalDistance();
    }

    private static Vec3 forward(ServerPlayer player) {
        return Vec3.directionFromRotation(0, player.getYRot());
    }

    private static Vec3 lateral(Vec3 forward) {
        return new Vec3(-forward.z, 0, forward.x);
    }

    private static Vec3 point(ServerPlayer player, Vec3 forward, int side) {
        return player.position().add(forward.scale(FRONT_DISTANCE)).add(lateral(forward).scale(side * 1.25));
    }

    private static Path pathTo(Piglin piglin, BlockPos target) {
        Path path = piglin.getNavigation().createPath(target, 0);
        return path != null && path.canReach() ? path : null;
    }
}
