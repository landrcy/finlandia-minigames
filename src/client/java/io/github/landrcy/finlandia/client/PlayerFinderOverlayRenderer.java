package io.github.landrcy.finlandia.client;

import io.github.landrcy.finlandia.bedwars.BedWarsShopCatalog;
import io.github.landrcy.finlandia.bedwars.PlayerFinderTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.LodestoneTracker;

import java.util.UUID;

/**
 * Patches the tracked enemy player's actual live Minecraft skin face (+ hat layer) cleanly into
 * the center dial of the {@code Player Finder} compass icon in hotbars and inventories, plus draws
 * a live rotating red compass needle pointing straight toward the tracked enemy's coordinates!
 */
public final class PlayerFinderOverlayRenderer {

    private static final int BEZEL_CORNER_COLOR = 0xFF3E3E44;
    private static final int NEEDLE_TIP_COLOR = 0xFFFF2222;
    private static final int NEEDLE_HUB_COLOR = 0xFFAA0E0E;

    private PlayerFinderOverlayRenderer() {}

    public static void renderTargetFaceIfPresent(GuiGraphicsExtractor graphics, ItemStack stack, int slotX, int slotY) {
        if (stack == null || stack.isEmpty() || !BedWarsShopCatalog.isPlayerFinder(stack)) {
            return;
        }
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null || data.isEmpty()) {
            return;
        }
        CompoundTag tag = data.copyTag();
        // Skip shop display icons (they have cost badge & no target UUID, showing the base Steve-infused compass)
        String rawUuid = tag.getStringOr(PlayerFinderTracker.TAG_TARGET_UUID, "");
        if (rawUuid.isEmpty()) {
            return;
        }
        UUID targetUuid;
        try {
            targetUuid = UUID.fromString(rawUuid);
        } catch (IllegalArgumentException ex) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        PlayerSkin skin = DefaultPlayerSkin.get(targetUuid);
        ClientPacketListener conn = mc.getConnection();
        if (conn != null) {
            PlayerInfo info = conn.getPlayerInfo(targetUuid);
            if (info != null) {
                skin = info.getSkin();
            }
        }

        // Patch the tracked enemy's live 8x8 skin face (+ hat overlay) right into the compass dial (4..11, 4..11)
        PlayerFaceExtractor.extractRenderState(graphics, skin, slotX + 4, slotY + 4, 8);

        // Re-round the 4 iron compass bezel corners so the enemy's face sits natively inside the circular dial
        graphics.fill(slotX + 4, slotY + 4, slotX + 5, slotY + 5, BEZEL_CORNER_COLOR);
        graphics.fill(slotX + 11, slotY + 4, slotX + 12, slotY + 5, BEZEL_CORNER_COLOR);
        graphics.fill(slotX + 4, slotY + 11, slotX + 5, slotY + 12, BEZEL_CORNER_COLOR);
        graphics.fill(slotX + 11, slotY + 11, slotX + 12, slotY + 12, BEZEL_CORNER_COLOR);

        // Draw crisp live rotating red compass needle pointing straight toward the tracked enemy!
        LodestoneTracker tracker = stack.get(DataComponents.LODESTONE_TRACKER);
        if (tracker != null && tracker.target().isPresent() && mc.player != null) {
            BlockPos targetPos = tracker.target().get().pos();
            double dx = (targetPos.getX() + 0.5) - mc.player.getX();
            double dz = (targetPos.getZ() + 0.5) - mc.player.getZ();
            double targetYaw = Math.toDegrees(Math.atan2(-dx, dz));
            double relDeg = Mth.wrapDegrees(targetYaw - mc.player.getYRot());
            double rad = Math.toRadians(relDeg);
            double dirX = Math.sin(rad);
            double dirY = -Math.cos(rad);

            double cx = slotX + 7.5;
            double cy = slotY + 7.5;
            int hubX = (int) Math.floor(cx);
            int hubY = (int) Math.floor(cy);
            graphics.fill(hubX, hubY, hubX + 1, hubY + 1, NEEDLE_HUB_COLOR);
            for (double step : new double[]{1.1, 2.2, 3.3}) {
                int px = Mth.clamp((int) Math.floor(cx + dirX * step), slotX + 4, slotX + 11);
                int py = Mth.clamp((int) Math.floor(cy + dirY * step), slotY + 4, slotY + 11);
                graphics.fill(px, py, px + 1, py + 1, NEEDLE_TIP_COLOR);
            }
        }
    }
}
