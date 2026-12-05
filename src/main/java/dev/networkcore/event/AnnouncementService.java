package dev.networkcore.event;

import dev.networkcore.message.MessageService;
import dev.networkcore.util.TimeUtil;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/** Avisos automáticos periódicos e eventos agendados por horário (config.yml). */
public final class AnnouncementService {

    private record ScheduledEvent(String id, LocalTime time, Set<DayOfWeek> days,
                                  String message, List<String> commands) {
    }

    private final JavaPlugin plugin;
    private final MessageService messages;

    private BukkitTask announceTask;
    private BukkitTask eventTask;
    private int nextIndex;
    private final Map<String, String> lastFired = new HashMap<>();

    public AnnouncementService(JavaPlugin plugin, MessageService messages) {
        this.plugin = plugin;
        this.messages = messages;
    }

    public void start() {
        stop();
        startAnnouncements();
        startEvents();
    }

    public void stop() {
        if (announceTask != null) {
            announceTask.cancel();
            announceTask = null;
        }
        if (eventTask != null) {
            eventTask.cancel();
            eventTask = null;
        }
    }

    private void startAnnouncements() {
        FileConfiguration c = plugin.getConfig();
        if (!c.getBoolean("announcements.enabled", true)
                || c.getStringList("announcements.messages").isEmpty()) {
            return;
        }
        long ticks = Math.max(10L, c.getLong("announcements.interval-seconds", 300L)) * 20L;
        announceTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (Bukkit.getOnlinePlayers().isEmpty()) {
                return;
            }
            List<String> list = plugin.getConfig().getStringList("announcements.messages");
            if (list.isEmpty()) {
                return;
            }
            int index;
            if (plugin.getConfig().getBoolean("announcements.random-order", false)) {
                index = ThreadLocalRandom.current().nextInt(list.size());
            } else {
                index = nextIndex % list.size();
                nextIndex = (index + 1) % list.size();
            }
            Bukkit.broadcast(messages.parse(list.get(index)));
        }, ticks, ticks);
    }

    private void startEvents() {
        FileConfiguration c = plugin.getConfig();
        if (!c.getBoolean("events.enabled", true)) {
            return;
        }
        final ZoneId zone = TimeUtil.zone(c.getString("events.timezone", "America/Sao_Paulo"), plugin.getLogger());
        final List<ScheduledEvent> events = readEvents();
        if (events.isEmpty()) {
            return;
        }
        // Verifica a cada 10 s; "lastFired" garante um único disparo por minuto/dia.
        eventTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            ZonedDateTime now = ZonedDateTime.now(zone);
            LocalTime minute = now.toLocalTime().truncatedTo(ChronoUnit.MINUTES);
            for (ScheduledEvent event : events) {
                if (!event.time().equals(minute)) {
                    continue;
                }
                if (!event.days().isEmpty() && !event.days().contains(now.getDayOfWeek())) {
                    continue;
                }
                String stamp = LocalDate.from(now) + "T" + minute;
                if (stamp.equals(lastFired.get(event.id()))) {
                    continue;
                }
                lastFired.put(event.id(), stamp);
                fire(event);
            }
        }, 200L, 200L);
    }

    private List<ScheduledEvent> readEvents() {
        List<ScheduledEvent> result = new ArrayList<>();
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("events.scheduled");
        if (section == null) {
            return result;
        }
        for (String id : section.getKeys(false)) {
            ConfigurationSection e = section.getConfigurationSection(id);
            if (e == null) {
                continue;
            }
            LocalTime time = TimeUtil.time(e.getString("time"), null, plugin.getLogger());
            if (time == null) {
                plugin.getLogger().warning("Evento '" + id + "' ignorado (horário inválido).");
                continue;
            }
            Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
            boolean valid = true;
            for (String day : e.getStringList("days")) {
                try {
                    days.add(DayOfWeek.valueOf(day.trim().toUpperCase(Locale.ROOT)));
                } catch (IllegalArgumentException ex) {
                    plugin.getLogger().warning("Evento '" + id + "': dia inválido '" + day + "'.");
                    valid = false;
                }
            }
            if (valid) {
                result.add(new ScheduledEvent(id, time, days, e.getString("message", ""),
                        e.getStringList("commands")));
            }
        }
        return result;
    }

    private void fire(ScheduledEvent event) {
        if (!event.message().isBlank()) {
            Bukkit.broadcast(messages.parse(event.message()));
        }
        for (String command : event.commands()) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
        }
    }
}
