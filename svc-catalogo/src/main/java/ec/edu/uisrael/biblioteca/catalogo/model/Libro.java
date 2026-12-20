package ec.edu.uisrael.biblioteca.catalogo.model;

/**
 * Modelo de datos del microservicio de catálogo.
 */
public class Libro {

    private String isbn;
    private String titulo;
    private String autor;
    private String genero;
    private Integer anioPublicacion;
    private Boolean disponible;
    private Integer copiasTotales;
    private Integer copiasDisponibles;

    public Libro() {
    }

    public Libro(String isbn, String titulo, String autor, String genero, Integer anioPublicacion,
                 Integer copiasTotales, Integer copiasDisponibles) {
        this.isbn = isbn;
        this.titulo = titulo;
        this.autor = autor;
        this.genero = genero;
        this.anioPublicacion = anioPublicacion;
        this.copiasTotales = copiasTotales;
        this.copiasDisponibles = copiasDisponibles;
        this.disponible = copiasDisponibles != null && copiasDisponibles > 0;
    }

    public String getIsbn() { return isbn; }
    public void setIsbn(String isbn) { this.isbn = isbn; }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public String getAutor() { return autor; }
    public void setAutor(String autor) { this.autor = autor; }

    public String getGenero() { return genero; }
    public void setGenero(String genero) { this.genero = genero; }

    public Integer getAnioPublicacion() { return anioPublicacion; }
    public void setAnioPublicacion(Integer anioPublicacion) { this.anioPublicacion = anioPublicacion; }

    public Boolean getDisponible() { return disponible; }
    public void setDisponible(Boolean disponible) { this.disponible = disponible; }

    public Integer getCopiasTotales() { return copiasTotales; }
    public void setCopiasTotales(Integer copiasTotales) { this.copiasTotales = copiasTotales; }

    public Integer getCopiasDisponibles() { return copiasDisponibles; }
    public void setCopiasDisponibles(Integer copiasDisponibles) { this.copiasDisponibles = copiasDisponibles; }
}
