package me.ichiban.itemshowcase.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import me.ichiban.itemshowcase.ItemShowcase;
import me.ichiban.itemshowcase.snapshot.Snapshot;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Optional;

public final class ShowcaseCommand {

    private final ItemShowcase plugin;

    public ShowcaseCommand(ItemShowcase plugin) {
        this.plugin = plugin;
    }

    public void register(Commands commands) {
        commands.register(Commands.literal("itemshowcase").executes(ctx -> help(ctx.getSource().getSender()))
                .then(Commands.literal("reload")
                        .requires(source -> source.getSender().hasPermission("itemshowcase.reload"))
                        .executes(ctx -> reload(ctx.getSource().getSender())))
                .then(Commands.literal("view").requires(source -> source.getSender().hasPermission("itemshowcase.view"))
                        .then(Commands.argument("id", StringArgumentType.word())
                                .executes(ctx -> view(ctx.getSource(), StringArgumentType.getString(ctx, "id")))))
                .build(), "Show off items, inventories and ender chests in chat", List.of("showcase"));
    }

    private int help(CommandSender sender) {
        plugin.getMessages().sendList(sender, "command.help",
                Placeholder.unparsed("version", plugin.getPluginMeta().getVersion()));
        return Command.SINGLE_SUCCESS;
    }

    private int reload(CommandSender sender) {
        plugin.getPreviews().closeAll();
        plugin.reload();
        plugin.getMessages().send(sender, "command.reloaded");
        return Command.SINGLE_SUCCESS;
    }

    private int view(CommandSourceStack source, String id) {
        if (!(source.getExecutor() instanceof Player player)) {
            plugin.getMessages().send(source.getSender(), "errors.players-only");
            return 0;
        }
        Optional<Snapshot> snapshot = plugin.getSnapshots().get(id);
        if (snapshot.isEmpty()) {
            plugin.getMessages().send(player, "errors.expired");
            return 0;
        }
        plugin.getPreviews().open(player, snapshot.get());
        return Command.SINGLE_SUCCESS;
    }
}
