package ec.edu.uisrael.biblioteca.prestamos.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import ec.edu.uisrael.biblioteca.prestamos.model.Prestamo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Abre la conexión con Redis y precalienta Jackson al arrancar el servicio.
 * Así la primera consulta mide solo la latencia de la "base de datos" (~80 ms)
 * y no el tiempo de conexión inicial de la JVM con Redis.
 */
@Component
public class CalentamientoRedis {

    private static final Logger log = LoggerFactory.getLogger(CalentamientoRedis.class);

    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;

    public CalentamientoRedis(StringRedisTemplate redis, ObjectMapper mapper) {
        this.redis = redis;
        this.mapper = mapper;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void calentar() {
        try {
            for (int i = 0; i < 50; i++) {
                redis.opsForValue().get("calentamiento:svc-prestamos");
                mapper.writeValueAsString(Map.of("i", i));
                mapper.readValue(mapper.writeValueAsString(new Prestamo()), Prestamo.class);
            }
            log.info("Conexión con Redis lista (svc-prestamos)");
        } catch (Exception e) {
            log.warn("Redis aún no disponible: {}", e.getMessage());
        }
    }
}
