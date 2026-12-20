package ec.edu.uisrael.biblioteca.catalogo.repository;

import ec.edu.uisrael.biblioteca.catalogo.model.Libro;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * "Base de datos" simulada en memoria.
 * Cada lectura espera ~80 ms para simular la latencia de una base de datos real,
 * igual que en la práctica guiada.
 */
@Repository
public class LibroRepository {

    private final Map<String, Libro> tabla = new ConcurrentHashMap<>();
    private final long latenciaMs;

    public LibroRepository(@Value("${db.latencia-ms:80}") long latenciaMs) {
        this.latenciaMs = latenciaMs;
        // Datos iniciales
        guardarSinLatencia(new Libro("978-3-16-148410-0", "Cien Años de Soledad", "Gabriel García Márquez",
                "Realismo mágico", 1967, 5, 3));
        guardarSinLatencia(new Libro("978-84-376-0494-7", "Don Quijote de la Mancha", "Miguel de Cervantes",
                "Novela", 1605, 4, 4));
        guardarSinLatencia(new Libro("978-0-13-468599-1", "Clean Architecture", "Robert C. Martin",
                "Ingeniería de software", 2017, 3, 0));
        guardarSinLatencia(new Libro("978-1-61729-454-2", "Microservices Patterns", "Chris Richardson",
                "Ingeniería de software", 2018, 2, 2));
    }

    public Optional<Libro> buscarPorIsbn(String isbn) {
        simularLatencia();
        return Optional.ofNullable(tabla.get(isbn));
    }

    public List<Libro> listar() {
        simularLatencia();
        List<Libro> lista = new ArrayList<>(tabla.values());
        lista.sort(Comparator.comparing(Libro::getIsbn));
        return lista;
    }

    public boolean existe(String isbn) {
        return tabla.containsKey(isbn);
    }

    public Libro guardar(Libro libro) {
        simularLatencia();
        return guardarSinLatencia(libro);
    }

    private Libro guardarSinLatencia(Libro libro) {
        tabla.put(libro.getIsbn(), libro);
        return libro;
    }

    private void simularLatencia() {
        try {
            Thread.sleep(latenciaMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
