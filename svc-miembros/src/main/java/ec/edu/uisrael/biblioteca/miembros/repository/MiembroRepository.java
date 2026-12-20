package ec.edu.uisrael.biblioteca.miembros.repository;

import ec.edu.uisrael.biblioteca.miembros.model.Miembro;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * "Base de datos" simulada en memoria con latencia de ~80 ms por operación.
 * Los IDs se generan con el formato M001, M002, ...
 */
@Repository
public class MiembroRepository {

    private final Map<String, Miembro> tabla = new ConcurrentHashMap<>();
    private final AtomicInteger secuencia = new AtomicInteger(0);
    private final long latenciaMs;

    public MiembroRepository(@Value("${db.latencia-ms:80}") long latenciaMs) {
        this.latenciaMs = latenciaMs;
        // Datos iniciales
        insertarSinLatencia(new Miembro(null, "Carla Mendoza", "carla.mendoza@uisrael.edu.ec",
                "ESTUDIANTE", "Mon Jan 12 2026", 1));
        insertarSinLatencia(new Miembro(null, "Luis Andrade", "luis.andrade@uisrael.edu.ec",
                "DOCENTE", "Tue Feb 03 2026", 1));
        insertarSinLatencia(new Miembro(null, "María Torres", "maria.torres@gmail.com",
                "EXTERNO", "Wed Mar 18 2026", 0));
    }

    public String siguienteId() {
        return String.format("M%03d", secuencia.incrementAndGet());
    }

    public Optional<Miembro> buscarPorId(String id) {
        simularLatencia();
        return Optional.ofNullable(tabla.get(id));
    }

    public List<Miembro> listar() {
        simularLatencia();
        List<Miembro> lista = new ArrayList<>(tabla.values());
        lista.sort(Comparator.comparing(Miembro::getId));
        return lista;
    }

    public Miembro insertar(Miembro miembro) {
        simularLatencia();
        return insertarSinLatencia(miembro);
    }

    private Miembro insertarSinLatencia(Miembro miembro) {
        if (miembro.getId() == null) {
            miembro.setId(siguienteId());
        }
        tabla.put(miembro.getId(), miembro);
        return miembro;
    }

    private void simularLatencia() {
        try {
            Thread.sleep(latenciaMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
