package dev.networkcore.command;

import dev.networkcore.menu.ModeMenu;
import dev.networkcore.message.MessageService;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

/** /modos abre o menu; /modos [modo] vai direto (alternativa em texto para o Bedrock). */
public final class ModesCommand implements TabExecutor {

    private final ModeMenu menu;
    private final MessageService messages;

    public ModesCommand(ModeMenu menu, MessageService messages) {
        this.menu = menu;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "players-only");
            return true;
        }
        if (args.length == 0) {
            menu.open(player);
        } else {
            menu.select(player, args[0].toLowerCase(Locale.ROOT));
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length != 1) {
            return List.of();
        }
        String typed = args[0].toLowerCase(Locale.ROOT);
        return menu.modeIds().stream().filter(id -> id.startsWith(typed)).sorted().toList();
    }
}
