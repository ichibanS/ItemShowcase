package me.ichiban.itemshowcase.snapshot;

import me.ichiban.itemshowcase.chat.ChatTag;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SnapshotsTest {

    private static final class TestClock extends Clock {
        Instant now = Instant.parse("2026-11-20T12:00:00Z");

        @Override
        public ZoneId getZone() { return ZoneId.of("UTC"); }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    private final TestClock clock = new TestClock();
    private final Snapshots store = new Snapshots(clock);
    private final UUID owner = UUID.randomUUID();

    @Test
    void storesAndFindsSnapshots() {
        Snapshot snapshot = store.create(owner, "Ichiban", ChatTag.INVENTORY, new ItemStack[41]);
        assertEquals(8, snapshot.id().length());
        assertTrue(store.get(snapshot.id()).isPresent());
        assertFalse(store.get("missing1").isPresent());
    }

    @Test
    void idsAreUnique() {
        Snapshot a = store.create(owner, "Ichiban", ChatTag.ITEM, new ItemStack[1]);
        Snapshot b = store.create(owner, "Ichiban", ChatTag.ITEM, new ItemStack[1]);
        assertNotEquals(a.id(), b.id());
    }

    @Test
    void snapshotsExpire() {
        store.configure(Duration.ofMinutes(10), 500);
        Snapshot snapshot = store.create(owner, "Ichiban", ChatTag.INVENTORY, new ItemStack[41]);

        clock.now = clock.now.plus(Duration.ofMinutes(9));
        assertTrue(store.get(snapshot.id()).isPresent(), "still valid after 9 minutes");

        clock.now = clock.now.plus(Duration.ofMinutes(2));
        assertFalse(store.get(snapshot.id()).isPresent(), "expired after 11 minutes");
    }

    @Test
    void purgeDropsOnlyExpiredSnapshots() {
        store.configure(Duration.ofMinutes(10), 500);
        store.create(owner, "Ichiban", ChatTag.ITEM, new ItemStack[1]);
        clock.now = clock.now.plus(Duration.ofMinutes(8));
        Snapshot fresh = store.create(owner, "Ichiban", ChatTag.ITEM, new ItemStack[1]);
        clock.now = clock.now.plus(Duration.ofMinutes(5));

        store.purgeExpired();
        assertEquals(1, store.size());
        assertTrue(store.get(fresh.id()).isPresent());
    }

    @Test
    void oldestAreDroppedWhenFull() {
        store.configure(Duration.ofMinutes(10), 10);
        Snapshot first = store.create(owner, "Ichiban", ChatTag.ITEM, new ItemStack[1]);
        for (int i = 0; i < 10; i++)
            store.create(owner, "Ichiban", ChatTag.ITEM, new ItemStack[1]);

        assertEquals(10, store.size());
        assertFalse(store.get(first.id()).isPresent(), "the oldest one made room");
    }
}
