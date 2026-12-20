# Sistema de Gestión de Biblioteca Digital — Microservicios

Actividad de la asignatura **Microservicios** (UTI). Se replica la arquitectura vista en clase
(API Gateway NGINX + 3 microservicios Spring Boot + caché Redis + Docker Compose) para el dominio
de una biblioteca digital.

## Arquitectura

```
                         ┌──────────────────────────┐
  Cliente ──────────────▶│  API Gateway (NGINX)     │  :8080
  (curl / Postman)       └──────┬─────────┬─────────┘
                                │         │         │
          /api/catalogo/        │         │ /api/prestamos/     /api/miembros/
                                ▼         ▼                     ▼
                      svc-catalogo   svc-prestamos        svc-miembros
                         :8091          :8092                :8093
                           │              │                    │
                           └──────────────┼────────────────────┘
                                          ▼
                                 Redis (caché compartida) :6379
```

- Los 3 microservicios **no se comunican entre sí**; cada uno tiene su propio modelo y su propia
  "base de datos" en memoria.
- La "base de datos" se simula con un mapa en memoria y una espera de **~80 ms** por consulta,
  igual que en la práctica guiada.
- Patrón **Cache-Aside**: el servicio consulta primero Redis; si no encuentra el dato, va a la
  base de datos y lo guarda en Redis con TTL.

| Servicio      | Puerto | TTL caché | Prefijo de claves Redis |
|---------------|--------|-----------|-------------------------|
| svc-catalogo  | 8091   | 60 s      | `catalogo:libro:`       |
| svc-prestamos | 8092   | 60 s      | `prestamos:prestamo:`   |
| svc-miembros  | 8093   | 120 s     | `miembros:miembro:`     |

## Rutas del API Gateway (puerto 8080)

| Ruta en el Gateway        | Microservicio destino | Ruta interna       |
|---------------------------|-----------------------|--------------------|
| `/api/catalogo/...`       | svc-catalogo:8091     | `/catalogo/...`    |
| `/api/prestamos/...`      | svc-prestamos:8092    | `/prestamos/...`   |
| `/api/miembros/...`       | svc-miembros:8093     | `/miembros/...`    |

Las rutas directas de la semana 1 (`/libros`, `/catalogo`, `/prestamos`, `/miembros`) se mantienen.
NGINX usa el DNS interno de Docker (`resolver 127.0.0.11`) para no quedarse con IPs viejas cuando
un contenedor se vuelve a crear. Cada respuesta incluye las cabeceras `X-Gateway` y `X-Upstream`.

## Estructura del repositorio

```
biblioteca-microservicios/
├── docker-compose.yml
├── gateway/nginx.conf
├── svc-catalogo/    (Dockerfile, pom.xml, src/...)
├── svc-prestamos/   (Dockerfile, pom.xml, src/...)
├── svc-miembros/    (Dockerfile, pom.xml, src/...)
├── postman/Biblioteca-Microservicios.postman_collection.json
└── pruebas.ps1      (script que genera todas las evidencias)
```

Cada servicio sigue capas: `controller` → `service` (lógica + caché) → `repository` ("BD") → `model`.

## Cómo levantar el sistema

Requisito: Docker Desktop encendido. No hace falta tener Maven ni Java instalados, porque cada
Dockerfile compila el proyecto dentro de una imagen de Maven.

```bash
docker compose up --build -d
docker compose ps        # captura 1: todos los contenedores "running"
```

La primera vez tarda unos minutos (descarga dependencias de Maven). Para apagar todo:

```bash
docker compose down
```

## Endpoints

| Servicio      | Método | Ruta directa (puerto)              | Ruta por el Gateway (8080)           | Caché |
|---------------|--------|------------------------------------|--------------------------------------|-------|
| svc-catalogo  | GET    | `/libros` o `/catalogo`            | `/api/catalogo/`                     |       |
|               | GET    | `/libros/{isbn}`                   | `/api/catalogo/{isbn}`               | Sí    |
|               | POST   | `/libros`                          | `/api/catalogo/`                     | Invalida la clave |
|               | GET    | `/catalogo/health`                 | `/api/catalogo/health`               |       |
| svc-prestamos | GET    | `/prestamos`                       | `/api/prestamos/`                    |       |
|               | GET    | `/prestamos/{id}`                  | `/api/prestamos/{id}`                | Sí    |
|               | POST   | `/prestamos`                       | `/api/prestamos/`                    |       |
|               | PUT    | `/prestamos/{id}/devolver`         | `/api/prestamos/{id}/devolver`       | Invalida la clave |
|               | GET    | `/prestamos/health`                | `/api/prestamos/health`              |       |
| svc-miembros  | GET    | `/miembros`                        | `/api/miembros/`                     |       |
|               | GET    | `/miembros/{id}`                   | `/api/miembros/{id}`                 | Sí    |
|               | POST   | `/miembros`                        | `/api/miembros/`                     |       |
|               | GET    | `/miembros/health`                 | `/api/miembros/health`               |       |

