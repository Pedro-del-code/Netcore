package dev.networkcore.event;

import dev.networkcore.message.MessageService;
import dev.networkcore.util.TimeUtil;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Horário de funcionamento (ex.: 06:00 às 21:00).
 *
 * Importante: este serviço NÃO liga nem desliga o servidor (isso é feito no
 * painel da hospedagem). Ele avisa os jogadores antes do fechamento, expulsa
 * quem estiver online depois do horário e barra entradas fora dele.
 * Quem tem a permissão {@code networkcore.schedule.bypass} (ops por padrão) ignora o horário.
 */
public final class ScheduleService implements Listener {

    private static final String BYPASS = "networkcore.schedule.bypass";

    private final JavaPlugin plugin;
    private final MessageService messages;
    private final Set<String> warned = new HashSet<>();
    private final Set<UUID> kickedOnJoin = new HashSet<>();

    private BukkitTask task;
    private boolean enabled;
    private boolean kickAtClose;
    private ZoneId zone = ZoneId.systemDefault();
    private LocalTime open = LocalTime.of(6, 0);
    private LocalTime close = LocalTime.of(21, 0);
    private List<Integer> warnMinutes = List.of();

    public ScheduleService(JavaPlugin plugin, MessageService messages) {
        this.plugin = plugin;
        this.messages = messages;
    }

    /** Lê a config e (re)inicia a verificação periódica. */
    public void start() {
        stop();
        FileConfiguration c = plugin.getConfig();
        enabled = c.getBoolean("schedule.enabled", true);
        kickAtClose = c.getBoolean("schedule.kick-at-close", true);
        zone = TimeUtil.zone(c.getString("schedule.timezone", "America/Sao_Paulo"), plugin.getLogger());
        open = TimeUtil.time(c.getString("schedule.open"), LocalTime.of(6, 0), plugin.getLogger());
        close = TimeUtil.time(c.getString("schedule.close"), LocalTime.of(21, 0), plugin.getLogger());
        warnMinutes = c.getIntegerList("schedule.warn-minutes");
        if (enabled) {
            task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 100L, 100L); // a cada 5 s
        }
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    /** true se agora está dentro do horário (ou se o recurso está desativado). */
    public boolean isOpen(LocalTime now) {
        if (!enabled || open.equals(close)) {
            return true; // sem restrição (ou 24 h)
        }
        if (open.isBefore(close)) {
            return !now.isBefore(open) && now.isBefore(close);
        }
        return !now.isBefore(open) || now.isBefore(close); // atravessa a meia-noite
    }

    /** true se este jogador deve ser barrado agora por causa do horário. */
    public boolean shouldBlock(Player player) {
        return enabled && !isOpen(LocalTime.now(zone)) && !player.hasPermission(BYPASS);
    }

    private void tick() {
        LocalTime now = LocalTime.now(zone);
        if (isOpen(now)) {
            if (!open.equals(close)) {
                warnBeforeClose(now);
            }
        } else if (kickAtClose) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (!player.hasPermission(BYPASS)) {
                    player.kick(closedMessage());
                }
            }
        }
    }

    private void warnBeforeClose(LocalTime now) {
        Duration left = Duration.between(now, close);
        if (!left.isPositive()) {
            left = left.plusDays(1);
        }
        long minutesLeft = (left.getSeconds() + 59) / 60; // arredonda para cima
        String today = LocalDate.now(zone).toString();
        warned.removeIf(key -> !key.startsWith(today));
        for (int minutes : warnMinutes) {
            if (minutesLeft == minutes && warned.add(today + ":" + minutes)) {
                Bukkit.broadcast(messages.get("schedule-warning", MessageService.ph("minutes", minutes)));
            }
        }
    }

    private net.kyori.adventure.text.Component closedMessage() {
        return messages.get("schedule-closed",
                MessageService.ph("open", open), MessageService.ph("close", close));
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (!shouldBlock(player)) {
            return;
        }
        kickedOnJoin.add(player.getUniqueId());
        event.joinMessage(null);
        // Expulsa no próximo tick, depois que o jogador terminou de entrar.
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) {
                player.kick(closedMessage());
            }
        });
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onQuit(PlayerQuitEvent event) {
        if (kickedOnJoin.remove(event.getPlayer().getUniqueId())) {
            event.quitMessage(null);
        }
    }
}
