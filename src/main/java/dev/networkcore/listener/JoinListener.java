package dev.networkcore.listener;

import dev.networkcore.event.ScheduleService;
import dev.networkcore.menu.JoinItemListener;
import dev.networkcore.message.MessageService;
import dev.networkcore.platform.PlatformDetector;
import dev.networkcore.teleport.LocationService;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Locale;

/** Entrada, saída e renascimento: mensagens, spawn e item de menu. */
public final class JoinListener implements Listener {

    private final JavaPlugin plugin;
    private final MessageService messages;
    private final PlatformDetector platform;
    private final LocationService locations;
    private final JoinItemListener joinItem;
    private final ScheduleService schedule;

    public JoinListener(JavaPlugin plugin, MessageService messages, PlatformDetector platform,
                        LocationService locations, JoinItemListener joinItem, ScheduleService schedule) {
        this.plugin = plugin;
        this.messages = messages;
        this.platform = platform;
        this.locations = locations;
        this.joinItem = joinItem;
        this.schedule = schedule;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (schedule.shouldBlock(player)) {
            return; // o ScheduleService cuida da expulsão
        }
        event.joinMessage(messages.has("join-message")
                ? messages.get("join-message", MessageService.ph("player", player.getName()))
                : null);

        String mode = plugin.getConfig().getString("spawn.on-join", "FIRST_JOIN").toUpperCase(Locale.ROOT);
        boolean firstJoin = !player.hasPlayedBefore();
        if (mode.equals("ALWAYS") || (mode.equals("FIRST_JOIN") && firstJoin)) {
            player.teleportAsync(locations.getSpawn());
        }

        messages.sendList(player, "welcome", MessageService.ph("player", player.getName()));
        if (platform.isBedrock(player)) {
            messages.sendList(player, "welcome-bedrock", MessageService.ph("player", player.getName()));
        }
        if (plugin.getConfig().getBoolean("join-item.give-on-join", true)) {
            joinItem.give(player);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        // Se o jogador foi expulso pelo horário, o ScheduleService (prioridade HIGH) anula a mensagem depois.
        event.quitMessage(messages.has("quit-message")
                ? messages.get("quit-message", MessageService.ph("player", event.getPlayer().getName()))
                : null);
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        if (!plugin.getConfig().getBoolean("spawn.on-respawn", true)) {
            return;
        }
        if (event.isBedSpawn() || event.isAnchorSpawn()) {
            return; // respeita cama e âncora de respawn
        }
        event.setRespawnLocation(locations.getSpawn());
    }
}
