# plan.md: API REST de Álbumes y Láminas

## 0. Reglas para el agente (obligatorias)

1. Trabaja **una fase a la vez**. Al terminar, detente, resume lo hecho y espera mi aprobación.
2. **No ejecutes `git commit` ni `git push`** a menos que yo lo pida explícitamente. Aprobar una fase no autoriza un commit.
3. Al cerrar cada fase, **propón** el mensaje en Conventional Commits en español (`tipo(alcance): descripción`).
4. Una fase termina solo si `./mvnw clean verify` pasa. No borres ni desactives pruebas para lograrlo.
5. No agregues dependencias ni funcionalidades fuera de este plan sin preguntar.
6. Si algo es ambiguo o una versión es incompatible, pregunta antes de decidir.
7. Explica brevemente el porqué de cada decisión técnica importante.
8. Marca las tareas completadas en este archivo (`[x]`).

## 1. Objetivo y alcance

API REST para gestionar álbumes y sus láminas, y seguir el progreso de la colección. Sin frontend: se consume con Postman. Incluye la subida de imágenes de las láminas. Fuera de alcance: autenticación.

## 2. Stack

| Componente | Elección |
|---|---|
| Lenguaje | Java 21 |
| Framework | Spring Boot 4.2.1 |
| Build | Maven (con wrapper) |
| Código repetitivo | Lombok |
| Base de datos | MySQL 8.4 en Docker (Docker Compose) |
| Persistencia | Spring Data JPA / Hibernate |
| Migraciones | Flyway |
| Auditoría | JPA Auditing + Hibernate Envers |
| Pruebas | JUnit 5, Mockito, MockMvc, Testcontainers |

### Docker

- MySQL corre **solo en Docker**; no se instala en el equipo. La API se ejecuta localmente con Maven.
- `docker compose up -d` levanta la base de datos.
- El volumen conserva los datos y las imágenes. `docker compose down -v` los **borra**.

### Maven Wrapper en Windows/Git Bash

- Si `./mvnw` termina con `HOME: unbound variable`, Git Bash no tiene `HOME` definida. Antes de ejecutar Maven, define `HOME` solo en esa terminal: `export HOME="$(cygpath -u "$USERPROFILE")"`.
- Para un solo comando: `HOME="$(cygpath -u "$USERPROFILE")" ./mvnw clean verify`. No la fijes globalmente en Windows.

### Dependencias (sin fijar versiones: las gestiona Spring Boot)

- `spring-boot-starter-webmvc`
- `spring-boot-starter-data-jpa`
- `spring-boot-starter-validation`
- `spring-boot-starter-flyway` y `org.flywaydb:flyway-mysql`
- `org.hibernate.orm:hibernate-envers`
- `com.mysql:mysql-connector-j` (runtime)
- `org.projectlombok:lombok` (opcional; declarar también en `annotationProcessorPaths` y excluir del jar final)
- Test: `spring-boot-starter-webmvc-test`, `spring-boot-starter-data-jpa-test`, `spring-boot-testcontainers`, `org.testcontainers:testcontainers-junit-jupiter`, `org.testcontainers:testcontainers-mysql`

### Cuidado: no usar código de Spring Boot 3

- Usar `@MockitoBean`, no `@MockBean`.
- `@WebMvcTest` se importa desde `org.springframework.boot.webmvc.test.autoconfigure`.
- Jackson 3 usa el paquete `tools.jackson` (las anotaciones siguen en `com.fasterxml.jackson.annotation`).
- No usar `RestTemplate` ni `TestRestTemplate`.
- Testcontainers 2: clase `org.testcontainers.mysql.MySQLContainer`.

## 3. Arquitectura

```
src/main/java/com/ipss/examen/
├── config/          # Auditoría
├── controller/
├── dto/request/
├── dto/response/
├── exception/
├── mapper/          # Entidad <-> DTO
├── model/
├── repository/
└── service/         # Interfaces
    └── impl/        # Implementaciones
```

- El controller solo recibe, valida y delega.
- La lógica de negocio vive en `service/impl`, con `@Transactional`.
- Nunca se exponen entidades: siempre DTOs (`record`).
- Inyección por constructor con `@RequiredArgsConstructor` y campos `final`.

### Uso de Lombok

- Entidades: `@Getter`, `@Setter` y `@NoArgsConstructor(access = AccessLevel.PROTECTED)`; `@Builder` sobre un constructor propio si hace falta.
- **No usar `@Data`, `@EqualsAndHashCode` ni `@ToString` en entidades**: pueden cargar relaciones LAZY o los bytes de la imagen, provocar recursión y romper colecciones cuando se asigna el id.
- Services y controllers: `@RequiredArgsConstructor`; `@Slf4j` para logs.
- DTOs: siguen siendo `record`, que ya generan constructor y accesores.

