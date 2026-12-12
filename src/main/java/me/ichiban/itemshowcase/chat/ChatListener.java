package me.ichiban.itemshowcase.chat;

import io.papermc.paper.event.player.AsyncChatEvent;
import me.ichiban.itemshowcase.ItemShowcase;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ChatListener implements Listener {

    private final ItemShowcase plugin;
    private final Map<AsyncChatEvent, TagReplacer.Replaced> waiting = new ConcurrentHashMap<>();

    public ChatListener(ItemShowcase plugin) {
        this.plugin = plugin;
    }

    // LOW so it runs before the chat format plugins and they wrap the finished message
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        TagReplacer.Replaced replaced = plugin.getReplacer().replaceTags(event.getPlayer(), event.message());
        if (replaced.changed()) event.message(replaced.message());
        if (replaced.changed() || !replaced.notices().isEmpty()) waiting.put(event, replaced);
    }

    // if a mute or anti spam plugin cancelled it, give the cooldown back
    @EventHandler(priority = EventPriority.MONITOR)
    public void afterChat(AsyncChatEvent event) {
        TagReplacer.Replaced replaced = waiting.remove(event);
        if (replaced == null) return;
        if (event.isCancelled()) plugin.getReplacer().undo(event.getPlayer(), replaced);
        else
            replaced.notices().forEach(event.getPlayer()::sendMessage);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.getReplacer().forget(event.getPlayer().getUniqueId());
    }
}
