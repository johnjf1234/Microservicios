package ec.edu.uisrael.biblioteca.prestamos.controller;

import ec.edu.uisrael.biblioteca.prestamos.model.Prestamo;
import ec.edu.uisrael.biblioteca.prestamos.service.PrestamoService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/prestamos")
public class PrestamoController {

    private final PrestamoService service;

    public PrestamoController(PrestamoService service) {
        this.service = service;
    }

    /** GET /prestamos — lista todos los préstamos */
    @GetMapping({"", "/"})
    public Map<String, Object> listar() {
        return service.listar();
    }

    /** POST /prestamos — registra un préstamo */
    @PostMapping({"", "/"})
    public ResponseEntity<?> crear(@RequestBody Prestamo solicitud) {
        if (solicitud.getIsbn() == null || solicitud.getIsbn().isBlank()
                || solicitud.getMiembroId() == null || solicitud.getMiembroId().isBlank()) {
            return error(HttpStatus.BAD_REQUEST, "Los campos 'isbn' y 'miembroId' son obligatorios");
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(service.crear(solicitud));
    }

    /** GET /prestamos/health (declarado antes de /{id} por claridad; Spring prioriza la ruta literal) */
    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("servicio", "svc-prestamos");
        r.put("estado", "UP");
        r.put("puerto", 8092);
        r.put("timestamp", LocalDateTime.now().toString());
        return r;
    }

    /** GET /prestamos/{id} — consulta con caché Redis */
    @GetMapping("/{id}")
    public ResponseEntity<?> obtener(@PathVariable String id) {
        return service.obtenerPorId(id)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> error(HttpStatus.NOT_FOUND, "No existe el préstamo " + id));
    }

    /** PUT /prestamos/{id}/devolver — registra la devolución */
    @PutMapping("/{id}/devolver")
    public ResponseEntity<?> devolver(@PathVariable String id) {
        try {
            return service.devolver(id)
                    .<ResponseEntity<?>>map(ResponseEntity::ok)
                    .orElseGet(() -> error(HttpStatus.NOT_FOUND, "No existe el préstamo " + id));
        } catch (IllegalStateException e) {
            return error(HttpStatus.CONFLICT, e.getMessage());
        }
    }

    private ResponseEntity<?> error(HttpStatus status, String mensaje) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("error", status.getReasonPhrase());
        r.put("mensaje", mensaje);
        return ResponseEntity.status(status).body(r);
    }
}
