package ec.edu.uisrael.biblioteca.prestamos.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import ec.edu.uisrael.biblioteca.prestamos.model.Fechas;
import ec.edu.uisrael.biblioteca.prestamos.model.Prestamo;
import ec.edu.uisrael.biblioteca.prestamos.repository.PrestamoRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Lógica de préstamos con el patrón Cache-Aside sobre Redis (TTL 60 s).
 */
@Service
public class PrestamoService {

    public static final String FUENTE_BD = "BASE DE DATOS (~80ms)";
    public static final String FUENTE_CACHE = "CACHE Redis (~2ms)";

    private final PrestamoRepository repository;
    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;
    private final Duration ttl;
    private final String prefijo;
    private final int diasPlazo;

    public PrestamoService(PrestamoRepository repository, StringRedisTemplate redis, ObjectMapper mapper,
                           @Value("${cache.ttl-segundos:60}") long ttlSegundos,
                           @Value("${cache.prefijo:prestamos:prestamo:}") String prefijo,
                           @Value("${prestamo.dias-plazo:14}") int diasPlazo) {
        this.repository = repository;
        this.redis = redis;
        this.mapper = mapper;
        this.ttl = Duration.ofSeconds(ttlSegundos);
        this.prefijo = prefijo;
        this.diasPlazo = diasPlazo;
    }

    /** Registra un préstamo nuevo: id, fechas y estado se generan automáticamente. */
    public Prestamo crear(Prestamo solicitud) {
        LocalDate hoy = LocalDate.now();
        Prestamo p = new Prestamo();
        p.setId("PRE-" + System.currentTimeMillis());
        p.setIsbn(solicitud.getIsbn());
        p.setMiembroId(solicitud.getMiembroId());
        p.setFechaPrestamo(Fechas.formatear(hoy));
        p.setFechaDevolucionEstimada(solicitud.getFechaDevolucionEstimada() != null
                ? solicitud.getFechaDevolucionEstimada()
                : Fechas.formatear(hoy.plusDays(diasPlazo)));
        p.setFechaDevolucionReal(null);
        p.setEstado("ACTIVO");
        return repository.guardar(p);
    }

    /** Lista todos los préstamos (consulta directa a la "base de datos"). */
    public Map<String, Object> listar() {
        long inicio = System.currentTimeMillis();
        List<Prestamo> prestamos = repository.listar();
        prestamos.forEach(this::actualizarAtraso);
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("fuente", FUENTE_BD);
        r.put("tiempoRespuestaMs", System.currentTimeMillis() - inicio);
        r.put("total", prestamos.size());
        r.put("data", prestamos);
        return r;
    }

    /** Consulta un préstamo aplicando el patrón de caché. */
    public Optional<Map<String, Object>> obtenerPorId(String id) {
        long inicio = System.currentTimeMillis();
        String clave = prefijo + id;

        // 1. Consultar la caché
        String json = redis.opsForValue().get(clave);
        if (json != null) {
            return Optional.of(respuesta(FUENTE_CACHE, inicio, clave, desdeJson(json)));
        }

        // 2. Cache miss -> "base de datos"
        Optional<Prestamo> prestamo = repository.buscarPorId(id);
        if (prestamo.isEmpty()) {
            return Optional.empty();
        }
        Prestamo p = actualizarAtraso(prestamo.get());

        // 3. Guardar en caché con TTL
        redis.opsForValue().set(clave, aJson(p), ttl);
        return Optional.of(respuesta(FUENTE_BD, inicio, clave, p));
    }

    /**
     * Marca un préstamo como devuelto. Devuelve vacío si no existe.
     * Lanza IllegalStateException si ya estaba devuelto.
     */
    public Optional<Prestamo> devolver(String id) {
        Optional<Prestamo> encontrado = repository.buscarPorId(id);
        if (encontrado.isEmpty()) {
            return Optional.empty();
        }
        Prestamo p = encontrado.get();
        if ("DEVUELTO".equals(p.getEstado())) {
            throw new IllegalStateException("El préstamo " + id + " ya fue devuelto");
        }
        p.setFechaDevolucionReal(Fechas.formatear(LocalDate.now()));
        p.setEstado("DEVUELTO");
        repository.guardar(p);

        // Invalidar la caché para que la próxima consulta traiga el estado actualizado
        redis.delete(prefijo + id);
        return Optional.of(p);
    }

    /** Si un préstamo activo pasó su fecha límite, su estado pasa a ATRASADO. */
    private Prestamo actualizarAtraso(Prestamo p) {
        if ("ACTIVO".equals(p.getEstado()) && p.getFechaDevolucionEstimada() != null) {
            try {
                if (LocalDate.now().isAfter(Fechas.leer(p.getFechaDevolucionEstimada()))) {
                    p.setEstado("ATRASADO");
                }
            } catch (Exception ignorado) {
                // Fecha con otro formato: se deja el estado tal como está
            }
        }
        return p;
    }

    private Map<String, Object> respuesta(String fuente, long inicio, String clave, Prestamo p) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("fuente", fuente);
        r.put("tiempoRespuestaMs", System.currentTimeMillis() - inicio);
        r.put("claveRedis", clave);
        r.put("ttlSegundos", ttl.getSeconds());
        r.put("data", p);
        return r;
    }

    private String aJson(Prestamo p) {
        try {
            return mapper.writeValueAsString(p);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("No se pudo serializar el préstamo", e);
        }
    }

    private Prestamo desdeJson(String json) {
        try {
            return mapper.readValue(json, Prestamo.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("No se pudo leer el préstamo desde Redis", e);
        }
    }
}
