package ec.edu.uisrael.biblioteca.miembros.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import ec.edu.uisrael.biblioteca.miembros.model.Miembro;
import ec.edu.uisrael.biblioteca.miembros.repository.MiembroRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Lógica de miembros con el patrón Cache-Aside sobre Redis (TTL 120 s).
 */
@Service
public class MiembroService {

    public static final String FUENTE_BD = "BASE DE DATOS (~80ms)";
    public static final String FUENTE_CACHE = "CACHE Redis (~2ms)";
    public static final Set<String> TIPOS_VALIDOS = Set.of("ESTUDIANTE", "DOCENTE", "EXTERNO");
    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("EEE MMM dd yyyy", Locale.US);

    private final MiembroRepository repository;
    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;
    private final Duration ttl;
    private final String prefijo;

    public MiembroService(MiembroRepository repository, StringRedisTemplate redis, ObjectMapper mapper,
                          @Value("${cache.ttl-segundos:120}") long ttlSegundos,
                          @Value("${cache.prefijo:miembros:miembro:}") String prefijo) {
        this.repository = repository;
        this.redis = redis;
        this.mapper = mapper;
        this.ttl = Duration.ofSeconds(ttlSegundos);
        this.prefijo = prefijo;
    }

    public Optional<Map<String, Object>> obtenerPorId(String id) {
        long inicio = System.currentTimeMillis();
        String clave = prefijo + id;

        // 1. Consultar la caché
        String json = redis.opsForValue().get(clave);
        if (json != null) {
            return Optional.of(respuesta(FUENTE_CACHE, inicio, clave, desdeJson(json)));
        }

        // 2. Cache miss -> "base de datos"
        Optional<Miembro> miembro = repository.buscarPorId(id);
        if (miembro.isEmpty()) {
            return Optional.empty();
        }

        // 3. Guardar en caché con TTL
        redis.opsForValue().set(clave, aJson(miembro.get()), ttl);
        return Optional.of(respuesta(FUENTE_BD, inicio, clave, miembro.get()));
    }

    /** Lista todos los miembros (consulta directa a la "base de datos"). */
    public Map<String, Object> listar() {
        long inicio = System.currentTimeMillis();
        List<Miembro> miembros = repository.listar();
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("fuente", FUENTE_BD);
        r.put("tiempoRespuestaMs", System.currentTimeMillis() - inicio);
        r.put("total", miembros.size());
        r.put("data", miembros);
        return r;
    }

    /** Registra un miembro: id y fechaRegistro se generan automáticamente. */
    public Miembro crear(Miembro solicitud) {
        Miembro m = new Miembro();
        m.setNombre(solicitud.getNombre());
        m.setEmail(solicitud.getEmail());
        m.setTipoMiembro(solicitud.getTipoMiembro().toUpperCase());
        m.setFechaRegistro(LocalDate.now().format(FORMATO_FECHA));
        m.setPrestamosActivos(solicitud.getPrestamosActivos() != null ? solicitud.getPrestamosActivos() : 0);
        return repository.insertar(m);
    }

    private Map<String, Object> respuesta(String fuente, long inicio, String clave, Miembro m) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("fuente", fuente);
        r.put("tiempoRespuestaMs", System.currentTimeMillis() - inicio);
        r.put("claveRedis", clave);
        r.put("ttlSegundos", ttl.getSeconds());
        r.put("data", m);
        return r;
    }

    private String aJson(Miembro m) {
        try {
            return mapper.writeValueAsString(m);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("No se pudo serializar el miembro", e);
        }
    }

    private Miembro desdeJson(String json) {
        try {
            return mapper.readValue(json, Miembro.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("No se pudo leer el miembro desde Redis", e);
        }
    }
}
