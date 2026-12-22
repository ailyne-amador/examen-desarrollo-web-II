# API REST de Álbumes y Láminas

API para registrar álbumes, sus láminas, el progreso de una colección y el historial de cambios. No incluye frontend ni autenticación. Se consume por HTTP.

## Requisitos

- Java 21.
- Docker con Docker Compose y el daemon iniciado.
- No hace falta instalar MySQL: Compose levanta MySQL 8.4 en un contenedor. La API se ejecuta localmente con el Maven Wrapper.

## Configuración y arranque

Copia `.env.example` a `.env` en la raíz del proyecto. Docker Compose usa ese archivo para configurar MySQL y Spring lo importa como propiedades. Los valores incluidos son solo para desarrollo local.

| Variable | Predeterminado | Uso |
|---|---|---|
| `DB_NAME` | `albumes` | Base de datos |
| `DB_USERNAME` | `albumes` | Usuario de la aplicación |
| `DB_PASSWORD` | `albumes_dev` | Contraseña de la aplicación |
| `DB_ROOT_PASSWORD` | `root_dev` | Contraseña root de MySQL |
| `DB_PORT` | `3306` | Puerto de MySQL en el equipo |

Git Bash/Linux/macOS, desde la raíz del proyecto:

```bash
cp -n .env.example .env
docker compose up -d
./mvnw spring-boot:run
```

Windows PowerShell:

```powershell
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
docker compose up -d
.\mvnw.cmd spring-boot:run
```

La API queda disponible en `http://localhost:8080`. Flyway crea y valida el esquema al iniciar. Si cambias `DB_PORT`, usa el mismo valor para Compose y para la conexión de la API.

Para detener MySQL sin eliminar el volumen, ejecuta `docker compose down`. **`docker compose down -v` elimina la base de datos y las imágenes guardadas en ella.**

### Maven Wrapper en Windows/Git Bash

Si `./mvnw` falla con `HOME: unbound variable`, define `HOME` solo en esa terminal antes de ejecutar Maven:

```bash
export HOME="$(cygpath -u "$USERPROFILE")"
```

O para un único comando:

```bash
HOME="$(cygpath -u "$USERPROFILE")" ./mvnw spring-boot:run
```

No fijes `HOME` globalmente en Windows.

## Pruebas

Las pruebas de integración usan Testcontainers y requieren Docker disponible. Desde Git Bash/Linux/macOS:

```bash
./mvnw clean verify
```

En Windows PowerShell:

```powershell
.\mvnw.cmd clean verify
```

Si Git Bash presenta el error de `HOME` indicado arriba, aplica esa solución al comando de Maven.

## Convenciones HTTP

- Los endpoints JSON reciben `Content-Type: application/json` cuando tienen cuerpo y normalmente responden `application/json`.
- No se requiere autenticación.
- Los identificadores de ruta son numéricos (`Long`).
- Los `PUT` de álbum y lámina reciben el objeto completo del recurso; los campos opcionales omitidos quedan en `null`. Para cambiar solo el estado de colección existe el `PATCH` específico.
- Los endpoints de imagen usan `multipart/form-data` con el campo de archivo `archivo`. Deja que Postman o cURL genere el `boundary`; no fijes manualmente el header multipart.

Todos los errores usan este formato. `errores` contiene los campos inválidos en validaciones y queda vacío para los demás errores:

```json
{
  "timestamp": "2026-12-20T15:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "mensaje": "Error de validación",
  "path": "/api/albumes",
  "errores": {
    "nombre": "El nombre es obligatorio"
  }
}
```

Los errores inesperados devuelven `500` con el mismo formato y sin stacktrace en la respuesta. Códigos usados: `400` solicitud/validación inválida, `404` recurso inexistente, `409` regla de negocio o integridad, `413` archivo demasiado grande y `415` formato de imagen no soportado.

## Requests y respuestas

### Crear o actualizar un álbum

El request `AlbumRequest` se usa en `POST /api/albumes` y `PUT /api/albumes/{id}`:

```json
{
  "nombre": "Colección de ejemplo",
  "editorial": "Editorial de ejemplo",
  "totalLaminas": 3,
  "anioLanzamiento": 2024,
  "categoria": "Fútbol"
}
```

`nombre` es obligatorio (máximo 150 caracteres); `totalLaminas` es obligatorio y mínimo 1; `editorial` es opcional (máximo 100); `categoria` es opcional (máximo 80); `anioLanzamiento` es opcional y debe estar entre 1900 y el año actual + 1.

`AlbumResponse`:

