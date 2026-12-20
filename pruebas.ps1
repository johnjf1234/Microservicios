# =====================================================================
#  pruebas.ps1  -  Evidencias de la Tarea 2 (Biblioteca Digital)
#  Uso (PowerShell, en la carpeta del proyecto, con el sistema levantado):
#     docker compose up --build -d
#     powershell -ExecutionPolicy Bypass -File .\pruebas.ps1
#  Ejecuta todo y deja la salida lista para tomar las capturas.
# =====================================================================

$GW = "http://localhost:8080"
$ErrorActionPreference = "Stop"

function Titulo($texto) {
    Write-Host ""
    Write-Host ("=" * 72) -ForegroundColor DarkCyan
    Write-Host "  $texto" -ForegroundColor Cyan
    Write-Host ("=" * 72) -ForegroundColor DarkCyan
}

function Consultar($etiqueta, $url) {
    $sw = [System.Diagnostics.Stopwatch]::StartNew()
    $r = Invoke-RestMethod -Uri $url -Method Get
    $sw.Stop()
    $color = if ($r.fuente -like "CACHE*") { "Green" } else { "Yellow" }
    Write-Host ("  {0,-10} GET {1}" -f $etiqueta, $url)
    Write-Host ("             fuente: {0,-24} tiempo servicio: {1,4} ms   (cliente: {2} ms)" -f `
        $r.fuente, $r.tiempoRespuestaMs, $sw.ElapsedMilliseconds) -ForegroundColor $color
    Write-Host ("             claveRedis: {0}   TTL: {1} s" -f $r.claveRedis, $r.ttlSegundos) -ForegroundColor DarkGray
}

function Flujo($servicio, $url) {
    Write-Host ""
    Write-Host "  >> $servicio" -ForegroundColor White
    Consultar "1a vez" $url
    Consultar "2a vez" $url
    Consultar "3a vez" $url
}

function Mostrar($metodo, $url, $body) {
    Write-Host ""
    Write-Host "  $metodo $url" -ForegroundColor White
    if ($body) {
        $r = Invoke-RestMethod -Uri $url -Method $metodo -ContentType "application/json; charset=utf-8" `
             -Body ([System.Text.Encoding]::UTF8.GetBytes($body))
    } else {
        $r = Invoke-RestMethod -Uri $url -Method $metodo
    }
    ($r | ConvertTo-Json -Depth 5 -Compress).Substring(0, [Math]::Min(230, ($r | ConvertTo-Json -Depth 5 -Compress).Length)) |
        Write-Host -ForegroundColor Gray
}

# ---------------------------------------------------------------------
Titulo "CAPTURA 1 - docker compose ps"
docker compose ps

# Se limpia Redis para que la primera consulta vaya siempre a la base de datos
docker exec biblioteca-redis redis-cli FLUSHALL | Out-Null

# ---------------------------------------------------------------------
Titulo "CAPTURA 2 - BASE DE DATOS (~80ms) -> CACHE Redis (~2ms)  [directo por puerto]"
Flujo "svc-catalogo  (puerto 8091)" "http://localhost:8091/libros/978-3-16-148410-0"
Flujo "svc-prestamos (puerto 8092)" "http://localhost:8092/prestamos/PRE-1780676532330"
Flujo "svc-miembros  (puerto 8093)" "http://localhost:8093/miembros/M001"

# ---------------------------------------------------------------------
Titulo "CAPTURA 3 - BASE DE DATOS -> CACHE a traves del API Gateway (puerto 8080)"
Flujo "/api/catalogo/  -> svc-catalogo"  "$GW/api/catalogo/978-84-376-0494-7"
Flujo "/api/prestamos/ -> svc-prestamos" "$GW/api/prestamos/PRE-1780676532331"
Flujo "/api/miembros/  -> svc-miembros"  "$GW/api/miembros/M002"

# ---------------------------------------------------------------------
Titulo "CAPTURA 4 - Pruebas GET/POST a traves del API Gateway (puerto 8080)"
Mostrar GET  "$GW/health"
Mostrar GET  "$GW/api/catalogo/health"
Mostrar GET  "$GW/api/prestamos/health"
Mostrar GET  "$GW/api/miembros/health"

Mostrar GET  "$GW/api/catalogo/"
Mostrar POST "$GW/api/catalogo/" ('{"isbn":"978-0-7432-7356-' + (Get-Random -Maximum 9999) + '","titulo":"El Principito","autor":"Antoine de Saint-Exupery","genero":"Fabula","anioPublicacion":1943,"copiasTotales":4}')

Mostrar GET  "$GW/api/miembros/"
Mostrar POST "$GW/api/miembros/" '{"nombre":"Estudiante UISRAEL","email":"estudiante@uisrael.edu.ec","tipoMiembro":"ESTUDIANTE"}'

Mostrar GET  "$GW/api/prestamos/"
Mostrar POST "$GW/api/prestamos/" '{"isbn":"978-84-376-0494-7","miembroId":"M003"}'

# ---------------------------------------------------------------------
Titulo "CAPTURA 5 - redis-cli KEYS *  (claves de los 3 servicios)"
docker exec biblioteca-redis redis-cli KEYS "*"
Write-Host ""
Write-Host "  TTL restante de algunas claves:" -ForegroundColor White
foreach ($k in "catalogo:libro:978-3-16-148410-0", "prestamos:prestamo:PRE-1780676532330", "miembros:miembro:M001") {
    $ttl = docker exec biblioteca-redis redis-cli TTL $k
    Write-Host ("    {0,-40} {1} s" -f $k, $ttl)
}
Write-Host ""
Write-Host "Listo. Toma una captura de cada bloque." -ForegroundColor Green
