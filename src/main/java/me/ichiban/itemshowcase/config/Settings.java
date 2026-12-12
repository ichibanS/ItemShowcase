package me.ichiban.itemshowcase.config;

import me.ichiban.itemshowcase.chat.ChatTag;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.slf4j.Logger;

import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public record Settings(Map<ChatTag, List<String>> aliases, int maxPerMessage, Duration cooldown,
        Duration snapshotLifetime, int maxSnapshots, boolean clickToPreviewItem, boolean peekIntoContainers,
        Material filler) {

    private static final Map<ChatTag, List<String>> DEFAULT_ALIASES = Map.of(ChatTag.ITEM,
            List.of("[item]", "[i]", "[hand]"), ChatTag.OFFHAND, List.of("[offhand]"), ChatTag.INVENTORY,
            List.of("[inv]", "[inventory]"), ChatTag.ENDER_CHEST, List.of("[ender]", "[ec]", "[enderchest]"));

    public static Settings load(FileConfiguration config, Logger log) {
        Map<ChatTag, List<String>> aliases = new EnumMap<>(ChatTag.class);
        for (ChatTag tag : ChatTag.values()) {
            ConfigurationSection section = config.getConfigurationSection("placeholders." + tag.getKey());
            if (section != null && !section.getBoolean("enabled", true)) continue;
            List<String> list = new ArrayList<>();
            List<String> raw = section != null && section.isList("aliases")
                    ? section.getStringList("aliases")
                    : DEFAULT_ALIASES.get(tag);
            for (String alias : raw) {
                if (alias != null && !alias.isBlank()) list.add(alias.trim());
            }
            if (!list.isEmpty()) aliases.put(tag, List.copyOf(list));
        }

        int max = config.getInt("limits.max-per-message", 3);
        if (max < 1) {
            log.warn("limits.max-per-message must be at least 1, using 1");
            max = 1;
        }
        Duration cooldown = Duration
                .ofMillis(Math.max(0, (long) (config.getDouble("limits.cooldown-seconds", 3) * 1000)));
        Duration lifetime = Duration.ofMinutes(Math.max(1, config.getLong("snapshots.expire-minutes", 10)));
        int maxStored = Math.max(10, config.getInt("snapshots.max-stored", 500));

        String fillerName = config.getString("menus.filler", "BLUE_STAINED_GLASS_PANE");
        Material filler = Material.matchMaterial(fillerName == null ? "" : fillerName.toUpperCase(Locale.ROOT));
        if (filler == null || !filler.isItem() || filler.isAir()) {
            log.warn("menus.filler '{}' is not an item, using BLUE_STAINED_GLASS_PANE", fillerName);
            filler = Material.BLUE_STAINED_GLASS_PANE;
        }

        return new Settings(Map.copyOf(aliases), max, cooldown, lifetime, maxStored,
                config.getBoolean("menus.click-to-preview-item", true),
                config.getBoolean("menus.peek-into-containers", true), filler);
    }
}
