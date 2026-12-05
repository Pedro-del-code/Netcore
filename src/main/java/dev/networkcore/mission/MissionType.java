package dev.networkcore.mission;

/** Tipos de missão suportados (cada um tem um ouvinte real em MissionListener). */
public enum MissionType {
    /** Quebrar blocos (target opcional = nome do Material, ex.: STONE). */
    BREAK_BLOCK,
    /** Derrotar monstros/criaturas (target opcional = nome do EntityType, ex.: ZOMBIE). */
    KILL_MOB,
    /** Derrotar outros jogadores. */
    KILL_PLAYER
}
