package me.ichiban.itemshowcase.menu;

import me.ichiban.itemshowcase.ShowcaseTestBase;
import me.ichiban.itemshowcase.snapshot.Snapshot;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.simulate.entity.PlayerSimulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PreviewsTest extends ShowcaseTestBase {

    private Snapshot showInventory() {
        Component message = plugin.getReplacer().replaceTags(player, Component.text("[inv]")).message();
        return plugin.getSnapshots().get(viewId(message)).orElseThrow();
    }

    @Test
    void inventoryPreviewLaysOutLikeAPlayerInventory() {
        player.getInventory().setItem(0, new ItemStack(Material.BOW)); // hotbar 1
        player.getInventory().setItem(9, new ItemStack(Material.ARROW, 64)); // first main slot
        player.getInventory().setHelmet(new ItemStack(Material.DIAMOND_HELMET));
        player.getInventory().setItemInOffHand(new ItemStack(Material.SHIELD));

        plugin.getPreviews().open(player, showInventory());

        Inventory top = player.getOpenInventory().getTopInventory();
        assertInstanceOf(PreviewMenu.class, top.getHolder());
        assertEquals(54, top.getSize());
        assertEquals(Material.DIAMOND_HELMET, top.getItem(0).getType());
        assertEquals(Material.SHIELD, top.getItem(5).getType());
        assertEquals(Material.PLAYER_HEAD, top.getItem(8).getType());
        assertEquals(Material.ARROW, top.getItem(18).getType());
        assertEquals(Material.BOW, top.getItem(45).getType());
    }

    @Test
    void previewsAreReadOnly() {
        player.getInventory().setItem(0, new ItemStack(Material.BOW));
        plugin.getPreviews().open(player, showInventory());

        for (ClickType click : new ClickType[]{ClickType.LEFT, ClickType.SHIFT_LEFT, ClickType.NUMBER_KEY,
                ClickType.DROP}) {
            InventoryClickEvent event = new PlayerSimulation(player).simulateInventoryClick(player.getOpenInventory(),
                    click, 45);
            assertTrue(event.isCancelled(), click + " must be cancelled");
        }
        // clicking your own inventory under the preview is blocked too, so no shift clicking items in
        InventoryClickEvent below = new PlayerSimulation(player).simulateInventoryClick(player.getOpenInventory(),
                ClickType.SHIFT_LEFT, 60);
        assertTrue(below.isCancelled());
    }

    @Test
    void anotherPluginCantUncancelAClickInAPreview() {
        player.getInventory().setItem(0, new ItemStack(Material.DIAMOND, 64));
        plugin.getPreviews().open(player, showInventory());
        server.getPluginManager().registerEvents(new Uncancel(), plugin);

        InventoryClickEvent event = new PlayerSimulation(player).simulateInventoryClick(player.getOpenInventory(),
                ClickType.LEFT, 45);
        assertTrue(event.isCancelled());
    }

    // acts like another plugin that uncancels every click
    public static final class Uncancel implements Listener {
        @EventHandler(priority = EventPriority.HIGH)
        public void onClick(InventoryClickEvent event) {
            event.setCancelled(false);
        }
    }

    @Test
    void singleItemPreviewShowsTheItemInTheMiddle() {
        player.getInventory().setItemInMainHand(new ItemStack(Material.TRIDENT));
        Component message = plugin.getReplacer().replaceTags(player, Component.text("[item]")).message();
        plugin.getPreviews().open(player, plugin.getSnapshots().get(viewId(message)).orElseThrow());

        Inventory top = player.getOpenInventory().getTopInventory();
        assertEquals(27, top.getSize());
        assertNotNull(top.getItem(13));
        assertEquals(Material.TRIDENT, top.getItem(13).getType());
    }

    @Test
    void enderChestPreviewHasAHeaderRow() {
        player.getEnderChest().setItem(0, new ItemStack(Material.ELYTRA));
        Component message = plugin.getReplacer().replaceTags(player, Component.text("[ender]")).message();
        plugin.getPreviews().open(player, plugin.getSnapshots().get(viewId(message)).orElseThrow());

        Inventory top = player.getOpenInventory().getTopInventory();
        assertEquals(36, top.getSize());
        assertEquals(Material.PLAYER_HEAD, top.getItem(4).getType());
        assertEquals(Material.ELYTRA, top.getItem(9).getType());
    }
}
