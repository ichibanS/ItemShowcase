package me.ichiban.itemshowcase.item;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class ItemNames {

    private ItemNames() {
    }

    public static Component of(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (meta != null && meta.hasDisplayName()) {
            return meta.displayName();
        }
        TextColor rarity = rarityColor(item);
        if (meta != null && meta.hasItemName()) {
            return meta.itemName().colorIfAbsent(rarity);
        }
        // every player sees it in their own language
        return Component.translatable(item.translationKey()).color(rarity);
    }

    // getRarity is getting removed at some point, if its gone the names just turn white and chat still works
    @SuppressWarnings("removal")
    private static TextColor rarityColor(ItemStack item) {
        try {
            return switch (item.getRarity().name()) {
                case "UNCOMMON" -> NamedTextColor.YELLOW;
                case "RARE" -> NamedTextColor.AQUA;
                case "EPIC" -> NamedTextColor.LIGHT_PURPLE;
                default -> NamedTextColor.WHITE;
            };
        } catch (RuntimeException | LinkageError e) {
            return NamedTextColor.WHITE;
        }
    }
}
