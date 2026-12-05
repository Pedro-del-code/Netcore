package dev.networkcore.message;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Carrega o messages.yml (editável) e converte textos MiniMessage em Component.
 * A tag {@code <prefix>} é sempre resolvida com o "prefix" do messages.yml.
 */
public final class MessageService {

    private static final MiniMessage MM = MiniMessage.miniMessage();

    private final JavaPlugin plugin;
    private YamlConfiguration messages = new YamlConfiguration();

    public MessageService(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    /** (Re)carrega o arquivo; chaves ausentes usam o padrão embutido no jar. */
    public void load() {
        File file = new File(plugin.getDataFolder(), "messages.yml");
        if (!file.exists()) {
            plugin.saveResource("messages.yml", false);
        }
        messages = YamlConfiguration.loadConfiguration(file);
        try (InputStream in = plugin.getResource("messages.yml")) {
            if (in != null) {
                messages.setDefaults(YamlConfiguration.loadConfiguration(
                        new InputStreamReader(in, StandardCharsets.UTF_8)));
            }
        } catch (IOException e) {
            plugin.getLogger().warning("Não foi possível ler os padrões de messages.yml: " + e.getMessage());
        }
    }

    /** Placeholder de texto simples (não interpreta MiniMessage do valor). */
    public static TagResolver ph(String key, Object value) {
        return Placeholder.unparsed(key, String.valueOf(value));
    }

    /** Converte um texto MiniMessage qualquer (já com tags e placeholders). */
    public Component parse(String template, TagResolver... resolvers) {
        TagResolver all = TagResolver.builder()
                .resolvers(resolvers)
                .resolver(Placeholder.parsed("prefix", messages.getString("prefix", "")))
                .build();
        return MM.deserialize(template, all);
    }

    /** true se a chave existe e não está vazia. */
    public boolean has(String key) {
        String raw = messages.getString(key);
        return raw != null && !raw.isBlank();
    }

    public Component get(String key, TagResolver... resolvers) {
        return parse(messages.getString(key, "<red>Mensagem ausente: " + key), resolvers);
    }

    public List<Component> getList(String key, TagResolver... resolvers) {
        return messages.getStringList(key).stream().map(s -> parse(s, resolvers)).toList();
    }

    public void send(CommandSender to, String key, TagResolver... resolvers) {
        to.sendMessage(get(key, resolvers));
    }

    public void sendList(CommandSender to, String key, TagResolver... resolvers) {
        for (Component line : getList(key, resolvers)) {
            to.sendMessage(line);
        }
    }
}