## 4. Modelo de datos

### Album (`albumes`)

| Campo | Tipo | Reglas |
|---|---|---|
| id | Long | autogenerado |
| nombre | String(150) | obligatorio |
| editorial | String(100) | opcional |
| totalLaminas | Integer | obligatorio, mínimo 1 |
| anioLanzamiento | Integer | opcional, entre 1900 y el año actual + 1 |
| categoria | String(80) | opcional |
| createdAt / updatedAt | Instant | automáticos |

### Lamina (`laminas`)

| Campo | Tipo | Reglas |
|---|---|---|
| id | Long | autogenerado |
| album | ManyToOne LAZY (`album_id`) | obligatorio |
| numero | String(20) | obligatorio, único dentro del álbum |
| nombre | String(150) | obligatorio |
| rareza | String(50) | opcional |
| obtenida | boolean | por defecto `false` |
| cantidadRepetidas | int | por defecto 0, mínimo 0 |
| createdAt / updatedAt | Instant | automáticos |

Restricción en BD: `UNIQUE (album_id, numero)`.

### LaminaImagen (`lamina_imagenes`)

La imagen es opcional y se **sube como archivo**. Sus bytes se guardan en MySQL, en una tabla aparte para que los listados no carguen los archivos.

| Campo | Tipo | Reglas |
|---|---|---|
| id | Long | autogenerado |
| lamina | referencia LAZY (`lamina_id`) | obligatorio, único |
| nombreArchivo | String(255) | obligatorio |
| contentType | String(50) | `image/jpeg`, `image/png` o `image/webp` |
| tamanoBytes | long | máximo 5 MB |
| datos | `byte[]` (MEDIUMBLOB) | obligatorio, `@NotAudited` |
| createdAt / updatedAt | Instant | automáticos |

La auditoría registra quién cambió y cuándo (metadatos), sin duplicar los bytes en `lamina_imagenes_aud`.

## 5. Reglas de negocio

1. No puede haber dos láminas con el mismo `numero` en un álbum, sin distinguir mayúsculas (409).
2. No se pueden registrar más láminas que `totalLaminas` (409).
3. No se puede bajar `totalLaminas` por debajo de las láminas ya registradas (409).
4. Si `obtenida = false`, `cantidadRepetidas` debe ser 0 (400).
5. `cantidadRepetidas` cuenta las copias **extra**, sin incluir la que está en el álbum.
6. La carga masiva es **todo o nada**: si una lámina falla, no se guarda ninguna.
7. Eliminar un álbum elimina sus láminas.
8. La lámina no se puede mover a otro álbum al actualizarla.
9. Cada lámina tiene como máximo una imagen; subir otra la reemplaza.
10. Solo JPG, PNG o WEBP (415), verificando el contenido real del archivo y no solo su extensión. Máximo 5 MB (413). Archivo vacío (400).
11. Eliminar una lámina o un álbum elimina sus imágenes, mediante JPA.

### Progreso

- `registradas`: láminas creadas en la API.
- `obtenidas`: láminas con `obtenida = true`.
- `faltantes`: `totalLaminas - obtenidas`.
- `sinRegistrar`: `totalLaminas - registradas`.
- `totalRepetidas`: suma de `cantidadRepetidas`.
- `porcentaje`: `obtenidas * 100 / totalLaminas`, con 2 decimales.

El endpoint de faltantes solo lista láminas **registradas** con `obtenida = false`. Las no registradas no se pueden listar porque sus códigos se desconocen.

## 6. Endpoints

| Método | Ruta | Descripción | Éxito |
|---|---|---|---|
| POST | `/api/albumes` | Crear álbum | 201 |
| GET | `/api/albumes` | Listar álbumes | 200 |
| GET | `/api/albumes/{id}` | Obtener álbum | 200 |
| PUT | `/api/albumes/{id}` | Actualizar álbum | 200 |
| DELETE | `/api/albumes/{id}` | Eliminar álbum | 204 |
| GET | `/api/albumes/{id}/progreso` | Progreso de la colección | 200 |
| GET | `/api/albumes/{id}/historial` | Historial de cambios | 200 |
| POST | `/api/albumes/{albumId}/laminas` | Crear una lámina | 201 |
| POST | `/api/albumes/{albumId}/laminas/lote` | Crear varias láminas | 201 |
| GET | `/api/albumes/{albumId}/laminas` | Listar láminas del álbum | 200 |
| GET | `/api/albumes/{albumId}/laminas/faltantes` | Listar faltantes | 200 |
| GET | `/api/albumes/{albumId}/laminas/repetidas` | Listar repetidas y su cantidad | 200 |
| GET | `/api/laminas/{id}` | Obtener lámina | 200 |
| PUT | `/api/laminas/{id}` | Actualizar lámina | 200 |
| PATCH | `/api/laminas/{id}/coleccion` | Cambiar `obtenida` y repetidas | 200 |
| DELETE | `/api/laminas/{id}` | Eliminar lámina | 204 |
| GET | `/api/laminas/{id}/historial` | Historial de cambios | 200 |
| PUT | `/api/laminas/{id}/imagen` | Subir o reemplazar imagen | 200 |
| GET | `/api/laminas/{id}/imagen` | Ver o descargar imagen | 200 |
| DELETE | `/api/laminas/{id}/imagen` | Eliminar imagen | 204 |

