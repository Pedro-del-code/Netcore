package dev.networkcore.teleport;

import dev.networkcore.message.MessageService;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Teleporte com contagem regressiva opcional, cancelado se o jogador se mover. */
public final class TeleportService implements Listener {

    private record Pending(BukkitTask task, Location origin) {
    }

    private final JavaPlugin plugin;
    private final MessageService messages;
    private final Map<UUID, Pending> pending = new HashMap<>();

    public TeleportService(JavaPlugin plugin, MessageService messages) {
        this.plugin = plugin;
        this.messages = messages;
    }

    /**
     * @param label texto simples que aparece nas mensagens (ex.: "Spawn")
     */
    public void teleport(Player player, Location destination, String label) {
        cancelPending(player);
        int delay = plugin.getConfig().getInt("teleport.delay-seconds", 3);
        if (delay <= 0 || player.hasPermission("networkcore.teleport.bypass")) {
            execute(player, destination, label);
            return;
        }
        messages.send(player, "teleport-wait",
                MessageService.ph("seconds", delay), MessageService.ph("destination", label));
        UUID id = player.getUniqueId();
        BukkitTask task = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            pending.remove(id);
            if (player.isOnline()) {
                execute(player, destination, label);
            }
        }, delay * 20L);
        pending.put(id, new Pending(task, player.getLocation()));
    }

    private void execute(Player player, Location destination, String label) {
        player.teleportAsync(destination).thenAccept(success -> {
            if (success) {
                messages.send(player, "teleport-done", MessageService.ph("destination", label));
            } else {
                messages.send(player, "teleport-failed");
            }
        });
    }

    private boolean cancelPending(Player player) {
        Pending p = pending.remove(player.getUniqueId());
        if (p == null) {
            return false;
        }
        p.task().cancel();
        return true;
    }

    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (pending.isEmpty() || !plugin.getConfig().getBoolean("teleport.cancel-on-move", true)) {
            return;
        }
        Pending p = pending.get(event.getPlayer().getUniqueId());
        Location to = event.getTo();
        if (p == null || to == null) {
            return;
        }
        Location o = p.origin();
        if (to.getBlockX() != o.getBlockX() || to.getBlockY() != o.getBlockY()
                || to.getBlockZ() != o.getBlockZ()) {
            cancelPending(event.getPlayer());
            messages.send(event.getPlayer(), "teleport-cancelled");
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        cancelPending(event.getPlayer());
    }
}
