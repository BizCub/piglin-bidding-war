package io.github.bizcub.piglinBiddingWar;

import io.github.bizcub.piglinBiddingWar.mixin.DisplaySettings;
import io.github.bizcub.piglinBiddingWar.mixin.TextDisplaySettings;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

final class OfferPreview {
    private final ServerPlayer viewer;
    private final Display.TextDisplay label;

    OfferPreview(ServerPlayer viewer, Piglin piglin, Component description) {
        this.viewer = viewer;
        label = new Display.TextDisplay(EntityTypes.TEXT_DISPLAY, viewer.level());
        DisplaySettings settings = (DisplaySettings) label;
        settings.setBillboard(Display.BillboardConstraints.CENTER);
        settings.setMovementInterpolation(PiglinAuctions.UPDATE_INTERVAL);

        Vec3 position = labelPosition(piglin);
        label.setPos(position);
        viewer.connection.send(new ClientboundAddEntityPacket(label.getId(), label.getUUID(),
                position.x, position.y, position.z, 0, 0, label.getType(), 0, Vec3.ZERO, 0));
        setDescription(description);
    }

    void setDescription(Component description) {
        ((TextDisplaySettings) label).setDisplayText(description);
        viewer.connection.send(new ClientboundSetEntityDataPacket(label.getId(),
                label.getEntityData().getNonDefaultValues()));
    }

    void move(Piglin piglin) {
        Vec3 position = labelPosition(piglin);
        if (!label.position().equals(position)) {
            label.setPos(position);
            viewer.connection.send(new ClientboundTeleportEntityPacket(label.getId(),
                    PositionMoveRotation.of(label), Set.of(), false));
        }
    }

    void remove() {
        viewer.connection.send(new ClientboundRemoveEntitiesPacket(label.getId()));
    }

    private static Vec3 labelPosition(Piglin piglin) {
        return piglin.position().add(0, piglin.getBbHeight() + 0.35, 0);
    }
}