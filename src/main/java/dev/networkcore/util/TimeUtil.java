package dev.networkcore.util;

import java.time.DateTimeException;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.logging.Logger;

/** Leitura segura de fuso horário e horários vindos da config. */
public final class TimeUtil {

    private TimeUtil() {
    }

    public static ZoneId zone(String id, Logger log) {
        try {
            return ZoneId.of(id == null ? "" : id);
        } catch (DateTimeException e) {
            log.warning("Fuso horário inválido '" + id + "'. Usando o fuso do sistema.");
            return ZoneId.systemDefault();
        }
    }

    /** Lê "HH:mm". Em caso de erro, avisa no log e devolve o padrão (que pode ser null). */
    public static LocalTime time(String text, LocalTime fallback, Logger log) {
        try {
            return LocalTime.parse(text == null ? "" : text.trim());
        } catch (DateTimeParseException e) {
            log.warning("Horário inválido '" + text + "' (use \"HH:mm\")."
                    + (fallback == null ? "" : " Usando " + fallback + "."));
            return fallback;
        }
    }
}
