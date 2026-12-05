package dev.networkcore.command;

import dev.networkcore.NetworkCore;
import dev.networkcore.message.MessageService;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;

import java.util.List;
import java.util.Locale;

/** /networkcore reload | info (alias /nc). */
public final class CoreCommand implements TabExecutor {

    private final NetworkCore plugin;
    private final MessageService messages;

    public CoreCommand(NetworkCore plugin, MessageService messages) {
        this.plugin = plugin;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String sub = args.length == 0 ? "info" : args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "reload" -> {
                plugin.reloadAll();
                messages.send(sender, "reload-done");
            }
            case "info" -> info(sender);
            default -> sender.sendMessage(command.getUsage());
        }
        return true;
    }

    private void info(CommandSender sender) {
        messages.send(sender, "info-header");
        line(sender, "Versão", plugin.getPluginMeta().getVersion());
        line(sender, "Servidor", Bukkit.getVersion());
        line(sender, "Java", System.getProperty("java.version"));
        line(sender, "LuckPerms", enabled("LuckPerms"));
        line(sender, "Geyser", enabled("Geyser-Spigot"));
        line(sender, "Floodgate", enabled("floodgate"));
    }

    private String enabled(String pluginName) {
        return Bukkit.getPluginManager().isPluginEnabled(pluginName) ? "ativo" : "não encontrado";
    }

    private void line(CommandSender sender, String label, String value) {
        messages.send(sender, "info-line", MessageService.ph("label", label), MessageService.ph("value", value));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length != 1) {
            return List.of();
        }
        String typed = args[0].toLowerCase(Locale.ROOT);
        return List.of("reload", "info").stream().filter(s -> s.startsWith(typed)).toList();
    }
}
