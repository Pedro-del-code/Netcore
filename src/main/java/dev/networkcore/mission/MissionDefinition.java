package dev.networkcore.mission;

/**
 * Missão do "pool" definido em config.yml.
 *
 * @param target nome do alvo em maiúsculas; vazio = qualquer
 */
public record MissionDefinition(String id, String name, String description,
                                MissionType type, String target, int amount, long reward) {
}
