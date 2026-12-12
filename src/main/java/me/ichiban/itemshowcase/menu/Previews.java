package me.ichiban.itemshowcase.menu;

import me.ichiban.itemshowcase.ItemShowcase;
import me.ichiban.itemshowcase.config.Messages;
import me.ichiban.itemshowcase.config.Settings;
import me.ichiban.itemshowcase.item.Containers;
import me.ichiban.itemshowcase.item.ItemNames;
import me.ichiban.itemshowcase.snapshot.Snapshot;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

// Inventory (6 rows)            Ender chest / container (4 rows)   Single item (3 rows)
// H C L B . O . . @             . . . . @ . . . .                  . . . . . . . . .
// . . . . . . . . .             [ 27 slots ]                       . . . . X . . . .
// [ main inventory, 27 ]                                           . . . . . . . . .
// [ hotbar, 9 ]
//
// H/C/L/B armor, O offhand, @ the players head, . glass
public final class Previews {

    private final Settings settings;
    private final Messages messages;

    public Previews(ItemShowcase plugin) {
        this.settings = plugin.getSettings();
        this.messages = plugin.getMessages();
    }

    public void open(Player viewer, Snapshot snapshot) {
        PreviewMenu menu = switch (snapshot.kind()) {
            case INVENTORY -> inventory(snapshot);
            case ENDER_CHEST -> grid(null, snapshot, snapshot.contents(), "menus.enderchest-title", null);
            case ITEM, OFFHAND -> single(snapshot);
        };
        viewer.openInventory(menu.getInventory());
    }

    public void openContainer(Player viewer, ItemStack container, PreviewMenu parent) {
        ItemStack[] contents = Containers.contents(container);
        if (contents == null) return;
        viewer.openInventory(grid(parent, null, contents, "menus.container-title", container).getInventory());
    }

    public void closeAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (PreviewMenu.openFor(player.getOpenInventory()) != null) player.closeInventory();
        }
    }

    private PreviewMenu inventory(Snapshot snapshot) {
        PreviewMenu menu = new PreviewMenu(null);
        Inventory inv = Bukkit.createInventory(menu, 54, title("menus.inventory-title", snapshot, null));
        menu.attach(inv);
        fill(inv, 0, 18);
        put(menu, 0, snapshot.item(Snapshot.HELMET));
        put(menu, 1, snapshot.item(Snapshot.CHESTPLATE));
        put(menu, 2, snapshot.item(Snapshot.LEGGINGS));
        put(menu, 3, snapshot.item(Snapshot.BOOTS));
        put(menu, 5, snapshot.item(Snapshot.OFFHAND));
        inv.setItem(8, head(snapshot));
        for (int i = 9; i < 36; i++)
            put(menu, 18 + (i - 9), snapshot.item(i));
        for (int i = 0; i < 9; i++)
            put(menu, 45 + i, snapshot.item(i));
        return menu;
    }

    private PreviewMenu single(Snapshot snapshot) {
        ItemStack item = snapshot.item(0);
        ItemStack[] inside = settings.peekIntoContainers() ? Containers.contents(item) : null;
        if (inside != null) return grid(null, snapshot, inside, "menus.container-title", item);

        PreviewMenu menu = new PreviewMenu(null);
        Inventory inv = Bukkit.createInventory(menu, 27, title("menus.item-title", snapshot, item));
        menu.attach(inv);
        fill(inv, 0, 27);
        inv.setItem(13, item);
        return menu;
    }

    private PreviewMenu grid(PreviewMenu parent, Snapshot snapshot, ItemStack[] contents, String titleKey,
            ItemStack container) {
        int rows = Math.max(1, Math.min(5, (contents.length + 8) / 9));
        PreviewMenu menu = new PreviewMenu(parent);
        Inventory inv = Bukkit.createInventory(menu, 9 + rows * 9, title(titleKey, snapshot, container));
        menu.attach(inv);
        fill(inv, 0, 9);
        if (parent != null) {
            inv.setItem(0, named(Material.ARROW, messages.itemLine("menus.back")));
            menu.markBack(0);
        }
        if (container != null) inv.setItem(4, container.clone());
        else if (snapshot != null) inv.setItem(4, head(snapshot));
        for (int i = 0; i < contents.length && i < rows * 9; i++)
            put(menu, 9 + i, contents[i]);
        return menu;
    }

    private void put(PreviewMenu menu, int slot, ItemStack item) {
        if (item == null || item.isEmpty()) return;
        if (settings.peekIntoContainers() && Containers.contents(item) != null) {
            menu.markContainer(slot, item);
            item = withHint(item);
        }
        menu.getInventory().setItem(slot, item);
    }

    private ItemStack withHint(ItemStack item) {
        ItemStack shown = item.clone();
        shown.editMeta(meta -> {
            List<Component> lore = meta.hasLore() ? new ArrayList<>(meta.lore()) : new ArrayList<>();
            lore.add(messages.itemLine("menus.peek-hint"));
            meta.lore(lore);
        });
        return shown;
    }

    private Component title(String key, Snapshot snapshot, ItemStack item) {
        return messages.get(key, Placeholder.unparsed("player", snapshot == null ? "" : snapshot.ownerName()),
                Placeholder.component("name", item == null ? Component.empty() : ItemNames.of(item)));
    }

    private ItemStack head(Snapshot snapshot) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        head.editMeta(SkullMeta.class, meta -> {
            meta.setOwningPlayer(Bukkit.getOfflinePlayer(snapshot.owner()));
            meta.displayName(
                    messages.itemLine("menus.info-name", Placeholder.unparsed("player", snapshot.ownerName())));
            meta.lore(List
                    .of(messages.itemLine("menus.info-lore", Placeholder.unparsed("age", age(snapshot.created())))));
        });
        return head;
    }

    private void fill(Inventory inv, int from, int to) {
        ItemStack glass = new ItemStack(settings.filler());
        glass.editMeta(meta -> meta.setHideTooltip(true));
        for (int slot = from; slot < to; slot++)
            inv.setItem(slot, glass);
    }

    private static ItemStack named(Material material, Component name) {
        ItemStack item = new ItemStack(material);
        item.editMeta((ItemMeta meta) -> meta.displayName(name));
        return item;
    }

    static String age(Instant created) {
        long seconds = Math.max(0, Duration.between(created, Instant.now()).toSeconds());
        if (seconds < 60) return seconds + "s";
        if (seconds < 3600) return (seconds / 60) + "m";
        return (seconds / 3600) + "h";
    }
}
