package me.ichiban.itemshowcase.item;

import org.bukkit.block.ShulkerBox;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.BundleMeta;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;

public final class Containers {

    private Containers() {
    }

    public static ItemStack[] contents(ItemStack item) {
        if (item == null || item.isEmpty()) return null;
        ItemMeta meta = item.getItemMeta();
        if (meta instanceof BlockStateMeta state && state.hasBlockState()
                && state.getBlockState() instanceof ShulkerBox box) {
            ItemStack[] items = box.getInventory().getContents();
            return Arrays.stream(items).anyMatch(i -> i != null && !i.isEmpty()) ? items : null;
        }
        if (meta instanceof BundleMeta bundle && bundle.hasItems()) {
            return bundle.getItems().toArray(ItemStack[]::new);
        }
        return null;
    }
}
