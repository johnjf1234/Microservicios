package ec.edu.uisrael.biblioteca.catalogo.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import ec.edu.uisrael.biblioteca.catalogo.model.Libro;
import ec.edu.uisrael.biblioteca.catalogo.repository.LibroRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Lógica de negocio del catálogo con el patrón Cache-Aside:
 * 1) se consulta Redis; 2) si no está, se consulta la "base de datos"
 * y se guarda en Redis con TTL.
 */
@Service
public class LibroService {

    public static final String FUENTE_BD = "BASE DE DATOS (~80ms)";
    public static final String FUENTE_CACHE = "CACHE Redis (~2ms)";

    private final LibroRepository repository;
    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;
    private final Duration ttl;
    private final String prefijo;

    public LibroService(LibroRepository repository, StringRedisTemplate redis, ObjectMapper mapper,
                        @Value("${cache.ttl-segundos:60}") long ttlSegundos,
                        @Value("${cache.prefijo:catalogo:libro:}") String prefijo) {
        this.repository = repository;
        this.redis = redis;
        this.mapper = mapper;
        this.ttl = Duration.ofSeconds(ttlSegundos);
        this.prefijo = prefijo;
    }

    public Optional<Map<String, Object>> obtenerPorIsbn(String isbn) {
        long inicio = System.currentTimeMillis();
        String clave = prefijo + isbn;

        // 1. Consultar la caché
        String json = redis.opsForValue().get(clave);
        if (json != null) {
            Libro libro = desdeJson(json);
            return Optional.of(respuesta(FUENTE_CACHE, inicio, clave, libro));
        }

        // 2. Cache miss -> consultar la "base de datos"
        Optional<Libro> libro = repository.buscarPorIsbn(isbn);
        if (libro.isEmpty()) {
            return Optional.empty();
        }

        // 3. Guardar en caché con TTL
        redis.opsForValue().set(clave, aJson(libro.get()), ttl);
        return Optional.of(respuesta(FUENTE_BD, inicio, clave, libro.get()));
    }

    /** Lista todos los libros (consulta directa a la "base de datos"). */
    public Map<String, Object> listar() {
        long inicio = System.currentTimeMillis();
        List<Libro> libros = repository.listar();
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("fuente", FUENTE_BD);
        r.put("tiempoRespuestaMs", System.currentTimeMillis() - inicio);
        r.put("total", libros.size());
        r.put("data", libros);
        return r;
    }

    public Libro crear(Libro libro) {
        if (libro.getCopiasDisponibles() == null) {
            libro.setCopiasDisponibles(libro.getCopiasTotales());
        }
        libro.setDisponible(libro.getCopiasDisponibles() != null && libro.getCopiasDisponibles() > 0);
        Libro guardado = repository.guardar(libro);
        // Por si existía una versión anterior en caché
        redis.delete(prefijo + libro.getIsbn());
        return guardado;
    }

    public boolean existe(String isbn) {
        return repository.existe(isbn);
    }

    private Map<String, Object> respuesta(String fuente, long inicio, String clave, Libro libro) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("fuente", fuente);
        r.put("tiempoRespuestaMs", System.currentTimeMillis() - inicio);
        r.put("claveRedis", clave);
        r.put("ttlSegundos", ttl.getSeconds());
        r.put("data", libro);
        return r;
    }

    private String aJson(Libro libro) {
        try {
            return mapper.writeValueAsString(libro);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("No se pudo serializar el libro", e);
        }
    }

    private Libro desdeJson(String json) {
        try {
            return mapper.readValue(json, Libro.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("No se pudo leer el libro desde Redis", e);
        }
    }
}
