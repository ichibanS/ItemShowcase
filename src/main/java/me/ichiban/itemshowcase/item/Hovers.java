package me.ichiban.itemshowcase.item;

import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.inventory.ItemStack;

public final class Hovers {

    private Hovers() {
    }

    public static HoverEvent<HoverEvent.ShowItem> of(ItemStack item) {
        try {
            return item.asHoverEvent();
        } catch (RuntimeException e) { // some server builds (and the test one) dont have it
            return HoverEvent.showItem(HoverEvent.ShowItem.showItem(item.getType().getKey(), item.getAmount()));
        }
    }
}
