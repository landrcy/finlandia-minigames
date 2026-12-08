package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.core.InvisibleArmorHelper;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.function.Consumer;

/**
 * Ensures players entering tracking range of an already-invisible {@code ServerPlayer} receive
 * empty armor slots in {@code sendPairingData}'s initial {@code ClientboundSetEquipmentPacket}.
 */
@Mixin(ServerEntity.class)
public final class ServerEntityInvisibleArmorMixin {

    @Shadow
    @Final
    private Entity entity;

    @ModifyVariable(method = "sendPairingData", at = @At("HEAD"), argsOnly = true)
    private Consumer<Packet<ClientGamePacketListener>> finlandia$maskInvisibleArmorOnPair(
            Consumer<Packet<ClientGamePacketListener>> broadcast
    ) {
        if (InvisibleArmorHelper.shouldHideArmor(this.entity)) {
            return packet -> broadcast.accept(InvisibleArmorHelper.maskPairingPacket(this.entity, packet));
        }
        return broadcast;
    }
}
