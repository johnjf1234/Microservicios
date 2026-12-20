package ec.edu.uisrael.biblioteca.miembros.model;

/**
 * Modelo de datos del microservicio de miembros.
 * tipoMiembro: ESTUDIANTE, DOCENTE o EXTERNO.
 */
public class Miembro {

    private String id;
    private String nombre;
    private String email;
    private String tipoMiembro;
    private String fechaRegistro;
    private Integer prestamosActivos;

    public Miembro() {
    }

    public Miembro(String id, String nombre, String email, String tipoMiembro,
                   String fechaRegistro, Integer prestamosActivos) {
        this.id = id;
        this.nombre = nombre;
        this.email = email;
        this.tipoMiembro = tipoMiembro;
        this.fechaRegistro = fechaRegistro;
        this.prestamosActivos = prestamosActivos;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getTipoMiembro() { return tipoMiembro; }
    public void setTipoMiembro(String tipoMiembro) { this.tipoMiembro = tipoMiembro; }

    public String getFechaRegistro() { return fechaRegistro; }
    public void setFechaRegistro(String fechaRegistro) { this.fechaRegistro = fechaRegistro; }

    public Integer getPrestamosActivos() { return prestamosActivos; }
    public void setPrestamosActivos(Integer prestamosActivos) { this.prestamosActivos = prestamosActivos; }
}
