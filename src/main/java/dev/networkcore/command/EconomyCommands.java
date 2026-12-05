package dev.networkcore.command;

import dev.networkcore.economy.EconomyService;
import dev.networkcore.message.MessageService;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** /saldo, /pagar e /eco (give, take, set). */
public final class EconomyCommands implements TabExecutor {

    private final EconomyService economy;
    private final MessageService messages;

    public EconomyCommands(EconomyService economy, MessageService messages) {
        this.economy = economy;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        switch (command.getName().toLowerCase(Locale.ROOT)) {
            case "saldo" -> balance(sender, args);
            case "pagar" -> pay(sender, args);
            case "eco" -> admin(sender, args);
            default -> {
                return false;
            }
        }
        return true;
    }

    /** Jogador online ou, se não estiver, um já conhecido pelo servidor. */
    private Optional<OfflinePlayer> findPlayer(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            return Optional.of(online);
        }
        return Optional.ofNullable(Bukkit.getOfflinePlayerIfCached(name));
    }

    private Long parseAmount(CommandSender sender, String text) {
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException e) {
            messages.send(sender, "invalid-number", MessageService.ph("value", text));
            return null;
        }
    }

    private void balance(CommandSender sender, String[] args) {
        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                messages.send(sender, "players-only");
                return;
            }
            messages.send(player, "balance-self",
                    MessageService.ph("amount", economy.format(economy.getBalance(player.getUniqueId()))));
            return;
        }
        if (!sender.hasPermission("networkcore.economy.balance.others")) {
            messages.send(sender, "no-permission");
            return;
        }
        Optional<OfflinePlayer> target = findPlayer(args[0]);
        if (target.isEmpty()) {
            messages.send(sender, "player-not-found", MessageService.ph("player", args[0]));
            return;
        }
        messages.send(sender, "balance-other",
                MessageService.ph("player", args[0]),
                MessageService.ph("amount", economy.format(economy.getBalance(target.get().getUniqueId()))));
    }

    private void pay(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "players-only");
            return;
        }
        if (args.length < 2) {
            messages.send(player, "pay-usage");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            messages.send(player, "player-not-found", MessageService.ph("player", args[0]));
            return;
        }
        if (target.getUniqueId().equals(player.getUniqueId())) {
            messages.send(player, "pay-self");
            return;
        }
        Long amount = parseAmount(player, args[1]);
        if (amount == null) {
            return;
        }
        if (amount <= 0) {
            messages.send(player, "pay-invalid-amount");
            return;
        }
        if (!economy.withdraw(player.getUniqueId(), amount)) {
            messages.send(player, "pay-insufficient");
            return;
        }
        economy.deposit(target.getUniqueId(), amount);
        String formatted = economy.format(amount);
        messages.send(player, "pay-sent",
                MessageService.ph("amount", formatted), MessageService.ph("player", target.getName()));
        messages.send(target, "pay-received",
                MessageService.ph("amount", formatted), MessageService.ph("player", player.getName()));
    }

    private void admin(CommandSender sender, String[] args) {
        if (args.length < 3) {
            messages.send(sender, "eco-usage");
            return;
        }
        String action = args[0].toLowerCase(Locale.ROOT);
        if (!List.of("give", "take", "set").contains(action)) {
            messages.send(sender, "eco-usage");
            return;
        }
        Optional<OfflinePlayer> target = findPlayer(args[1]);
        if (target.isEmpty()) {
            messages.send(sender, "player-not-found", MessageService.ph("player", args[1]));
            return;
        }
        Long amount = parseAmount(sender, args[2]);
        if (amount == null) {
            return;
        }
        if (amount < 0 || (!action.equals("set") && amount == 0)) {
            messages.send(sender, "pay-invalid-amount");
            return;
        }
        var id = target.get().getUniqueId();
        switch (action) {
            case "give" -> economy.deposit(id, amount);
            case "set" -> economy.set(id, amount);
            default -> {
                if (!economy.withdraw(id, amount)) {
                    messages.send(sender, "pay-insufficient");
                    return;
                }
            }
        }
        messages.send(sender, "eco-done",
                MessageService.ph("player", args[1]),
                MessageService.ph("amount", economy.format(economy.getBalance(id))));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        String name = command.getName().toLowerCase(Locale.ROOT);
        boolean playerArg = (name.equals("pagar") && args.length == 1)
                || (name.equals("saldo") && args.length == 1)
                || (name.equals("eco") && args.length == 2);
        if (name.equals("eco") && args.length == 1) {
            return List.of("give", "take", "set").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
        }
        if (playerArg) {
            String typed = args[args.length - 1].toLowerCase(Locale.ROOT);
            return Bukkit.getOnlinePlayers().stream().map(Player::getName)
                    .filter(n -> n.toLowerCase(Locale.ROOT).startsWith(typed)).toList();
        }
        return List.of();
    }
}
