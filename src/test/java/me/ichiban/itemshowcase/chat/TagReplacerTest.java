package me.ichiban.itemshowcase.chat;

import me.ichiban.itemshowcase.ShowcaseTestBase;
import me.ichiban.itemshowcase.snapshot.Snapshot;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TagReplacerTest extends ShowcaseTestBase {

    private TagReplacer.Replaced chat(String text) {
        return plugin.getReplacer().replaceTags(player, Component.text(text));
    }

    @Test
    void itemBecomesAHoverableClickableItem() {
        player.getInventory().setItemInMainHand(new ItemStack(Material.DIAMOND_SWORD));

        TagReplacer.Replaced result = chat("look at this [item]!");

        assertTrue(result.changed());
        assertFalse(plain(result.message()).contains("[item]"), "the placeholder is replaced");
        assertTrue(plain(result.message()).startsWith("look at this ["), "text around it is kept");
        assertTrue(
                any(result.message(),
                        c -> c.hoverEvent() != null && c.hoverEvent().action() == HoverEvent.Action.SHOW_ITEM),
                "hovering shows the real item tooltip");
        Snapshot snapshot = plugin.getSnapshots().get(viewId(result.message())).orElseThrow();
        assertEquals(ChatTag.ITEM, snapshot.kind());
        assertEquals(Material.DIAMOND_SWORD, snapshot.item(0).getType());
    }

    @Test
    void amountIsShownForStacks() {
        player.getInventory().setItemInMainHand(new ItemStack(Material.DIAMOND, 32));
        assertTrue(plain(chat("[item]").message()).contains("32×"));
    }

    @Test
    void placeholdersIgnoreCaseAndAliases() {
        player.getInventory().setItemInMainHand(new ItemStack(Material.STONE));
        assertTrue(chat("[ITEM]").changed());
        player.setOp(true); // so the cooldown doesnt block the next ones
        assertTrue(chat("[i]").changed());
        assertTrue(chat("[Hand]").changed());
    }

    @Test
    void emptyHandKeepsTheTextAndTellsThePlayer() {
        TagReplacer.Replaced result = chat("my [item]");
        assertFalse(result.changed());
        assertEquals("my [item]", plain(result.message()));
        assertEquals(1, result.notices().size());
    }

    @Test
    void inventoryOpensACopyOfAllSlots() {
        player.getInventory().setItem(0, new ItemStack(Material.BOW));
        player.getInventory().setHelmet(new ItemStack(Material.DIAMOND_HELMET));

        TagReplacer.Replaced result = chat("[inv]");

        assertTrue(result.changed());
        assertTrue(plain(result.message()).contains("Ichiban's inventory"));
        Snapshot snapshot = plugin.getSnapshots().get(viewId(result.message())).orElseThrow();
        assertEquals(41, snapshot.size());
        assertEquals(Material.BOW, snapshot.item(0).getType());
        assertEquals(Material.DIAMOND_HELMET, snapshot.item(39).getType());
    }

    @Test
    void snapshotsDontFollowTheRealInventory() {
        player.getInventory().setItem(0, new ItemStack(Material.BOW));
        Snapshot snapshot = plugin.getSnapshots().get(viewId(chat("[inv]").message())).orElseThrow();

        player.getInventory().setItem(0, new ItemStack(Material.STICK));
        assertEquals(Material.BOW, snapshot.item(0).getType());

        snapshot.item(0).setAmount(42); // changing the copy you get back doesnt do anything either
        assertEquals(1, snapshot.item(0).getAmount());
    }

    @Test
    void enderChestIsShown() {
        player.getEnderChest().setItem(4, new ItemStack(Material.ELYTRA));
        Snapshot snapshot = plugin.getSnapshots().get(viewId(chat("[ender]").message())).orElseThrow();
        assertEquals(ChatTag.ENDER_CHEST, snapshot.kind());
        assertEquals(Material.ELYTRA, snapshot.item(4).getType());
    }

    @Test
    void cooldownStopsSpamButNotOps() {
        player.getInventory().setItemInMainHand(new ItemStack(Material.STONE));
        assertTrue(chat("[item]").changed());

        TagReplacer.Replaced second = chat("[item]");
        assertFalse(second.changed());
        assertEquals(1, second.notices().size(), "the player is told to wait");

        player.setOp(true); // ops have itemshowcase.bypass.cooldown
        assertTrue(chat("[item]").changed());
    }

    @Test
    void aCancelledMessageGivesTheCooldownBackAndForgetsItsSnapshot() {
        player.getInventory().setItemInMainHand(new ItemStack(Material.STONE));
        TagReplacer.Replaced first = chat("[item]");
        String id = viewId(first.message());
        assertTrue(plugin.getSnapshots().get(id).isPresent());

        plugin.getReplacer().undo(player, first); // a mute plugin cancelled it
        assertFalse(plugin.getSnapshots().get(id).isPresent(), "nobody saw it, so nothing to open");
        assertTrue(chat("[item]").changed(), "and the player isn't on cooldown");
    }

    @Test
    void permissionIsChecked() {
        player.getInventory().setItemInMainHand(new ItemStack(Material.STONE));
        player.addAttachment(plugin, "itemshowcase.use.item", false);
        assertFalse(chat("[item]").changed());
    }

    @Test
    void limitPerMessageLeavesExtrasAsText() {
        setConfig("limits.max-per-message", 1);
        player.getInventory().setItemInMainHand(new ItemStack(Material.STONE));

        String text = plain(chat("[item] and [item]").message());
        assertTrue(text.endsWith("and [item]"), "the second one stays as typed: " + text);
    }

    @Test
    void disabledPlaceholderDoesNothing() {
        setConfig("placeholders.inventory.enabled", false);
        assertFalse(chat("[inv]").changed());
    }

    @Test
    void clickToPreviewCanBeTurnedOff() {
        setConfig("menus.click-to-preview-item", false);
        player.getInventory().setItemInMainHand(new ItemStack(Material.STONE));
        Component message = chat("[item]").message();
        assertTrue(any(message, c -> c.hoverEvent() != null), "hover still works");
        assertFalse(any(message, c -> c.clickEvent() != null), "but there's nothing to click");
    }

    @Test
    void plainMessagesAreUntouched() {
        TagReplacer.Replaced result = chat("hello [world]");
        assertFalse(result.changed());
        assertTrue(result.notices().isEmpty());
        assertNull(result.message().hoverEvent());
    }
}
