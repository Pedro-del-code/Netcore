package dev.networkcore.command;

import dev.networkcore.message.MessageService;
import dev.networkcore.rank.RankListener;
import dev.networkcore.rank.RankProvider;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

/**
 * /rank [jogador]: mostra grupo e prefixo vindos do LuckPerms.
 * A promoção/rebaixamento é feita pelos comandos do próprio LuckPerms
 * (ver config/luckperms-setup.txt).
 */
public final class RankCommand implements TabExecutor {

    private final RankProvider ranks;
    private final MessageService messages;

    public RankCommand(RankProvider ranks, MessageService messages) {
        this.ranks = ranks;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!ranks.isAvailable()) {
            messages.send(sender, "rank-unavailable");
            return true;
        }
        Player target;
        if (args.length > 0) {
            target = Bukkit.getPlayerExact(args[0]);
            if (target == null) {
                messages.send(sender, "player-not-found", MessageService.ph("player", args[0]));
                return true;
            }
        } else if (sender instanceof Player self) {
            target = self;
        } else {
            messages.send(sender, "players-only");
            return true;
        }
        messages.sendList(sender, "rank-info",
                MessageService.ph("player", target.getName()),
                MessageService.ph("group", ranks.getPrimaryGroup(target)),
                net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.component(
                        "rank_prefix", RankListener.legacy(ranks.getPrefix(target))));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length != 1) {
            return List.of();
        }
        String typed = args[0].toLowerCase(Locale.ROOT);
        return Bukkit.getOnlinePlayers().stream().map(Player::getName)
                .filter(n -> n.toLowerCase(Locale.ROOT).startsWith(typed)).toList();
    }
}
