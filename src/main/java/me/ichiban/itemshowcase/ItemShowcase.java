package me.ichiban.itemshowcase;

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import me.ichiban.itemshowcase.chat.ChatListener;
import me.ichiban.itemshowcase.chat.TagReplacer;
import me.ichiban.itemshowcase.command.ShowcaseCommand;
import me.ichiban.itemshowcase.config.Messages;
import me.ichiban.itemshowcase.config.Settings;
import me.ichiban.itemshowcase.menu.PreviewListener;
import me.ichiban.itemshowcase.menu.Previews;
import me.ichiban.itemshowcase.snapshot.Snapshots;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.time.Clock;

public class ItemShowcase extends JavaPlugin { // cant be final, MockBukkit extends it in the tests

    private final Snapshots snapshots = new Snapshots(Clock.systemUTC());
    private Settings settings;
    private Messages messages;
    private TagReplacer replacer;
    private Previews previews;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        if (!new File(getDataFolder(), "messages.yml").exists()) saveResource("messages.yml", false);
        reload();

        Bukkit.getPluginManager().registerEvents(new ChatListener(this), this);
        Bukkit.getPluginManager().registerEvents(new PreviewListener(this), this);

        ShowcaseCommand command = new ShowcaseCommand(this);
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS,
                event -> command.register(event.registrar()));

        long minute = 20L * 60;
        getServer().getScheduler().runTaskTimerAsynchronously(this, snapshots::purgeExpired, minute, minute);
    }

    @Override
    public void onDisable() {
        getServer().getScheduler().cancelTasks(this);
        if (previews != null) previews.closeAll();
        snapshots.clear();
    }

    public void reload() {
        reloadConfig();
        settings = Settings.load(getConfig(), getSLF4JLogger());
        messages = new Messages(new File(getDataFolder(), "messages.yml"), getTextResource("messages.yml"));
        snapshots.configure(settings.snapshotLifetime(), settings.maxSnapshots());
        replacer = new TagReplacer(this);
        previews = new Previews(this);
    }

    public Settings getSettings() { return settings; }

    public Messages getMessages() { return messages; }

    public Snapshots getSnapshots() { return snapshots; }

    public TagReplacer getReplacer() { return replacer; }

    public Previews getPreviews() { return previews; }
}
