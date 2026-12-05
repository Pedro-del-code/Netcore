package dev.networkcore.mission;

import dev.networkcore.economy.EconomyService;
import dev.networkcore.message.MessageService;
import dev.networkcore.util.TimeUtil;
import dev.networkcore.util.YamlStore;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Missões diárias. Todo dia, N missões do pool são sorteadas de forma
 * determinística pela data (iguais para todos os jogadores). O progresso de
 * cada jogador fica em plugins/NetworkCore/data/missions.yml e zera quando a
 * data muda. Ao completar, a recompensa é paga pela {@link EconomyService}.
 */
public final class MissionManager {

    private final JavaPlugin plugin;
    private final EconomyService economy;
    private final MessageService messages;
    private final YamlStore store;
    private final Map<String, MissionDefinition> pool = new LinkedHashMap<>();
    private final BukkitTask autosave;

    private LocalDate cachedDate;
    private List<MissionDefinition> cachedToday = List.of();
    private boolean dirty;

    public MissionManager(JavaPlugin plugin, EconomyService economy, MessageService messages) {
        this.plugin = plugin;
        this.economy = economy;
        this.messages = messages;
        this.store = new YamlStore(plugin, "data/missions.yml");
        this.store.load();
        reload();
        this.autosave = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (dirty) {
                dirty = false;
                store.saveAsync();
            }
        }, 1200L, 1200L);
    }

    /** Relê o pool da config e remove progresso de dias anteriores. */
    public void reload() {
        pool.clear();
        cachedDate = null;
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("missions.pool");
        if (section != null) {
            for (String id : section.getKeys(false)) {
                ConfigurationSection m = section.getConfigurationSection(id);
                if (m == null) {
                    continue;
                }
                MissionType type;
                try {
                    type = MissionType.valueOf(m.getString("type", "").toUpperCase(Locale.ROOT));
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warning("Missão '" + id + "': tipo inválido. Ignorada.");
                    continue;
                }
                int amount = m.getInt("amount", 0);
                if (amount <= 0) {
                    plugin.getLogger().warning("Missão '" + id + "': 'amount' deve ser maior que 0. Ignorada.");
                    continue;
                }
                pool.put(id, new MissionDefinition(id, m.getString("name", id), m.getString("description", ""),
                        type, m.getString("target", "").toUpperCase(Locale.ROOT), amount,
                        Math.max(0, m.getLong("reward", 0))));
            }
        }
        pruneOldProgress();
    }

    public boolean isEnabled() {
        return plugin.getConfig().getBoolean("missions.enabled", true);
    }

    private ZoneId zone() {
        return TimeUtil.zone(plugin.getConfig().getString("missions.timezone", "America/Sao_Paulo"),
                plugin.getLogger());
    }

    /** Missões de hoje (mesmas para todos). */
    public List<MissionDefinition> today() {
        LocalDate date = LocalDate.now(zone());
        if (!date.equals(cachedDate)) {
            List<String> ids = new ArrayList<>(pool.keySet());
            Collections.sort(ids);
            Collections.shuffle(ids, new Random(date.toEpochDay()));
            int count = Math.min(Math.max(0, plugin.getConfig().getInt("missions.daily-count", 3)), ids.size());
            cachedToday = ids.subList(0, count).stream().map(pool::get).toList();
            cachedDate = date;
        }
        return cachedToday;
    }

    private String base(UUID id) {
        return "players." + id;
    }

    /** Garante que o registro do jogador é de hoje; senão zera. */
    private void ensureToday(UUID id) {
        String today = LocalDate.now(zone()).toString();
        YamlConfiguration yaml = store.yaml();
        if (!today.equals(yaml.getString(base(id) + ".date"))) {
            yaml.set(base(id), null);
            yaml.set(base(id) + ".date", today);
            dirty = true;
        }
    }

    private void pruneOldProgress() {
        YamlConfiguration yaml = store.yaml();
        ConfigurationSection players = yaml.getConfigurationSection("players");
        if (players == null) {
            return;
        }
        String today = LocalDate.now(zone()).toString();
        for (String key : players.getKeys(false)) {
            if (!today.equals(players.getString(key + ".date"))) {
                players.set(key, null);
                dirty = true;
            }
        }
    }

    /**
     * Soma progresso nas missões de hoje que combinam com o tipo/alvo.
     *
     * @param target nome do alvo (Material/EntityType em maiúsculas) ou "" se não se aplica
     */
    public void addProgress(Player player, MissionType type, String target, int amount) {
        if (!isEnabled() || amount <= 0) {
            return;
        }
        GameMode mode = player.getGameMode();
        if (mode == GameMode.CREATIVE || mode == GameMode.SPECTATOR) {
            return; // evita progresso "de graça" no criativo
        }
        List<MissionDefinition> matching = new ArrayList<>();
        for (MissionDefinition m : today()) {
            if (m.type() == type && (m.target().isEmpty() || m.target().equals(target))) {
                matching.add(m);
            }
        }
        if (matching.isEmpty()) {
            return;
        }
        UUID id = player.getUniqueId();
        ensureToday(id);
        YamlConfiguration yaml = store.yaml();
        for (MissionDefinition m : matching) {
            String doneKey = base(id) + ".done." + m.id();
            if (yaml.getBoolean(doneKey)) {
                continue;
            }
            String progressKey = base(id) + ".progress." + m.id();
            int current = Math.min(m.amount(), yaml.getInt(progressKey) + amount);
            yaml.set(progressKey, current);
            dirty = true;
            if (current >= m.amount()) {
                yaml.set(doneKey, true);
                economy.deposit(id, m.reward());
                messages.send(player, "mission-completed",
                        MessageService.ph("mission", m.name()),
                        MessageService.ph("reward", economy.format(m.reward())));
            }
        }
    }

    /** Mostra as missões de hoje e o progresso do jogador (só chat: ok no Bedrock). */
    public void sendOverview(Player player) {
        if (!isEnabled()) {
            messages.send(player, "missions-disabled");
            return;
        }
        List<MissionDefinition> list = today();
        if (list.isEmpty()) {
            messages.send(player, "missions-empty");
            return;
        }
        UUID id = player.getUniqueId();
        ensureToday(id);
        messages.send(player, "missions-header", MessageService.ph("time_left", timeLeft()));
        YamlConfiguration yaml = store.yaml();
        for (MissionDefinition m : list) {
            boolean done = yaml.getBoolean(base(id) + ".done." + m.id());
            int progress = yaml.getInt(base(id) + ".progress." + m.id());
            messages.send(player, done ? "mission-line-done" : "mission-line",
                    MessageService.ph("name", m.name()),
                    MessageService.ph("description", m.description()),
                    MessageService.ph("progress", progress),
                    MessageService.ph("amount", m.amount()),
                    MessageService.ph("reward", economy.format(m.reward())));
        }
    }

    private String timeLeft() {
        ZoneId zone = zone();
        Duration d = Duration.between(ZonedDateTime.now(zone),
                LocalDate.now(zone).plusDays(1).atStartOfDay(zone));
        return d.toHours() + "h " + d.toMinutesPart() + "min";
    }

    /** Chamar em onDisable(): grava de forma síncrona. */
    public void shutdown() {
        autosave.cancel();
        if (dirty) {
            dirty = false;
            store.saveNow();
        }
    }
}
