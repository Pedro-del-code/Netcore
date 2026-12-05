package dev.networkcore.rank;

import io.papermc.paper.chat.ChatRenderer;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;

/** Aplica prefixo/sufixo do LuckPerms no chat e na lista de jogadores (TAB). */
public final class RankListener implements Listener {

    private static final MiniMessage MM = MiniMessage.miniMessage();
    /** Converte '&' e também cores hexadecimais (&#RRGGBB) usadas em prefixos. */
    private static final LegacyComponentSerializer LEGACY =
            LegacyComponentSerializer.builder().character('&').hexColors().build();

    private final JavaPlugin plugin;
    private final RankProvider provider;

    // Copiados da config em reload(): o chat é processado fora da thread principal.
    private volatile boolean chatEnabled;
    private volatile String chatFormat;
    private volatile boolean tabEnabled;
    private volatile String tabFormat;

    public RankListener(JavaPlugin plugin, RankProvider provider) {
        this.plugin = plugin;
        this.provider = provider;
        reload();
    }

    public static Component legacy(String text) {
        return LEGACY.deserialize(text);
    }

    public void reload() {
        FileConfiguration c = plugin.getConfig();
        chatEnabled = c.getBoolean("ranks.chat-format.enabled", true);
        chatFormat = c.getString("ranks.chat-format.format", "<prefix><name><suffix><dark_gray> » <white><message>");
        tabEnabled = c.getBoolean("ranks.tab-format.enabled", true);
        tabFormat = c.getString("ranks.tab-format.format", "<prefix><name>");
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        if (!chatEnabled) {
            return;
        }
        final String format = chatFormat;
        final Component prefix = legacy(provider.getPrefix(event.getPlayer()));
        final Component suffix = legacy(provider.getSuffix(event.getPlayer()));
        event.renderer(ChatRenderer.viewerUnaware((source, sourceDisplayName, message) ->
                MM.deserialize(format,
                        Placeholder.component("prefix", prefix),
                        Placeholder.component("suffix", suffix),
                        Placeholder.component("name", sourceDisplayName),
                        Placeholder.component("message", message))));
    }

    /** Atualiza o nome do jogador na lista TAB (chamar na thread principal). */
    public void refreshTab(Player player) {
        if (!tabEnabled) {
            return;
        }
        player.playerListName(MM.deserialize(tabFormat,
                Placeholder.component("prefix", legacy(provider.getPrefix(player))),
                Placeholder.component("suffix", legacy(provider.getSuffix(player))),
                Placeholder.unparsed("name", player.getName())));
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        refreshTab(event.getPlayer());
    }
}
