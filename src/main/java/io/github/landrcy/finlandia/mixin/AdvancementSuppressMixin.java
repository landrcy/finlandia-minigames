package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Suppresses vanilla advancement grants &amp; spam across the Sky Hub and arena minigames,
 * while <b>enabling full native vanilla advancements</b> strictly for players actively competing in
 * <b>Advancement Hunters</b> or <b>Manhunt</b> (and routing completed advancements directly to
 * {@code AdvancementHuntersGame} for instant live race scoring!).
 */
@Mixin(PlayerAdvancements.class)
public abstract class AdvancementSuppressMixin {

    @Shadow
    private ServerPlayer player;

    @Shadow
    public abstract AdvancementProgress getOrStartProgress(AdvancementHolder advancement);

    @Inject(method = "award", at = @At("HEAD"), cancellable = true)
    private void finlandia$suppressAdvancementsOutsideSurvivalGames(
            AdvancementHolder holder,
            String criterion,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if ("minecraft".equals(holder.id().getNamespace())) {
            String path = holder.id().getPath();
            if (path.startsWith("recipes/")) {
                cir.setReturnValue(false);
                return;
            }
            if (path.startsWith("story/")
                    || path.startsWith("nether/")
                    || path.startsWith("end/")
                    || path.startsWith("adventure/")
                    || path.startsWith("husbandry/")) {
                if (this.player != null) {
                    var arcade = FinlandiaMod.getArcadeManager();
                    if (arcade.getAdvancementHuntersGame().shouldAllowVanillaAdvancements(this.player.getUUID())
                            || arcade.getManhuntGame().shouldAllowVanillaAdvancements(this.player.getUUID())
                            || arcade.getLetterWipeGame().shouldAllowVanillaAdvancements(this.player.getUUID())) {
                        return; // Allow real vanilla advancement progress!
                    }
                }
                cir.setReturnValue(false);
            }
        }
    }

    @Inject(method = "award", at = @At("RETURN"))
    private void finlandia$notifyAdvancementHuntersOnComplete(
            AdvancementHolder holder,
            String criterion,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (!Boolean.TRUE.equals(cir.getReturnValue()) || this.player == null) {
            return;
        }
        if (this.getOrStartProgress(holder).isDone()) {
            var server = this.player.level().getServer();
            if (server != null) {
                FinlandiaMod.getArcadeManager()
                        .getAdvancementHuntersGame()
                        .onPlayerEarnedAdvancement(this.player, holder, server);
            }
        }
    }
}