```json
{
  "id": 12,
  "nombre": "Colección de ejemplo",
  "editorial": "Editorial de ejemplo",
  "totalLaminas": 3,
  "anioLanzamiento": 2024,
  "categoria": "Fútbol",
  "createdAt": "2026-12-20T15:00:00Z",
  "updatedAt": "2026-12-20T15:00:00Z"
}
```

Las fechas son `Instant` en ISO-8601 UTC y variarán por ejecución.

### Crear o actualizar una lámina

El request `LaminaRequest` se usa en `POST /api/albumes/{albumId}/laminas`, `PUT /api/laminas/{id}` y dentro del lote:

```json
{
  "numero": "ARG1",
  "nombre": "Escudo",
  "rareza": "brillante",
  "obtenida": true,
  "cantidadRepetidas": 2
}
```

`numero` y `nombre` son obligatorios (máximo 20 y 150 caracteres); `rareza` es opcional (máximo 50); `obtenida` se normaliza a `false` si se omite; `cantidadRepetidas` se normaliza a `0` si se omite y no puede ser negativa. Si `obtenida` es `false`, las repetidas deben ser `0`. El número es único por álbum sin distinguir mayúsculas. El álbum se determina por la ruta al crear; no se puede cambiar al actualizar.

`LaminaResponse`:

```json
{
  "id": 34,
  "albumId": 12,
  "numero": "ARG1",
  "nombre": "Escudo",
  "rareza": "brillante",
  "obtenida": true,
  "cantidadRepetidas": 2,
  "tieneImagen": false,
  "createdAt": "2026-12-20T15:00:00Z",
  "updatedAt": "2026-12-20T15:00:00Z"
}
```

Para la carga masiva, el cuerpo es `{"laminas": [ ... ]}`. Debe contener entre 1 y 1000 requests válidos; el lote se guarda completo o no se guarda.

Para `PATCH /api/laminas/{id}/coleccion`, ambos campos son obligatorios:

```json
{"obtenida": true, "cantidadRepetidas": 2}
```

### Respuestas de colección e historial

`GET /api/albumes/{id}/progreso` devuelve:

```json
{
  "registradas": 3,
  "obtenidas": 2,
  "faltantes": 1,
  "sinRegistrar": 0,
  "totalRepetidas": 3,
  "porcentaje": 66.67
}
```

`GET /api/albumes/{albumId}/laminas/repetidas` devuelve `{"laminas": [LaminaResponse, ...], "totalRepetidas": 3}`. Faltantes solo incluye láminas registradas con `obtenida: false`; no hay información para listar códigos aún no registrados.

Los endpoints de historial devuelven una lista de objetos con `revision`, `fecha`, `tipoCambio` (`CREACION`, `MODIFICACION` o `ELIMINACION`) y `datos`, que contiene el estado de esa revisión. El historial de lámina no incluye bytes de imagen.

## Endpoints

En la tabla, `AlbumRequest`, `LaminaRequest` y `LoteLaminasRequest` son los cuerpos JSON descritos arriba. En rutas con cuerpo JSON, usa `Content-Type: application/json` y `Accept: application/json`. En GET JSON, usa `Accept: application/json`; en DELETE no hay cuerpo. Los errores inesperados `500` usan el formato común indicado antes.

