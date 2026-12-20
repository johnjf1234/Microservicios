package ec.edu.uisrael.biblioteca.catalogo.controller;

import ec.edu.uisrael.biblioteca.catalogo.model.Libro;
import ec.edu.uisrael.biblioteca.catalogo.service.LibroService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class CatalogoController {

    private final LibroService service;

    public CatalogoController(LibroService service) {
        this.service = service;
    }

    /** GET /libros  y  GET /catalogo — lista todos los libros */
    @GetMapping({"/libros", "/libros/", "/catalogo", "/catalogo/"})
    public Map<String, Object> listarLibros() {
        return service.listar();
    }

    /** GET /libros/{isbn}  y  GET /catalogo/{isbn} — consulta con caché Redis */
    @GetMapping({"/libros/{isbn}", "/catalogo/{isbn}"})
    public ResponseEntity<?> obtenerLibro(@PathVariable String isbn) {
        return service.obtenerPorIsbn(isbn)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> error(HttpStatus.NOT_FOUND, "No existe un libro con ISBN " + isbn));
    }

    /** POST /libros — registra un libro */
    @PostMapping({"/libros", "/libros/", "/catalogo", "/catalogo/"})
    public ResponseEntity<?> crearLibro(@RequestBody Libro libro) {
        if (libro.getIsbn() == null || libro.getIsbn().isBlank() || libro.getTitulo() == null) {
            return error(HttpStatus.BAD_REQUEST, "Los campos 'isbn' y 'titulo' son obligatorios");
        }
        if (service.existe(libro.getIsbn())) {
            return error(HttpStatus.CONFLICT, "Ya existe un libro con ISBN " + libro.getIsbn());
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(service.crear(libro));
    }

    /** GET /catalogo/health */
    @GetMapping("/catalogo/health")
    public Map<String, Object> health() {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("servicio", "svc-catalogo");
        r.put("estado", "UP");
        r.put("puerto", 8091);
        r.put("timestamp", LocalDateTime.now().toString());
        return r;
    }

    private ResponseEntity<?> error(HttpStatus status, String mensaje) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("error", status.getReasonPhrase());
        r.put("mensaje", mensaje);
        return ResponseEntity.status(status).body(r);
    }
}
