package dev.networkcore.rank;

import org.bukkit.entity.Player;

import java.util.UUID;
import java.util.function.Consumer;

/**
 * Fonte de dados de rank. Existe para que o resto do plugin nunca referencie
 * classes do LuckPerms diretamente (o plugin funciona sem ele).
 */
public interface RankProvider {

    /** true se há um provedor real (LuckPerms) ativo. */
    boolean isAvailable();

    /** Prefixo em formato legado com '&' (ex.: "&6[VIP] "); vazio se não houver. */
    String getPrefix(Player player);

    String getSuffix(Player player);

    /** Nome do grupo primário; vazio se indisponível. */
    String getPrimaryGroup(Player player);

    /** Registra um ouvinte chamado quando os dados de um jogador mudam (pode ser outra thread). */
    void onUserChange(Consumer<UUID> listener);

    void close();
}
