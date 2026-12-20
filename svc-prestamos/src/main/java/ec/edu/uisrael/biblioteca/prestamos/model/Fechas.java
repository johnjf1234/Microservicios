package ec.edu.uisrael.biblioteca.prestamos.model;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Utilidad para manejar fechas con el formato del enunciado: "Fri Jun 05 2026".
 */
public final class Fechas {

    public static final DateTimeFormatter FORMATO =
            DateTimeFormatter.ofPattern("EEE MMM dd yyyy", Locale.US);

    private Fechas() {
    }

    public static String formatear(LocalDate fecha) {
        return fecha.format(FORMATO);
    }

    public static LocalDate leer(String texto) {
        return LocalDate.parse(texto, FORMATO);
    }
}
