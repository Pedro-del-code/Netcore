package dev.networkcore.util;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Level;

/**
 * Arquivo YAML de dados (pasta do plugin).
 *
 * Toda leitura/alteração do {@link YamlConfiguration} deve ocorrer na thread
 * principal. Só a escrita em disco pode ir para outra thread: o conteúdo é
 * serializado em texto na thread principal e gravado de forma assíncrona.
 */
public final class YamlStore {

    private final JavaPlugin plugin;
    private final File file;
    private final AtomicLong sequence = new AtomicLong();
    private long lastWritten = 0; // protegido por synchronized em write()
    private YamlConfiguration yaml = new YamlConfiguration();

    public YamlStore(JavaPlugin plugin, String relativePath) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), relativePath);
    }

    /** Carrega o arquivo (se não existir, começa vazio). */
    public void load() {
        yaml = YamlConfiguration.loadConfiguration(file);
    }

    public YamlConfiguration yaml() {
        return yaml;
    }

    /** Grava em segundo plano. Não usar dentro de onDisable(). */
    public void saveAsync() {
        final String data = yaml.saveToString();
        final long seq = sequence.incrementAndGet();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> write(data, seq));
    }

    /** Grava imediatamente (usar no desligamento do plugin). */
    public void saveNow() {
        write(yaml.saveToString(), sequence.incrementAndGet());
    }

    private synchronized void write(String data, long seq) {
        if (seq < lastWritten) {
            return; // uma gravação mais nova já foi concluída
        }
        lastWritten = seq;
        try {
            Path target = file.toPath();
            Files.createDirectories(target.getParent());
            Path tmp = target.resolveSibling(file.getName() + ".tmp");
            Files.writeString(tmp, data, StandardCharsets.UTF_8);
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Falha ao salvar " + file.getName(), e);
        }
    }
}