| Método y URL | Parámetros | Headers | Request | Respuesta de éxito | Errores específicos |
|---|---|---|---|---|---|
| `POST /api/albumes` | — | JSON | `AlbumRequest` | `201` `AlbumResponse` | `400` validación o JSON inválido |
| `GET /api/albumes` | — | `Accept: application/json` | — | `200` `AlbumResponse[]` | — |
| `GET /api/albumes/{id}` | Ruta: `id` | `Accept: application/json` | — | `200` `AlbumResponse` | `404` álbum inexistente |
| `PUT /api/albumes/{id}` | Ruta: `id` | JSON | `AlbumRequest` completo | `200` `AlbumResponse` | `400` validación; `404` álbum inexistente; `409` total menor que láminas registradas |
| `DELETE /api/albumes/{id}` | Ruta: `id` | — | — | `204`, sin cuerpo | `404` álbum inexistente |
| `GET /api/albumes/{id}/progreso` | Ruta: `id` | `Accept: application/json` | — | `200` `AlbumProgresoResponse` | `404` álbum inexistente |
| `GET /api/albumes/{id}/historial` | Ruta: `id` | `Accept: application/json` | — | `200` `HistorialResponse<AlbumResponse>[]` | `404` id sin historial |
| `POST /api/albumes/{albumId}/laminas` | Ruta: `albumId` | JSON | `LaminaRequest` | `201` `LaminaResponse` | `400` validación; `404` álbum inexistente; `409` número duplicado o álbum lleno |
| `POST /api/albumes/{albumId}/laminas/lote` | Ruta: `albumId` | JSON | `LoteLaminasRequest` | `201` `LaminaResponse[]` | `400` lote vacío, mayor de 1000 o inválido; `404` álbum inexistente; `409` duplicados o capacidad insuficiente |
| `GET /api/albumes/{albumId}/laminas` | Ruta: `albumId` | `Accept: application/json` | — | `200` `LaminaResponse[]` | `404` álbum inexistente |
| `GET /api/albumes/{albumId}/laminas/faltantes` | Ruta: `albumId` | `Accept: application/json` | — | `200` `LaminaResponse[]` con `obtenida: false` | `404` álbum inexistente |
| `GET /api/albumes/{albumId}/laminas/repetidas` | Ruta: `albumId` | `Accept: application/json` | — | `200` `LaminasRepetidasResponse` | `404` álbum inexistente |
| `GET /api/laminas/{id}` | Ruta: `id` | `Accept: application/json` | — | `200` `LaminaResponse` | `404` lámina inexistente |
| `PUT /api/laminas/{id}` | Ruta: `id` | JSON | `LaminaRequest` completo; no incluye `albumId` | `200` `LaminaResponse` | `400` validación; `404` lámina inexistente; `409` número duplicado en el álbum |
| `PATCH /api/laminas/{id}/coleccion` | Ruta: `id` | JSON | `LaminaColeccionRequest` | `200` `LaminaResponse` | `400` validación; `404` lámina inexistente |
| `DELETE /api/laminas/{id}` | Ruta: `id` | — | — | `204`, sin cuerpo | `404` lámina inexistente |
| `GET /api/laminas/{id}/historial` | Ruta: `id` | `Accept: application/json` | — | `200` `HistorialResponse<LaminaHistorialDatosResponse>[]` | `404` id sin historial |
| `PUT /api/laminas/{laminaId}/imagen` | Ruta: `laminaId` | `multipart/form-data` (boundary automático) | Form-data `archivo` de tipo File | `200`, sin cuerpo | `400` archivo vacío; `404` lámina inexistente; `413` más de 5 MB; `415` contenido no JPG/PNG/WEBP |
| `GET /api/laminas/{laminaId}/imagen` | Ruta: `laminaId` | `Accept: image/jpeg, image/png, image/webp` | — | `200` bytes; `Content-Type` detectado | `404` lámina inexistente o sin imagen |
| `DELETE /api/laminas/{laminaId}/imagen` | Ruta: `laminaId` | — | — | `204`, sin cuerpo | `404` lámina inexistente; si existe pero no tiene imagen, también devuelve `204` |

Las respuestas `204` no contienen cuerpo. Las respuestas de `GET` de imagen son bytes, no JSON; los errores siguen usando el formato JSON común.

## Reglas de negocio

- No se repite `numero` dentro del mismo álbum, sin distinguir mayúsculas (`409`).
- No se pueden crear más láminas que `totalLaminas`, tampoco mediante lotes. La carga masiva es atómica y admite hasta 1000 láminas por request.
- No se puede actualizar `totalLaminas` a un valor menor que las láminas ya registradas (`409`).
- Si `obtenida` es `false`, `cantidadRepetidas` debe ser `0` (`400`). Las repetidas cuentan copias extra, no la lámina original.
- Un `PUT` de lámina no cambia su álbum.
- Cada lámina tiene como máximo una imagen; una nueva carga la reemplaza. Solo se aceptan JPG, PNG y WEBP, comprobando el contenido real del archivo; tamaño máximo 5 MB. Archivo vacío: `400`; contenido no admitido: `415`; exceso: `413`.
- Eliminar una lámina elimina su imagen; eliminar un álbum elimina sus láminas e imágenes.

Progreso: `registradas` cuenta láminas creadas; `obtenidas` cuenta las que tienen `obtenida: true`; `faltantes = totalLaminas - obtenidas`; `sinRegistrar = totalLaminas - registradas`; `totalRepetidas` suma las copias extra; `porcentaje = obtenidas * 100 / totalLaminas`, con dos decimales.

## Flujo de ejemplo

Ejecuta estos pasos en orden desde la raíz. Los ejemplos usan un álbum de tres láminas; copia el `id` devuelto por la API en `ALBUM_ID` y `LAMINA_ID` cuando se indica. En Windows, usa `curl.exe` si `curl` está asociado a otro comando.

1. Crear el álbum y copiar el `id` de la respuesta:

   ```bash
   curl -i -X POST http://localhost:8080/api/albumes \
     -H 'Content-Type: application/json' \
     -d '{"nombre":"Colección de ejemplo","editorial":"Editorial de ejemplo","totalLaminas":3,"categoria":"Fútbol"}'
   ```

   Define `ALBUM_ID` con ese id antes de continuar.

