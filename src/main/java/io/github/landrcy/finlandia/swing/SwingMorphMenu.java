package io.github.landrcy.finlandia.swing;

import io.github.landrcy.finlandia.core.SoundHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;

/**
 * Sleek 27-slot <b>Swing Body Transformations Menu</b> letting players shift into
 * Tank, Finger Gun, Boat, Rolling Ball, Wing Arms, Helicopter Arms, Spring Coil, Drill Torpedo,
 * or toggle classic stackable morphs (Giant Fists, Balloon Torso, Tiny Mode, Auto-Boat on Water)!
 */
public final class SwingMorphMenu extends ChestMenu {

    private final SimpleContainer container;
    private final ServerPlayer viewer;
    private final SwingEngine engine;

    private SwingMorphMenu(int syncId, Inventory playerInv, SimpleContainer container, ServerPlayer viewer, SwingEngine engine) {
        super(MenuType.GENERIC_9x3, syncId, playerInv, container, 3);
        this.container = container;
        this.viewer = viewer;
        this.engine = engine;
        populate();
    }

    public static void open(ServerPlayer player, SwingEngine engine) {
        player.openMenu(new SimpleMenuProvider(
                (syncId, inv, p) -> new SwingMorphMenu(syncId, inv, new SimpleContainer(27), player, engine),
                Component.literal("✦ Swing Body Transformations").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
        ));
    }

    private void populate() {
        container.clearContent();
        SwingEngine.ElasticState st = engine.getState(viewer.getUUID());
        SwingBodyForm active = st != null ? st.bodyForm : SwingBodyForm.NONE;

        // Row 1 (slots 0..8): All 9 full-body transformations!
        SwingBodyForm[] forms = SwingBodyForm.values();
        for (int i = 0; i < forms.length && i < 9; i++) {
            SwingBodyForm f = forms[i];
            boolean selected = (f == active);
            List<String> lore = new ArrayList<>();
            lore.add(f.getTagline());
            lore.addAll(f.getLore());
            lore.add(selected ? "✔ CURRENTLY ACTIVE" : "Click to transform!");
            container.setItem(i, makeIcon(f.getIcon(),
                    (selected ? "✔ " : "") + f.getDisplayName(),
                    selected ? ChatFormatting.GREEN : f.getColor(), lore, selected));
        }

        // Row 2 (slots 10..16): Stackable Classic Morphs + Auto-Boat Toggle!
        boolean giantOn = st != null && st.giantFistsOn;
        boolean balloonOn = st != null && st.balloonOn;
        boolean tinyOn = st != null && st.tinyOn;
        boolean autoBoat = st == null || st.autoBoatOnWater;

        container.setItem(10, makeIcon(Items.HONEY_BLOCK,
                "Giant Fists: " + (giantOn ? "ON" : "OFF"),
                giantOn ? ChatFormatting.RED : ChatFormatting.GRAY,
                List.of("Swollen giant fists (stacks with forms!)", "Click to toggle"), giantOn));

        container.setItem(12, makeIcon(Items.WIND_CHARGE,
                "Balloon Torso: " + (balloonOn ? "ON" : "OFF"),
                balloonOn ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GRAY,
                List.of("Inflated rubber belly + auto-bounce!", "Click to toggle"), balloonOn));

        container.setItem(14, makeIcon(Items.CHORUS_FRUIT,
                "Tiny Mode (0.35×): " + (tinyOn ? "ON" : "OFF"),
                tinyOn ? ChatFormatting.GREEN : ChatFormatting.GRAY,
                List.of("Mini-Steve for 1-block crawl vents!", "Click to toggle"), tinyOn));

        container.setItem(16, makeIcon(Items.WATER_BUCKET,
                "Auto-Boat on Water: " + (autoBoat ? "ON" : "OFF"),
                autoBoat ? ChatFormatting.AQUA : ChatFormatting.GRAY,
                List.of("Automatically morph into Speedboat", "the instant you hit water!"), autoBoat));

        // Row 3 (slot 22): Reset Everything back to Normal Steve
        container.setItem(22, makeIcon(Items.MILK_BUCKET,
                "✕ Reset Body to Normal Steve", ChatFormatting.WHITE,
                List.of("Clears active form, stilts & morphs"), false));
    }

    private static ItemStack makeIcon(Item item, String title, ChatFormatting color, List<String> loreLines, boolean glint) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(title)
                .withStyle(s -> s.withItalic(false).withColor(color).withBold(true)));
        List<Component> lore = new ArrayList<>();
        for (String line : loreLines) {
            lore.add(Component.literal(line).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)));
        }
        stack.set(DataComponents.LORE, new ItemLore(lore));
        if (glint) {
            stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        }
        return stack;
    }

    @Override
    public void clicked(int slotId, int button, ContainerInput inputType, Player player) {
        if (slotId < 0 || slotId >= 27) return;
        SwingEngine.ElasticState st = engine.getState(viewer.getUUID());
        if (st == null) return;

        if (slotId < SwingBodyForm.values().length) {
            engine.setBodyForm(viewer, SwingBodyForm.fromOrdinal(slotId), false);
            viewer.closeContainer();
            return;
        }
        switch (slotId) {
            case 10 -> engine.toggleGiantFists(viewer);
            case 12 -> engine.toggleBalloon(viewer);
            case 14 -> engine.toggleTiny(viewer);
            case 16 -> {
                st.autoBoatOnWater = !st.autoBoatOnWater;
                SoundHelper.play(viewer, SoundEvents.UI_BUTTON_CLICK.value(), 0.8f, st.autoBoatOnWater ? 1.3f : 0.85f);
            }
            case 22 -> {
                engine.resetPlayerBody(viewer);
                viewer.closeContainer();
                return;
            }
            default -> {}
        }
        populate();
        broadcastChanges();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }
}
