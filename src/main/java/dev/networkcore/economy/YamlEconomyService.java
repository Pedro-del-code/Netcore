package dev.networkcore.economy;

import dev.networkcore.util.YamlStore;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Economia simples em memória, persistida em plugins/NetworkCore/data/economy.yml. */
public final class YamlEconomyService implements EconomyService {

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

    private final JavaPlugin plugin;
    private final YamlStore store;
    private final Map<UUID, Long> balances = new HashMap<>();
    private final BukkitTask autosave;
    private boolean dirty;

    public YamlEconomyService(JavaPlugin plugin) {
        this.plugin = plugin;
        this.store = new YamlStore(plugin, "data/economy.yml");
        this.store.load();

        ConfigurationSection section = store.yaml().getConfigurationSection("balances");
        if (section != null) {
            for (String key : section.getKeys(false)) {
                try {
                    balances.put(UUID.fromString(key), section.getLong(key));
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warning("UUID inválido em economy.yml: " + key);
                }
            }
        }
        long interval = Math.max(10, plugin.getConfig().getInt("economy.autosave-seconds", 60)) * 20L;
        this.autosave = Bukkit.getScheduler().runTaskTimer(plugin, this::flushIfDirty, interval, interval);
    }

    private long startingBalance() {
        return Math.max(0, plugin.getConfig().getLong("economy.starting-balance", 100));
    }

    private long maxBalance() {
        return Math.max(1, plugin.getConfig().getLong("economy.max-balance", 1_000_000_000_000L));
    }

    @Override
    public long getBalance(UUID player) {
        return balances.computeIfAbsent(player, id -> {
            dirty = true;
            return Math.min(startingBalance(), maxBalance());
        });
    }

    @Override
    public boolean has(UUID player, long amount) {
        return getBalance(player) >= amount;
    }

    @Override
    public void deposit(UUID player, long amount) {
        if (amount <= 0) {
            return;
        }
        long max = maxBalance();
        // ambos <= max, então a soma nunca estoura um long
        balances.put(player, Math.min(max, getBalance(player) + Math.min(amount, max)));
        dirty = true;
    }

    @Override
    public boolean withdraw(UUID player, long amount) {
        long current = getBalance(player);
        if (amount <= 0 || current < amount) {
            return false;
        }
        balances.put(player, current - amount);
        dirty = true;
        return true;
    }

    @Override
    public void set(UUID player, long amount) {
        balances.put(player, Math.max(0, Math.min(amount, maxBalance())));
        dirty = true;
    }

    @Override
    public String format(long amount) {
        String name = amount == 1
                ? plugin.getConfig().getString("economy.currency-singular", "moeda")
                : plugin.getConfig().getString("economy.currency-plural", "moedas");
        return String.format(PT_BR, "%,d", amount) + " " + name;
    }

    private void writeToYaml() {
        store.yaml().set("balances", null);
        balances.forEach((id, value) -> store.yaml().set("balances." + id, value));
    }

    private void flushIfDirty() {
        if (dirty) {
            dirty = false;
            writeToYaml();
            store.saveAsync();
        }
    }

    /** Chamar em onDisable(): grava de forma síncrona. */
    public void shutdown() {
        autosave.cancel();
        if (dirty) {
            dirty = false;
            writeToYaml();
            store.saveNow();
        }
    }
}
