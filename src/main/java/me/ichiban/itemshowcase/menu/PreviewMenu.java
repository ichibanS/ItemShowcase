package me.ichiban.itemshowcase.menu;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

// the preview menu, you can only look (PreviewListener cancels every click and drag)
public final class PreviewMenu implements InventoryHolder {

    private final PreviewMenu parent;
    private final Map<Integer, ItemStack> containers = new HashMap<>();
    private Inventory inventory;
    private int backSlot = -1;

    PreviewMenu(PreviewMenu parent) {
        this.parent = parent;
    }

    // the preview thats open in this view, null if its some other menu
    static PreviewMenu openFor(InventoryView view) {
        Inventory top = view.getTopInventory();
        // paper always has a top inventory but MockBukkit has none when nothing is open
        if (top == null) return null;
        InventoryHolder holder;
        try {
            holder = top.getHolder(false); // without copying the block state, this runs on every click
        } catch (RuntimeException e) {
            holder = top.getHolder();
        }
        return holder instanceof PreviewMenu menu ? menu : null;
    }

    void attach(Inventory inventory) {
        this.inventory = inventory;
    }

    void markContainer(int slot, ItemStack container) {
        containers.put(slot, container.clone());
    }

    void markBack(int slot) {
        this.backSlot = slot;
    }

    @Override
    public @NotNull Inventory getInventory() { return inventory; }

    public PreviewMenu getParent() { return parent; }

    public boolean isBack(int slot) {
        return parent != null && slot == backSlot;
    }

    public ItemStack containerAt(int slot) {
        ItemStack item = containers.get(slot);
        return item == null ? null : item.clone();
    }
}
