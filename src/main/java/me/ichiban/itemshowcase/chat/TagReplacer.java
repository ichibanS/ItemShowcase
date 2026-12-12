package me.ichiban.itemshowcase.chat;

import me.ichiban.itemshowcase.ItemShowcase;
import me.ichiban.itemshowcase.config.Messages;
import me.ichiban.itemshowcase.config.Settings;
import me.ichiban.itemshowcase.item.Hovers;
import me.ichiban.itemshowcase.item.ItemNames;
import me.ichiban.itemshowcase.snapshot.Snapshot;
import me.ichiban.itemshowcase.snapshot.Snapshots;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextReplacementConfig;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

// turns [item], [inv] and the others into stuff you can hover and click
// chat is async but inventories are main thread only, so just the copying happens there
public final class TagReplacer {

    public static final String BYPASS_COOLDOWN = "itemshowcase.bypass.cooldown";
    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();

    public record Replaced(Component message, boolean changed, List<Component> notices, List<String> snapshots,
            Long previousUse) {
        Replaced(Component message, boolean changed, List<Component> notices) {
            this(message, changed, notices, List.of(), null);
        }
    }

    private record Belongings(ItemStack main, ItemStack off, ItemStack[] inventory, ItemStack[] ender) {
    }

    private final ItemShowcase plugin;
    private final Settings settings;
    private final Messages messages;
    private final Snapshots snapshots;
    private final Map<String, ChatTag> byAlias = new HashMap<>();
    private final Pattern pattern;
    private final Map<UUID, Long> lastUse = new ConcurrentHashMap<>();

