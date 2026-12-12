package me.ichiban.itemshowcase.config;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.Reader;
import java.util.List;

// messages.yml, keys that are missing come from the one in the jar
public final class Messages {

    private static final MiniMessage MM = MiniMessage.miniMessage();

    private final YamlConfiguration file;
    private final TagResolver prefix;

    public Messages(File path, Reader bundled) {
        file = YamlConfiguration.loadConfiguration(path);
        file.setDefaults(YamlConfiguration.loadConfiguration(bundled));
        prefix = Placeholder.parsed("prefix", string("prefix"));
    }

    public String string(String key) {
        String value = file.getString(key);
        return value != null ? value : key;
    }

    public List<String> list(String key) {
        return file.getStringList(key);
    }

    public Component get(String key, TagResolver... tags) {
        return MM.deserialize(string(key), TagResolver.resolver(prefix, TagResolver.resolver(tags)));
    }

    // for item names and lore, minecraft makes them italic by default so this turns it off
    public Component itemLine(String key, TagResolver... tags) {
        return get(key, tags).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    public void send(Audience to, String key, TagResolver... tags) {
        to.sendMessage(get(key, tags));
    }

    public void sendList(Audience to, String key, TagResolver... tags) {
        TagResolver all = TagResolver.resolver(prefix, TagResolver.resolver(tags));
        for (String line : list(key))
            to.sendMessage(MM.deserialize(line, all));
    }
}
