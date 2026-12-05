package dev.networkcore.command;

import dev.networkcore.message.MessageService;
import dev.networkcore.mission.MissionManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.List;

/** /missoes: mostra as missões diárias (somente chat, compatível com Bedrock). */
public final class MissionCommand implements TabExecutor {

    private final MissionManager missions;
    private final MessageService messages;

    public MissionCommand(MissionManager missions, MessageService messages) {
        this.missions = missions;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (sender instanceof Player player) {
            missions.sendOverview(player);
        } else {
            messages.send(sender, "players-only");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return List.of();
    }
}
