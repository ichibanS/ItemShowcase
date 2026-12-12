package me.ichiban.itemshowcase.snapshot;

import me.ichiban.itemshowcase.chat.ChatTag;
import org.bukkit.inventory.ItemStack;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

// keeps the snapshots in memory for a bit so the chat links can open them, when its full the oldest ones go first
// synchronized because chat isnt on the main thread but the menus are
public final class Snapshots {

    private static final char[] ID_CHARS = "abcdefghijkmnpqrstuvwxyz23456789".toCharArray();

    private final Clock clock;
    private final LinkedHashMap<String, Snapshot> byId = new LinkedHashMap<>();
    private Duration lifetime = Duration.ofMinutes(10);
    private int capacity = 500;

    public Snapshots(Clock clock) {
        this.clock = clock;
    }

    public synchronized void configure(Duration lifetime, int capacity) {
        this.lifetime = lifetime;
        this.capacity = capacity;
        trim();
    }

    public synchronized Snapshot create(UUID owner, String ownerName, ChatTag kind, ItemStack[] contents) {
        String id;
        do {
            id = randomId();
        } while (byId.containsKey(id));
        Snapshot snapshot = new Snapshot(id, owner, ownerName, kind, contents, clock.instant());
        byId.put(id, snapshot);
        trim();
        return snapshot;
    }

    public synchronized Optional<Snapshot> get(String id) {
        Snapshot snapshot = byId.get(id);
        if (snapshot == null) return Optional.empty();
        if (expired(snapshot, clock.instant())) {
            byId.remove(id);
            return Optional.empty();
        }
        return Optional.of(snapshot);
    }

    public synchronized void remove(String id) {
        byId.remove(id);
    }

    public synchronized void purgeExpired() {
        Instant now = clock.instant();
        byId.values().removeIf(s -> expired(s, now));
    }

    public synchronized int size() {
        return byId.size();
    }

    public synchronized void clear() {
        byId.clear();
    }

    private boolean expired(Snapshot snapshot, Instant now) {
        return snapshot.created().plus(lifetime).isBefore(now);
    }

    private void trim() {
        Iterator<Map.Entry<String, Snapshot>> it = byId.entrySet().iterator();
        while (byId.size() > capacity && it.hasNext()) {
            it.next();
            it.remove();
        }
    }

    private static String randomId() {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        char[] id = new char[8];
        for (int i = 0; i < id.length; i++)
            id[i] = ID_CHARS[random.nextInt(ID_CHARS.length)];
        return new String(id);
    }
}