### Subida de imagen (Postman)

`PUT /api/laminas/{id}/imagen` → Body → `form-data` → key `archivo`, tipo **File**.

Las respuestas de lámina incluyen `tieneImagen`. La carga masiva recibe solo datos; las imágenes se suben después, una por lámina.

### Ejemplo de carga masiva

```json
{
  "laminas": [
    { "numero": "ARG1", "nombre": "Escudo", "rareza": "brillante", "obtenida": true, "cantidadRepetidas": 2 },
    { "numero": "ARG2", "nombre": "Portero" }
  ]
}
```

### Formato único de error

```json
{
  "timestamp": "2026-12-20T15:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "mensaje": "Error de validación",
  "path": "/api/albumes",
  "errores": { "nombre": "El nombre es obligatorio" }
}
```

## 7. Fases

### Fase 1: Base del proyecto
- [x] Crear el proyecto Maven con las dependencias de la sección 2.
- [x] Configurar el procesador de anotaciones de Lombok y habilitarlo en el IDE.
- [x] `docker-compose.yml` con MySQL 8.4, volumen y healthcheck.
- [x] `application.properties` con credenciales por variables de entorno.
- [x] Importar `.env` con `spring.config.import=optional:file:.env[.properties]`.
- [x] `ddl-auto=validate` y `open-in-view=false`.
- [x] `.gitignore` (incluye `.env`) y `.env.example`.
- [x] Configurar Testcontainers y una prueba de carga de contexto.

**Listo cuando:** la aplicación levanta conectada a MySQL y la prueba pasa.
**Commit sugerido:** `chore: configurar proyecto base con spring boot y mysql`

### Fase 2: Modelo, migraciones y auditoría
- [x] Entidades `Album` y `Lamina`, y sus repositorios.
- [x] Clase base `@MappedSuperclass` con `createdAt` y `updatedAt`, anotada con `@Audited`.
- [x] `@EnableJpaAuditing` en una clase de `config` (no en la clase principal, para no romper `@WebMvcTest`).
- [x] `@Audited` en ambas entidades.
- [x] Entidad de revisión propia (`revisiones`) con id `IDENTITY` y marca de tiempo.
- [x] `V1__crear_tablas.sql`: `albumes`, `laminas`, `revisiones`, `albumes_aud` y `laminas_aud`.
- [x] En las tablas `_aud`: clave `(id, rev)`, `rev` BIGINT y `revtype` TINYINT.
- [x] Propiedades Envers: `store_data_at_delete=true` y `revision_on_collection_change=false`.
- [x] Borrar láminas mediante JPA (cascade y `orphanRemoval`). No usar `ON DELETE CASCADE` ni borrados masivos por JPQL, porque Envers no los registra.

**Pruebas:** fechas automáticas, restricción única y creación de revisiones al insertar, modificar y borrar.
**Commit sugerido:** `feat(modelo): agregar entidades, migraciones y auditoría`

### Fase 3: DTOs y manejo de excepciones
- [x] Records de request y response, con Bean Validation y mensajes en español.
- [x] `@AssertTrue` para la regla 4.
- [x] `RecursoNoEncontradoException` y `ReglaNegocioException`.
- [x] `GlobalExceptionHandler` (`@RestControllerAdvice`) que extienda `ResponseEntityExceptionHandler`.
- [x] Cubrir: validación y JSON mal formado (400), no encontrado (404), conflicto y `DataIntegrityViolationException` (409), error inesperado (500, sin stacktrace).

**Commit sugerido:** `feat(errores): agregar dtos, validaciones y manejo de excepciones`

### Fase 4: CRUD de álbumes
- [x] Mapper, interfaz, implementación y controller.
- [x] Regla 7.

