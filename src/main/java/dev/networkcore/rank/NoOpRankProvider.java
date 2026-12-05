package dev.networkcore.rank;

import org.bukkit.entity.Player;

import java.util.UUID;
import java.util.function.Consumer;

/** Usado quando o LuckPerms não está instalado: tudo vazio. */
public final class NoOpRankProvider implements RankProvider {

    @Override
    public boolean isAvailable() {
        return false;
    }

    @Override
    public String getPrefix(Player player) {
        return "";
    }

    @Override
    public String getSuffix(Player player) {
        return "";
    }

    @Override
    public String getPrimaryGroup(Player player) {
        return "";
    }

    @Override
    public void onUserChange(Consumer<UUID> listener) {
        // nada a observar
    }

    @Override
    public void close() {
        // nada a liberar
    }
}
