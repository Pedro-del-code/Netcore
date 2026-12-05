package dev.networkcore.teleport;

import dev.networkcore.util.YamlStore;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * Guarda o spawn e os warps em plugins/NetworkCore/data/locations.yml.
 * Os campos (mundo, x, y, z, yaw, pitch) são salvos separadamente, assim um
 * mundo que não está carregado não quebra a leitura do arquivo.
 */
public final class LocationService {

    private static final Pattern WARP_NAME = Pattern.compile("[a-z0-9_-]{1,24}");

    private final YamlStore store;

    public LocationService(JavaPlugin plugin) {
        this.store = new YamlStore(plugin, "data/locations.yml");
        this.store.load();
    }

    public static boolean isValidWarpName(String name) {
        return name != null && WARP_NAME.matcher(name).matches();
    }

    /** Spawn definido por /setspawn; se não houver, usa o spawn do mundo principal. */
    public Location getSpawn() {
        Location saved = read("spawn");
        return saved != null ? saved : Bukkit.getWorlds().get(0).getSpawnLocation();
    }

    public void setSpawn(Location location) {
        write("spawn", location);
        store.saveAsync();
    }

    /** Retorna o warp ou null se não existir (ou se o mundo não estiver carregado). */
    public Location getWarp(String name) {
        return read("warps." + name.toLowerCase(Locale.ROOT));
    }

    /** @return false se o nome for inválido. */
    public boolean setWarp(String name, Location location) {
        String key = name.toLowerCase(Locale.ROOT);
        if (!isValidWarpName(key)) {
            return false;
        }
        write("warps." + key, location);
        store.saveAsync();
        return true;
    }

    /** @return true se o warp existia e foi removido. */
    public boolean deleteWarp(String name) {
        String path = "warps." + name.toLowerCase(Locale.ROOT);
        if (!store.yaml().isConfigurationSection(path)) {
            return false;
        }
        store.yaml().set(path, null);
        store.saveAsync();
        return true;
    }

    public Set<String> getWarpNames() {
        ConfigurationSection section = store.yaml().getConfigurationSection("warps");
        return section == null ? new TreeSet<>() : new TreeSet<>(section.getKeys(false));
    }

    public void saveNow() {
        store.saveNow();
    }

    private void write(String path, Location l) {
        YamlConfiguration y = store.yaml();
        y.set(path + ".world", l.getWorld().getName());
        y.set(path + ".x", l.getX());
        y.set(path + ".y", l.getY());
        y.set(path + ".z", l.getZ());
        y.set(path + ".yaw", (double) l.getYaw());
        y.set(path + ".pitch", (double) l.getPitch());
    }

    private Location read(String path) {
        ConfigurationSection s = store.yaml().getConfigurationSection(path);
        if (s == null) {
            return null;
        }
        World world = Bukkit.getWorld(s.getString("world", ""));
        if (world == null) {
            return null;
        }
        return new Location(world, s.getDouble("x"), s.getDouble("y"), s.getDouble("z"),
                (float) s.getDouble("yaw"), (float) s.getDouble("pitch"));
    }
}
