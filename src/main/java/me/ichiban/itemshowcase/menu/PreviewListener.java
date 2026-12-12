package me.ichiban.itemshowcase.menu;

import me.ichiban.itemshowcase.ItemShowcase;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.ItemStack;

public final class PreviewListener implements Listener {

    private final ItemShowcase plugin;

    public PreviewListener(ItemShowcase plugin) {
        this.plugin = plugin;
    }

    // LOWEST and no ignoreCancelled, nothing can go in or out of the preview no matter what other plugins do
    @EventHandler(priority = EventPriority.LOWEST)
    public void onClick(InventoryClickEvent event) {
        PreviewMenu menu = PreviewMenu.openFor(event.getView());
        if (menu == null) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;

        int slot = event.getRawSlot(); // the players own slots come after the preview, so they never match anything
        if (menu.isBack(slot)) {
            // opening another inventory inside the click event breaks stuff, so do it next tick
            plugin.getServer().getScheduler().runTask(plugin,
                    () -> player.openInventory(menu.getParent().getInventory()));
            return;
        }
        ItemStack container = menu.containerAt(slot);
        if (container != null) {
            plugin.getServer().getScheduler().runTask(plugin,
                    () -> plugin.getPreviews().openContainer(player, container, menu));
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDrag(InventoryDragEvent event) {
        if (PreviewMenu.openFor(event.getView()) != null) event.setCancelled(true);
    }

    // again, some plugins uncancel clicks and then you could dupe with the copies
    @EventHandler(priority = EventPriority.HIGHEST)
    public void keepClickCancelled(InventoryClickEvent event) {
        if (PreviewMenu.openFor(event.getView()) != null) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void keepDragCancelled(InventoryDragEvent event) {
        if (PreviewMenu.openFor(event.getView()) != null) event.setCancelled(true);
    }
}
