package ec.edu.uisrael.biblioteca.prestamos.repository;

import ec.edu.uisrael.biblioteca.prestamos.model.Fechas;
import ec.edu.uisrael.biblioteca.prestamos.model.Prestamo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * "Base de datos" simulada en memoria con latencia de ~80 ms por operación.
 */
@Repository
public class PrestamoRepository {

    private final Map<String, Prestamo> tabla = new ConcurrentHashMap<>();
    private final long latenciaMs;

    public PrestamoRepository(@Value("${db.latencia-ms:80}") long latenciaMs) {
        this.latenciaMs = latenciaMs;

        // Datos iniciales: un préstamo activo y uno atrasado
        LocalDate hoy = LocalDate.now();
        Prestamo p1 = new Prestamo();
        p1.setId("PRE-1780676532330");
        p1.setIsbn("978-3-16-148410-0");
        p1.setMiembroId("M001");
        p1.setFechaPrestamo(Fechas.formatear(hoy.minusDays(2)));
        p1.setFechaDevolucionEstimada(Fechas.formatear(hoy.plusDays(12)));
        p1.setFechaDevolucionReal(null);
        p1.setEstado("ACTIVO");
        tabla.put(p1.getId(), p1);

        Prestamo p2 = new Prestamo();
        p2.setId("PRE-1780676532331");
        p2.setIsbn("978-0-13-468599-1");
        p2.setMiembroId("M002");
        p2.setFechaPrestamo(Fechas.formatear(hoy.minusDays(20)));
        p2.setFechaDevolucionEstimada(Fechas.formatear(hoy.minusDays(6)));
        p2.setFechaDevolucionReal(null);
        p2.setEstado("ACTIVO");
        tabla.put(p2.getId(), p2);
    }

    public Optional<Prestamo> buscarPorId(String id) {
        simularLatencia();
        return Optional.ofNullable(tabla.get(id));
    }

    public List<Prestamo> listar() {
        simularLatencia();
        List<Prestamo> lista = new ArrayList<>(tabla.values());
        lista.sort(Comparator.comparing(Prestamo::getId));
        return lista;
    }

    public Prestamo guardar(Prestamo prestamo) {
        simularLatencia();
        tabla.put(prestamo.getId(), prestamo);
        return prestamo;
    }

    private void simularLatencia() {
        try {
            Thread.sleep(latenciaMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
