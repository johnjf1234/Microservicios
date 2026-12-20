package ec.edu.uisrael.biblioteca.miembros.controller;

import ec.edu.uisrael.biblioteca.miembros.model.Miembro;
import ec.edu.uisrael.biblioteca.miembros.service.MiembroService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/miembros")
public class MiembroController {

    private final MiembroService service;

    public MiembroController(MiembroService service) {
        this.service = service;
    }

    /** GET /miembros — lista todos los miembros */
    @GetMapping({"", "/"})
    public Map<String, Object> listar() {
        return service.listar();
    }

    /** POST /miembros — registra un miembro */
    @PostMapping({"", "/"})
    public ResponseEntity<?> crear(@RequestBody Miembro solicitud) {
        if (solicitud.getNombre() == null || solicitud.getNombre().isBlank()
                || solicitud.getEmail() == null || solicitud.getEmail().isBlank()) {
            return error(HttpStatus.BAD_REQUEST, "Los campos 'nombre' y 'email' son obligatorios");
        }
        if (solicitud.getTipoMiembro() == null
                || !MiembroService.TIPOS_VALIDOS.contains(solicitud.getTipoMiembro().toUpperCase())) {
            return error(HttpStatus.BAD_REQUEST, "tipoMiembro debe ser ESTUDIANTE, DOCENTE o EXTERNO");
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(service.crear(solicitud));
    }

    /** GET /miembros/health */
    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("servicio", "svc-miembros");
        r.put("estado", "UP");
        r.put("puerto", 8093);
        r.put("timestamp", LocalDateTime.now().toString());
        return r;
    }

    /** GET /miembros/{id} — consulta con caché Redis */
    @GetMapping("/{id}")
    public ResponseEntity<?> obtener(@PathVariable String id) {
        return service.obtenerPorId(id)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> error(HttpStatus.NOT_FOUND, "No existe el miembro " + id));
    }

    private ResponseEntity<?> error(HttpStatus status, String mensaje) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("error", status.getReasonPhrase());
        r.put("mensaje", mensaje);
        return ResponseEntity.status(status).body(r);
    }
}
