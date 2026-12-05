package dev.networkcore.economy;

import java.util.UUID;

/**
 * Contrato da economia. Valores inteiros (moedas) para evitar erros de
 * ponto flutuante. Chamar sempre na thread principal.
 *
 * Para integrar com o Vault no futuro, basta criar uma implementação que
 * delega a este serviço e registrá-la no Vault; os demais sistemas
 * (missões, comandos) continuam usando esta interface.
 */
public interface EconomyService {

    long getBalance(UUID player);

    boolean has(UUID player, long amount);

    /** Soma moedas (limitado a economy.max-balance). Ignora valores &lt;= 0. */
    void deposit(UUID player, long amount);

    /** @return false (sem alterar nada) se o saldo for insuficiente ou amount &lt;= 0. */
    boolean withdraw(UUID player, long amount);

    /** Define o saldo (limitado entre 0 e economy.max-balance). */
    void set(UUID player, long amount);

    /** Ex.: "1.250 moedas". */
    String format(long amount);
}