**Pruebas:** cada endpoint en éxito, 400 y 404.
**Commit sugerido:** `feat(album): implementar crud de álbumes`

### Fase 5: CRUD de láminas
- [x] Crear, listar, obtener, actualizar, eliminar y `PATCH` de colección.
- [x] Reglas 1 a 5 y 8. Bloquear el álbum al agregar láminas para respetar el total ante peticiones simultáneas.

**Pruebas:** cada endpoint y cada regla, incluidos los casos límite (álbum lleno, número repetido).
**Commit sugerido:** `feat(lamina): implementar crud de láminas`

### Fase 6: Imágenes de láminas
- [x] `V2__crear_imagenes.sql`: `lamina_imagenes` y `lamina_imagenes_aud` (sin la columna `datos`).
- [x] Entidad, repositorio, service, implementación y endpoints `multipart/form-data`.
- [x] `spring.servlet.multipart.max-file-size=5MB`, `max-request-size=6MB` y `server.tomcat.max-swallow-size=10MB` (para que Postman reciba el 413 y no un corte de conexión).
- [x] Manejar 413 y 415 en el `GlobalExceptionHandler`.
- [x] `GET` devuelve los bytes con su `Content-Type`; 404 si no hay imagen.
- [x] `tieneImagen` se calcula sin cargar los bytes.
- [x] Reglas 9 a 11. Borrar las imágenes antes que sus láminas.

**Pruebas:** subir, reemplazar, descargar (mismos bytes), eliminar, formato inválido, archivo falso renombrado, exceso de tamaño y borrado en cascada de lámina y álbum.
**Commit sugerido:** `feat(imagen): agregar subida de imágenes de láminas`

### Fase 7: Carga masiva
- [x] `LoteLaminasRequest` con `@NotEmpty`, máximo 1000 y `List<@NotNull @Valid LaminaRequest>`.
- [x] Validar duplicados dentro del lote y contra la BD.
- [x] Validar que el lote no supere el total del álbum.

**Pruebas:** lote válido, lote vacío, duplicados, exceso y rollback completo.
**Commit sugerido:** `feat(lamina): agregar carga masiva de láminas`

### Fase 8: Faltantes, repetidas y progreso
- [x] Endpoints de faltantes, repetidas y progreso.
- [x] Repetidas devuelve la cantidad por lámina y el total.

**Pruebas:** álbum vacío (0 %), parcial y completo (100 %); cálculo de cada contador.
**Commit sugerido:** `feat(coleccion): agregar faltantes, repetidas y progreso`

### Fase 9: Historial de auditoría
- [ ] Endpoints de historial usando `AuditReader`, desde la capa service.
- [ ] Cada entrada muestra: revisión, fecha, tipo de cambio y datos en ese momento.
- [ ] Debe funcionar aunque el registro haya sido eliminado; 404 solo si nunca existió.

**Pruebas:** crear, actualizar y borrar, y verificar las 3 revisiones.
**Commit sugerido:** `feat(auditoria): exponer historial de cambios`

### Fase 10: Verificación final
- [ ] Prueba de integración del flujo completo: crear álbum → cargar lote → subir imagen → marcar obtenidas → consultar progreso → eliminar.
- [ ] Revisar que los 20 endpoints tengan prueba de éxito y de error cuando aplique.
- [ ] Mostrar una tabla endpoint → pruebas.

**Commit sugerido:** `test: completar pruebas de integración`

### Fase 11: Documentación
- [ ] `README.md` con:
  - Requisitos, variables de entorno y cómo levantar MySQL y la API.
  - Cómo ejecutar las pruebas (requiere Docker).
  - Tabla de todos los métodos.
  - Por cada endpoint: URL, parámetros, headers, request, response, códigos y errores.
  - Reglas de negocio y datos de ejemplo en orden de ejecución.
  - Cómo consultar la auditoría.
- [ ] Colección en `postman/albumes.postman_collection.json` con variables `baseUrl`, `albumId` y `laminaId`, incluida la petición `form-data` para imágenes.
- [ ] Verificar los ejemplos contra la API en ejecución.

**Commit sugerido:** `docs: documentar api y agregar colección de postman`

## 8. Estrategia de pruebas

| Nivel | Herramienta | Qué valida |
|---|---|---|
| Unitarias | JUnit 5 + Mockito | Reglas de negocio en `service/impl` |
| Web | `@WebMvcTest` + MockMvc | Rutas, validaciones y códigos HTTP |
| Integración | `@SpringBootTest` + Testcontainers | Flujo real con MySQL, restricciones y auditoría |

Todas las clases de prueba terminan en `Test` para que Maven las ejecute.
