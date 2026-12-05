package dev.networkcore.command;

import dev.networkcore.message.MessageService;
import dev.networkcore.teleport.LocationService;
import dev.networkcore.teleport.TeleportService;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

/** /spawn, /setspawn, /warp, /warps, /setwarp e /delwarp. */
public final class SpawnCommands implements TabExecutor {

    private final LocationService locations;
    private final TeleportService teleports;
    private final MessageService messages;

    public SpawnCommands(LocationService locations, TeleportService teleports, MessageService messages) {
        this.locations = locations;
        this.teleports = teleports;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "players-only");
            return true;
        }
        switch (command.getName().toLowerCase(Locale.ROOT)) {
            case "spawn" -> teleports.teleport(player, locations.getSpawn(), "Spawn");
            case "setspawn" -> setSpawn(player);
            case "warp" -> warp(player, args);
            case "warps" -> listWarps(player);
            case "setwarp" -> setWarp(player, args);
            case "delwarp" -> deleteWarp(player, args);
            default -> {
                return false;
            }
        }
        return true;
    }

    private void setSpawn(Player player) {
        Location here = player.getLocation();
        locations.setSpawn(here);
        // Mantém o spawn vanilla do mundo alinhado (novos jogadores e bússolas).
        here.getWorld().setSpawnLocation(here);
        messages.send(player, "spawn-set");
    }

    private void warp(Player player, String[] args) {
        if (args.length < 1) {
            messages.send(player, "warp-usage");
            listWarps(player);
            return;
        }
        Location destination = locations.getWarp(args[0]);
        if (destination == null) {
            messages.send(player, "warp-not-found", MessageService.ph("warp", args[0]));
            return;
        }
        teleports.teleport(player, destination, args[0].toLowerCase(Locale.ROOT));
    }

    private void listWarps(Player player) {
        var names = locations.getWarpNames();
        if (names.isEmpty()) {
            messages.send(player, "warp-list-empty");
        } else {
            messages.send(player, "warp-list", MessageService.ph("list", String.join(", ", names)));
        }
    }

    private void setWarp(Player player, String[] args) {
        if (args.length < 1) {
            messages.send(player, "warp-usage");
            return;
        }
        if (locations.setWarp(args[0], player.getLocation())) {
            messages.send(player, "warp-set", MessageService.ph("warp", args[0].toLowerCase(Locale.ROOT)));
        } else {
            messages.send(player, "warp-invalid-name");
        }
    }

    private void deleteWarp(Player player, String[] args) {
        if (args.length < 1) {
            messages.send(player, "warp-usage");
            return;
        }
        if (locations.deleteWarp(args[0])) {
            messages.send(player, "warp-deleted", MessageService.ph("warp", args[0].toLowerCase(Locale.ROOT)));
        } else {
            messages.send(player, "warp-not-found", MessageService.ph("warp", args[0]));
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        String name = command.getName().toLowerCase(Locale.ROOT);
        if (args.length == 1 && (name.equals("warp") || name.equals("delwarp") || name.equals("setwarp"))) {
            String typed = args[0].toLowerCase(Locale.ROOT);
            return locations.getWarpNames().stream().filter(w -> w.startsWith(typed)).toList();
        }
        return List.of();
    }
}
