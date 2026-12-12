package me.ichiban.itemshowcase;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentIteratorType;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public abstract class ShowcaseTestBase {

    protected ServerMock server;
    protected ItemShowcase plugin;
    protected PlayerMock player;

    @BeforeEach
    void startServer() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(ItemShowcase.class);
        player = server.addPlayer("Ichiban");
    }

    @AfterEach
    void stopServer() {
        MockBukkit.unmock();
    }

    protected static String plain(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }

    protected static List<Component> all(Component root) {
        List<Component> out = new ArrayList<>();
        root.iterable(ComponentIteratorType.DEPTH_FIRST).forEach(out::add);
        return out;
    }

    protected static boolean any(Component root, Predicate<Component> test) {
        return all(root).stream().anyMatch(test);
    }

    protected static String viewId(Component root) {
        return all(root).stream().map(Component::clickEvent)
                .filter(e -> e != null && e.action() == ClickEvent.Action.RUN_COMMAND)
                .map(e -> e.payload() instanceof ClickEvent.Payload.Text text ? text.value() : "")
                .filter(v -> v.startsWith("/itemshowcase view ")).map(v -> v.substring("/itemshowcase view ".length()))
                .findFirst().orElseThrow(() -> new AssertionError("no view click in " + plain(root)));
    }

    protected void setConfig(String path, Object value) {
        plugin.getConfig().set(path, value);
        plugin.saveConfig();
        plugin.reload();
    }
}
