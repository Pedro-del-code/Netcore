package dev.networkcore.platform;

import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Detecta jogadores Bedrock pelo prefixo de nome que o Floodgate aplica
 * (padrão "."). Não depende da API do Floodgate: basta o prefixo da config
 * ser igual ao "username-prefix" do Floodgate.
 */
public final class PlatformDetector {

    private final JavaPlugin plugin;

    public PlatformDetector(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean isBedrock(Player player) {
        String prefix = plugin.getConfig().getString("bedrock.username-prefix", ".");
        return !prefix.isEmpty() && player.getName().startsWith(prefix);
    }
}