    public TagReplacer(ItemShowcase plugin) {
        this.plugin = plugin;
        this.settings = plugin.getSettings();
        this.messages = plugin.getMessages();
        this.snapshots = plugin.getSnapshots();
        settings.aliases()
                .forEach((tag, aliases) -> aliases.forEach(a -> byAlias.putIfAbsent(a.toLowerCase(Locale.ROOT), tag)));
        this.pattern = byAlias.isEmpty()
                ? null
                : Pattern.compile(
                        byAlias.keySet().stream().sorted(Comparator.comparingInt(String::length).reversed())
                                .map(Pattern::quote).collect(Collectors.joining("|")),
                        Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    }

    public Replaced replaceTags(Player player, Component message) {
        Replaced unchanged = new Replaced(message, false, List.of());
        if (pattern == null) return unchanged;

        Set<ChatTag> wanted = EnumSet.noneOf(ChatTag.class);
        Matcher matcher = pattern.matcher(PLAIN.serialize(message));
        while (matcher.find()) {
            ChatTag tag = byAlias.get(matcher.group().toLowerCase(Locale.ROOT));
            if (tag != null && player.hasPermission(tag.getPermission())) wanted.add(tag);
        }
        if (wanted.isEmpty()) return unchanged;

        long now = System.currentTimeMillis();
        long wait = cooldownLeft(player, now);
        if (wait > 0) {
            String seconds = String.valueOf((long) Math.ceil(wait / 1000.0));
            return new Replaced(message, false,
                    List.of(messages.get("errors.cooldown", Placeholder.unparsed("seconds", seconds))));
        }

        Belongings belongings = onMainThread(() -> capture(player, wanted));
        if (belongings == null) return unchanged;

        Map<ChatTag, Component> built = new EnumMap<>(ChatTag.class);
        List<Component> notices = new ArrayList<>();
        List<String> created = new ArrayList<>();
        for (ChatTag tag : wanted) {
            Component component = build(tag, player, belongings, created);
            if (component != null) built.put(tag, component);
            else if (tag.singleItem() && notices.isEmpty()) notices.add(messages.get("errors.empty-hand"));
        }
        if (built.isEmpty()) return new Replaced(message, false, notices);

        // past the limit per message they just stay as typed
        AtomicInteger used = new AtomicInteger();
        Component replaced = message
                .replaceText(TextReplacementConfig.builder().match(pattern).replacement((match, original) -> {
                    Component component = built.get(byAlias.get(match.group().toLowerCase(Locale.ROOT)));
                    if (component == null || used.get() >= settings.maxPerMessage()) return original;
                    used.incrementAndGet();
                    return component;
                }).build());
        if (used.get() == 0) {
            created.forEach(snapshots::remove);
            return new Replaced(message, false, notices);
        }

        Long previous = lastUse.put(player.getUniqueId(), now);
        return new Replaced(replaced, true, notices, List.copyOf(created), previous);
    }

    public void undo(Player player, Replaced result) {
        if (!result.changed()) return;
        if (result.previousUse() == null) lastUse.remove(player.getUniqueId());
        else
            lastUse.put(player.getUniqueId(), result.previousUse());
        result.snapshots().forEach(snapshots::remove);
    }

    public void forget(UUID player) {
        lastUse.remove(player);
    }

    private long cooldownLeft(Player player, long now) {
        Long last = lastUse.get(player.getUniqueId());
        if (last == null || player.hasPermission(BYPASS_COOLDOWN)) return 0;
        return last + settings.cooldown().toMillis() - now;
    }

    private Belongings capture(Player player, Set<ChatTag> wanted) {
        PlayerInventory inventory = player.getInventory();
        return new Belongings(wanted.contains(ChatTag.ITEM) ? copy(inventory.getItemInMainHand()) : null,
                wanted.contains(ChatTag.OFFHAND) ? copy(inventory.getItemInOffHand()) : null,
                wanted.contains(ChatTag.INVENTORY) ? copy(playerSlots(inventory)) : null,
                wanted.contains(ChatTag.ENDER_CHEST) ? copy(player.getEnderChest().getContents()) : null);
    }

    private Component build(ChatTag tag, Player player, Belongings belongings, List<String> created) {
        return switch (tag) {
            case ITEM -> single(player, tag, belongings.main(), created);
            case OFFHAND -> single(player, tag, belongings.off(), created);
            case INVENTORY -> container(player, tag, belongings.inventory(), "chat.inventory", created);
            case ENDER_CHEST -> container(player, tag, belongings.ender(), "chat.enderchest", created);
        };
    }

    private Component single(Player player, ChatTag tag, ItemStack item, List<String> created) {
        if (item == null || item.isEmpty()) return null;
        Component amount = item.getAmount() > 1
                ? messages.get("chat.amount", Placeholder.unparsed("count", String.valueOf(item.getAmount())))
                : Component.empty();
        Component component = messages.get("chat.item", Placeholder.component("name", ItemNames.of(item)),
                Placeholder.component("amount", amount)).hoverEvent(Hovers.of(item));
        if (settings.clickToPreviewItem()) {
            Snapshot snapshot = snapshots.create(player.getUniqueId(), player.getName(), tag, new ItemStack[]{item});
            created.add(snapshot.id());
            component = component.clickEvent(view(snapshot));
        }
        return component;
    }

    private Component container(Player player, ChatTag tag, ItemStack[] contents, String key, List<String> created) {
        Snapshot snapshot = snapshots.create(player.getUniqueId(), player.getName(), tag, contents);
        created.add(snapshot.id());
        return messages
                .get(key, Placeholder.unparsed("player", player.getName()),
                        Placeholder.component("display_name", player.displayName()))
                .hoverEvent(HoverEvent.showText(messages.get("chat.click-to-view"))).clickEvent(view(snapshot));
    }

    private static ClickEvent view(Snapshot snapshot) {
        return ClickEvent.runCommand("/itemshowcase view " + snapshot.id());
    }

    private <T> T onMainThread(Supplier<T> task) {
        if (Bukkit.isPrimaryThread()) return task.get();
        // if the server is lagging or shutting down just send the message as typed, dont block the chat
        try {
            return Bukkit.getScheduler().callSyncMethod(plugin, task::get).get(2, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } catch (ExecutionException | TimeoutException | CancellationException e) {
            plugin.getSLF4JLogger().debug("Could not read the inventory in time", e);
            return null;
        }
    }

    // made by hand because getContents() isnt the same on every version
    private static ItemStack[] playerSlots(PlayerInventory inventory) {
        ItemStack[] slots = new ItemStack[Snapshot.INVENTORY_SLOTS];
        ItemStack[] storage = inventory.getStorageContents();
        ItemStack[] armor = inventory.getArmorContents();
        System.arraycopy(storage, 0, slots, 0, Math.min(Snapshot.BOOTS, storage.length));
        System.arraycopy(armor, 0, slots, Snapshot.BOOTS, Math.min(4, armor.length));
        slots[Snapshot.OFFHAND] = inventory.getItemInOffHand();
        return slots;
    }

    private static ItemStack copy(ItemStack item) {
        return item == null || item.isEmpty() ? null : item.clone();
    }

    private static ItemStack[] copy(ItemStack[] items) {
        ItemStack[] out = new ItemStack[items.length];
        for (int i = 0; i < items.length; i++)
            out[i] = copy(items[i]);
        return out;
    }
}
