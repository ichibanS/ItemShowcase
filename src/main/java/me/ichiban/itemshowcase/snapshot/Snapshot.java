package me.ichiban.itemshowcase.snapshot;

import me.ichiban.itemshowcase.chat.ChatTag;
import org.bukkit.inventory.ItemStack;

import java.time.Instant;
import java.util.UUID;

// copy of what the player showed when they sent the message
// inventories have 41 slots like bukkit, hotbar first, then the main part, the armor from boots to helmet and offhand
public record Snapshot(String id, UUID owner, String ownerName, ChatTag kind, ItemStack[] contents, Instant created) {

    public static final int BOOTS = 36;
    public static final int LEGGINGS = 37;
    public static final int CHESTPLATE = 38;
    public static final int HELMET = 39;
    public static final int OFFHAND = 40;
    public static final int INVENTORY_SLOTS = 41;

    public Snapshot {
        ItemStack[] copy = new ItemStack[contents.length];
        for (int i = 0; i < contents.length; i++) {
            ItemStack item = contents[i];
            copy[i] = item == null || item.isEmpty() ? null : item.clone();
        }
        contents = copy;
    }

    public ItemStack item(int slot) {
        if (slot < 0 || slot >= contents.length || contents[slot] == null) return null;
        return contents[slot].clone();
    }

    public int size() {
        return contents.length;
    }
}
