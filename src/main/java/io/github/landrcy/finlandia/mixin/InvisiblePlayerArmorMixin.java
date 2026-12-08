package io.github.landrcy.finlandia.mixin;

import com.mojang.datafixers.util.Pair;
import io.github.landrcy.finlandia.core.InvisibleArmorHelper;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * Hides worn armor ({@code HEAD, CHEST, LEGS, FEET}) from other players whenever a
 * {@link ServerPlayer} is invisible, and immediately resyncs their real armor when invisibility ends.
 * Keeps full armor defense &amp; real inventory intact for the wearer and leaves non-player mobs untouched.
 */
@Mixin(LivingEntity.class)
public abstract class InvisiblePlayerArmorMixin {

    @Unique
    private boolean finlandia$wasArmorHidden = false;

    @ModifyVariable(method = "updatePlayersWithNewEquipment", at = @At("HEAD"), argsOnly = true)
    private List<Pair<EquipmentSlot, ItemStack>> finlandia$maskInvisibleArmorUpdate(
            List<Pair<EquipmentSlot, ItemStack>> slots
    ) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self instanceof ServerPlayer sp && InvisibleArmorHelper.shouldHideArmor(sp)) {
            return InvisibleArmorHelper.maskEquipmentList(slots, true);
        }
        return slots;
    }

    @Inject(method = "updateInvisibilityStatus", at = @At("RETURN"))
    private void finlandia$onInvisibilityStatusUpdated(CallbackInfo ci) {
        finlandia$syncArmorVisibilityIfChanged();
    }

    @Inject(method = "detectEquipmentUpdates", at = @At("TAIL"))
    private void finlandia$onEquipmentTickCheckInvis(CallbackInfo ci) {
        finlandia$syncArmorVisibilityIfChanged();
    }

    @Unique
    private void finlandia$syncArmorVisibilityIfChanged() {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!(self instanceof ServerPlayer sp) || !(sp.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        boolean hideNow = InvisibleArmorHelper.shouldHideArmor(sp);
        if (hideNow != finlandia$wasArmorHidden) {
            finlandia$wasArmorHidden = hideNow;
            var pairs = InvisibleArmorHelper.buildArmorSyncList(sp, hideNow);
            serverLevel.getChunkSource().sendToTrackingPlayers(
                    sp, new ClientboundSetEquipmentPacket(sp.getId(), pairs));
        }
    }
}