### Datos precargados

- Libros: `978-3-16-148410-0`, `978-84-376-0494-7`, `978-0-13-468599-1`, `978-1-61729-454-2`
- Préstamos: `PRE-1780676532330` (activo), `PRE-1780676532331` (vencido → se muestra como ATRASADO)
- Miembros: `M001`, `M002`, `M003`

## Generar todas las evidencias (Windows)

Con el sistema levantado, ejecuta en PowerShell desde la carpeta del proyecto:

```powershell
powershell -ExecutionPolicy Bypass -File .\pruebas.ps1
```

El script limpia Redis y muestra, en bloques separados para capturar:
1. `docker compose ps`
2. BASE DE DATOS → CACHE en los 3 servicios, directo por puerto
3. BASE DE DATOS → CACHE en los 3 servicios, a través del Gateway
4. Pruebas GET/POST a través del Gateway
5. `redis-cli KEYS *` con las claves de los 3 servicios

## Pruebas a través del Gateway (puerto 8080)

> En Windows PowerShell usa `curl.exe` en lugar de `curl`. También puedes importar la colección de
> Postman de la carpeta `postman/`.

### 1. Health checks
```bash
curl http://localhost:8080/api/catalogo/health
curl http://localhost:8080/api/prestamos/health
curl http://localhost:8080/api/miembros/health
```

### 2. BASE DE DATOS vs CACHE Redis (repetir para cada servicio)
Ejecuta la misma consulta **dos veces seguidas**:

```bash
curl http://localhost:8080/api/catalogo/978-3-16-148410-0     # 1ª vez → "fuente": "BASE DE DATOS (~80ms)"
curl http://localhost:8080/api/catalogo/978-3-16-148410-0     # 2ª vez → "fuente": "CACHE Redis (~2ms)"

curl http://localhost:8080/api/prestamos/PRE-1780676532330
curl http://localhost:8080/api/prestamos/PRE-1780676532330

curl http://localhost:8080/api/miembros/M001
curl http://localhost:8080/api/miembros/M001
```

Ejemplo de respuesta:
```json
{
  "fuente": "CACHE Redis (~2ms)",
  "tiempoRespuestaMs": 2,
  "claveRedis": "catalogo:libro:978-3-16-148410-0",
  "ttlSegundos": 60,
  "data": {
    "isbn": "978-3-16-148410-0",
    "titulo": "Cien Años de Soledad",
    "autor": "Gabriel García Márquez",
    "genero": "Realismo mágico",
    "anioPublicacion": 1967,
    "disponible": true,
    "copiasTotales": 5,
    "copiasDisponibles": 3
  }
}
```

Después del TTL (60 s o 120 s) la clave expira y la siguiente consulta vuelve a ir a la base de datos.

### 3. Crear registros (POST)
```bash
curl -X POST http://localhost:8080/api/catalogo/ -H "Content-Type: application/json" \
  -d '{"isbn":"978-0-7432-7356-5","titulo":"El Principito","autor":"Antoine de Saint-Exupéry","genero":"Fábula","anioPublicacion":1943,"copiasTotales":4,"copiasDisponibles":4}'

curl -X POST http://localhost:8080/api/miembros/ -H "Content-Type: application/json" \
  -d '{"nombre":"Alexander Patiño","email":"alexander.patino@uisrael.edu.ec","tipoMiembro":"ESTUDIANTE"}'

curl -X POST http://localhost:8080/api/prestamos/ -H "Content-Type: application/json" \
  -d '{"isbn":"978-3-16-148410-0","miembroId":"M001"}'
```

### 4. Devolver un préstamo
```bash
curl -X PUT http://localhost:8080/api/prestamos/PRE-1780676532330/devolver
curl http://localhost:8080/api/prestamos/PRE-1780676532330    # estado DEVUELTO (la caché se invalidó)
```

### 5. Listados (GET de todos los registros)
```bash
curl http://localhost:8080/api/catalogo/
curl http://localhost:8080/api/prestamos/
curl http://localhost:8080/api/miembros/
```

### 6. Ver las claves directamente en Redis
```bash
docker exec -it biblioteca-redis redis-cli KEYS "*"
docker exec -it biblioteca-redis redis-cli TTL "miembros:miembro:M001"
```

## Tecnologías
Java 17 · Spring Boot 3.3 · Maven · Spring Data Redis · Redis 7 · NGINX · Docker Compose