2. Actualizar el álbum con el cuerpo completo (opcional, genera una revisión `MODIFICACION`):

   ```bash
   curl -i -X PUT "http://localhost:8080/api/albumes/$ALBUM_ID" \
     -H 'Content-Type: application/json' \
     -d '{"nombre":"Colección de ejemplo","editorial":"Editorial actualizada","totalLaminas":3,"categoria":"Fútbol"}'
   ```

3. Cargar dos láminas y crear la tercera. Copia el `id` de `ARG3` como `LAMINA_ID`:

   ```bash
   curl -i -X POST "http://localhost:8080/api/albumes/$ALBUM_ID/laminas/lote" \
     -H 'Content-Type: application/json' \
     -d '{"laminas":[{"numero":"ARG1","nombre":"Escudo","obtenida":true,"cantidadRepetidas":1},{"numero":"ARG2","nombre":"Portero"}]}'

   curl -i -X POST "http://localhost:8080/api/albumes/$ALBUM_ID/laminas" \
     -H 'Content-Type: application/json' \
     -d '{"numero":"ARG3","nombre":"Balón","rareza":"especial"}'
   ```

4. Actualizar la lámina completa y marcarla como obtenida con dos repetidas extra:

   ```bash
   curl -i -X PUT "http://localhost:8080/api/laminas/$LAMINA_ID" \
     -H 'Content-Type: application/json' \
     -d '{"numero":"ARG3","nombre":"Balón oficial","rareza":"especial","obtenida":false,"cantidadRepetidas":0}'

   curl -i -X PATCH "http://localhost:8080/api/laminas/$LAMINA_ID/coleccion" \
     -H 'Content-Type: application/json' \
     -d '{"obtenida":true,"cantidadRepetidas":2}'
   ```

5. Subir y descargar una imagen de prueba. El servidor detecta el formato por los bytes, no por el nombre del archivo:

   ```bash
   curl -i -X PUT "http://localhost:8080/api/laminas/$LAMINA_ID/imagen" \
     -F 'archivo=@docs/images/imagen_prueba_1.jpg'

   curl -sS "http://localhost:8080/api/laminas/$LAMINA_ID/imagen" --output imagen_descargada.jpg
   ```

6. Consultar el progreso, faltantes, repetidas e historiales:

   ```bash
   curl -i "http://localhost:8080/api/albumes/$ALBUM_ID/progreso"
   curl -i "http://localhost:8080/api/albumes/$ALBUM_ID/laminas/faltantes"
   curl -i "http://localhost:8080/api/albumes/$ALBUM_ID/laminas/repetidas"
   curl -i "http://localhost:8080/api/albumes/$ALBUM_ID/historial"
   curl -i "http://localhost:8080/api/laminas/$LAMINA_ID/historial"
   ```

   El progreso esperado es `registradas: 3`, `obtenidas: 2`, `faltantes: 1`, `sinRegistrar: 0`, `totalRepetidas: 3` y `porcentaje: 66.67`.

7. Limpieza opcional: borrar primero la imagen y la lámina; después borrar el álbum restante y sus láminas. `DELETE` devuelve `204` sin cuerpo.

   ```bash
   curl -i -X DELETE "http://localhost:8080/api/laminas/$LAMINA_ID/imagen"
   curl -i -X DELETE "http://localhost:8080/api/laminas/$LAMINA_ID"
   curl -i -X DELETE "http://localhost:8080/api/albumes/$ALBUM_ID"
   ```

## Colección de Postman

Importa [`postman/albumes.postman_collection.json`](postman/albumes.postman_collection.json). La colección incluye los 20 endpoints y ejemplos JSON. Configura las variables de colección:

- `baseUrl`: `http://localhost:8080` (predeterminado).
- `albumId`: copia el `id` de **Crear álbum**.
- `laminaId`: copia el `id` de **Crear lámina** para `ARG3`.

En **Subir imagen**, selecciona `docs/images/imagen_prueba_1.jpg` (o cualquier JPG/PNG/WEBP válido de hasta 5 MB) en el campo `archivo`. Postman construye el `Content-Type` multipart con su boundary.

## Auditoría

Consulta `GET /api/albumes/{id}/historial` o `GET /api/laminas/{id}/historial`. Cada entrada contiene el número de `revision`, `fecha`, `tipoCambio` (`CREACION`, `MODIFICACION`, `ELIMINACION`) y `datos` de ese momento. Las revisiones salen en orden cronológico. El historial sigue disponible después de eliminar el recurso; solo devuelve `404` si nunca existió/no tiene revisiones. Los bytes de las imágenes no se copian al historial.
