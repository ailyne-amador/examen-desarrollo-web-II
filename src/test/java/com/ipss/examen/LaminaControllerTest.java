package com.ipss.examen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.StringJoiner;

import com.ipss.examen.model.Album;
import com.ipss.examen.model.Lamina;
import com.ipss.examen.repository.AlbumRepository;
import com.ipss.examen.repository.LaminaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class LaminaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AlbumRepository albumes;

    @Autowired
    private LaminaRepository laminas;

    @Test
    void createsAndListsLaminas() throws Exception {
        Album album = crearAlbum("Crear y listar", 5);

        mockMvc.perform(post("/api/albumes/{albumId}/laminas", album.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"numero":"ARG1","nombre":"Escudo","rareza":"brillante",
                                 "obtenida":true,"cantidadRepetidas":2}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.albumId").value(album.getId()))
                .andExpect(jsonPath("$.numero").value("ARG1"))
                .andExpect(jsonPath("$.cantidadRepetidas").value(2));

        mockMvc.perform(get("/api/albumes/{albumId}/laminas", album.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].numero").value("ARG1"))
                .andExpect(jsonPath("$[0].cantidadRepetidas").value(2));
    }

    @Test
    void getsLaminaById() throws Exception {
        Album album = crearAlbum("Obtener lámina", 5);
        Lamina lamina = crearLamina(album, "ARG1", "Escudo");

        mockMvc.perform(get("/api/laminas/{id}", lamina.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(lamina.getId()))
                .andExpect(jsonPath("$.albumId").value(album.getId()))
                .andExpect(jsonPath("$.nombre").value("Escudo"));
    }

    @Test
    void updatesLaminaWithoutChangingItsAlbum() throws Exception {
        Album album = crearAlbum("Álbum original", 5);
        crearAlbum("Otro álbum", 5);
        Lamina lamina = crearLamina(album, "ARG1", "Escudo");

        mockMvc.perform(put("/api/laminas/{id}", lamina.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"numero":"ARG2","nombre":"Escudo actualizado","rareza":"especial",
                                 "obtenida":true,"cantidadRepetidas":1}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numero").value("ARG2"))
                .andExpect(jsonPath("$.nombre").value("Escudo actualizado"))
                .andExpect(jsonPath("$.albumId").value(album.getId()));
    }

    @Test
    void rejectsDuplicateNumbersOnCreateAndUpdate() throws Exception {
        Album album = crearAlbum("Números únicos", 5);
        assertEquals(201, crearLaminaPorApi(album.getId(), "ARG1"));
        assertEquals(409, crearLaminaPorApi(album.getId(), "arg1"));
        assertEquals(201, crearLaminaPorApi(album.getId(), "ARG2"));

        Lamina primera = laminas.findAllByAlbum_Id(album.getId()).stream()
                .filter(lamina -> lamina.getNumero().equals("ARG1"))
                .findFirst()
                .orElseThrow();
        mockMvc.perform(put("/api/laminas/{id}", primera.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"numero":"ARG2","nombre":"Duplicada","obtenida":false,
                                 "cantidadRepetidas":0}
                                """))
                .andExpect(status().isConflict());

        Album otroAlbum = crearAlbum("Otro álbum con los mismos códigos", 5);
        assertEquals(201, crearLaminaPorApi(otroAlbum.getId(), "ARG1"));
    }

    @Test
    void rejectsInvalidLaminaUpdate() throws Exception {
        Album album = crearAlbum("Actualización inválida", 5);
        Lamina lamina = crearLamina(album, "ARG1", "Escudo");

        mockMvc.perform(put("/api/laminas/{id}", lamina.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"numero":"ARG1","nombre":" "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.nombre").value("El nombre es obligatorio"));
    }

    @Test
    void rejectsCreatingLaminaWhenAlbumIsFull() throws Exception {
        Album album = crearAlbum("Álbum lleno", 1);

        assertEquals(201, crearLaminaPorApi(album.getId(), "ARG1"));
        assertEquals(409, crearLaminaPorApi(album.getId(), "ARG2"));
    }

    @Test
    void rejectsInvalidCollectionState() throws Exception {
        Album album = crearAlbum("Colección inválida", 5);

        mockMvc.perform(post("/api/albumes/{albumId}/laminas", album.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"numero":"ARG1","nombre":"Escudo","obtenida":false,
                                 "cantidadRepetidas":1}
                                """))
                .andExpect(status().isBadRequest());
        assertEquals(0, laminas.countByAlbum_Id(album.getId()));

        Lamina lamina = crearLamina(album, "ARG2", "Portero");
        mockMvc.perform(patch("/api/laminas/{id}/coleccion", lamina.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"obtenida":false,"cantidadRepetidas":1}
                                """))
                .andExpect(status().isBadRequest());
        mockMvc.perform(patch("/api/laminas/{id}/coleccion", lamina.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"obtenida":true,"cantidadRepetidas":-1}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void patchesCollectionStateAndExtraCopies() throws Exception {
        Album album = crearAlbum("Cambiar colección", 5);
        Lamina lamina = crearLamina(album, "ARG1", "Escudo");

        mockMvc.perform(patch("/api/laminas/{id}/coleccion", lamina.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"obtenida":true,"cantidadRepetidas":2}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.obtenida").value(true))
                .andExpect(jsonPath("$.cantidadRepetidas").value(2));

        mockMvc.perform(patch("/api/laminas/{id}/coleccion", lamina.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"obtenida":false,"cantidadRepetidas":0}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.obtenida").value(false))
                .andExpect(jsonPath("$.cantidadRepetidas").value(0));
    }

    @Test
    void deletesLamina() throws Exception {
        Album album = crearAlbum("Eliminar lámina", 5);
        Lamina lamina = crearLamina(album, "ARG1", "Escudo");

        mockMvc.perform(delete("/api/laminas/{id}", lamina.getId()))
                .andExpect(status().isNoContent());

        assertTrue(laminas.findById(lamina.getId()).isEmpty());
    }

    @Test
    void returnsNotFoundForMissingAlbumAndLamina() throws Exception {
        Long idInexistente = 999999L;
        assertEquals(404, crearLaminaPorApi(idInexistente, "ARG1"));

        mockMvc.perform(post("/api/albumes/{albumId}/laminas/lote", idInexistente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"laminas":[{"numero":"ARG1","nombre":"Escudo"}]}
                                """))
                .andExpect(status().isNotFound());


        mockMvc.perform(get("/api/albumes/{albumId}/laminas", idInexistente))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/albumes/{albumId}/laminas/faltantes", idInexistente))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/albumes/{albumId}/laminas/repetidas", idInexistente))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/laminas/{id}", idInexistente))
                .andExpect(status().isNotFound());
        mockMvc.perform(put("/api/laminas/{id}", idInexistente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"numero":"ARG1","nombre":"Escudo","obtenida":false,
                                 "cantidadRepetidas":0}
                                """))
                .andExpect(status().isNotFound());
        mockMvc.perform(patch("/api/laminas/{id}/coleccion", idInexistente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"obtenida":false,"cantidadRepetidas":0}
                                """))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/laminas/{id}", idInexistente))
                .andExpect(status().isNotFound());
    }

    @Test
    void concurrentCreatesRespectAlbumCapacity() throws Exception {
        Album album = crearAlbum("Capacidad concurrente", 1);
        CountDownLatch preparados = new CountDownLatch(2);
        CountDownLatch inicio = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<Integer> primera = executor.submit(() -> {
                preparados.countDown();
                if (!inicio.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("No se inició la petición concurrente");
                }
                return crearLaminaPorApi(album.getId(), "ARG1");
            });
            Future<Integer> segunda = executor.submit(() -> {
                preparados.countDown();
                if (!inicio.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("No se inició la petición concurrente");
                }
                return crearLaminaPorApi(album.getId(), "ARG2");
            });

            assertTrue(preparados.await(10, TimeUnit.SECONDS));
            inicio.countDown();
            int primerEstado = primera.get(30, TimeUnit.SECONDS);
            int segundoEstado = segunda.get(30, TimeUnit.SECONDS);
            assertTrue((primerEstado == 201 && segundoEstado == 409)
                    || (primerEstado == 409 && segundoEstado == 201));
        } finally {
            inicio.countDown();
            executor.shutdownNow();
        }

        assertEquals(1, laminas.countByAlbum_Id(album.getId()));
    }

    @Test
    void createsLaminasInBatch() throws Exception {
        Album album = crearAlbum("Carga masiva válida", 2);

        mockMvc.perform(post("/api/albumes/{albumId}/laminas/lote", album.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"laminas":[
                                  {"numero":"ARG1","nombre":"Escudo"},
                                  {"numero":"ARG2","nombre":"Portero","obtenida":true,
                                   "cantidadRepetidas":1}
                                ]}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].numero").value("ARG1"))
                .andExpect(jsonPath("$[0].obtenida").value(false))
                .andExpect(jsonPath("$[0].cantidadRepetidas").value(0))
                .andExpect(jsonPath("$[1].numero").value("ARG2"));

        assertEquals(2, laminas.countByAlbum_Id(album.getId()));
    }

    @Test
    void rejectsEmptyBatchesNullItemsAndInvalidLaminas() throws Exception {
        Album album = crearAlbum("Lote inválido", 5);

        mockMvc.perform(post("/api/albumes/{albumId}/laminas/lote", album.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"laminas\":[]}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/albumes/{albumId}/laminas/lote", album.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"laminas\":[null]}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/albumes/{albumId}/laminas/lote", album.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"laminas":[{"numero":"ARG1","nombre":""}]}
                                """))
                .andExpect(status().isBadRequest());

        assertEquals(0, laminas.countByAlbum_Id(album.getId()));
    }

    @Test
    void rejectsBatchesLargerThan1000Laminas() throws Exception {
        Album album = crearAlbum("Lote sobre el límite", 1001);
        StringJoiner request = new StringJoiner(",", "{\"laminas\":[", "]}");
        for (int numero = 0; numero < 1001; numero++) {
            request.add("{\"numero\":\"ARG" + numero + "\",\"nombre\":\"Lámina\"}");
        }

        mockMvc.perform(post("/api/albumes/{albumId}/laminas/lote", album.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request.toString()))
                .andExpect(status().isBadRequest());
        assertEquals(0, laminas.countByAlbum_Id(album.getId()));
    }

    @Test
    void rejectsDuplicateNumbersWithinBatch() throws Exception {
        Album album = crearAlbum("Duplicados en lote", 5);

        mockMvc.perform(post("/api/albumes/{albumId}/laminas/lote", album.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"laminas":[
                                  {"numero":"ARG1","nombre":"Escudo"},
                                  {"numero":"arg1","nombre":"Escudo duplicado"}
                                ]}
                                """))
                .andExpect(status().isConflict());

        assertEquals(0, laminas.countByAlbum_Id(album.getId()));
    }

    @Test
    void rejectsExistingNumbersWithoutPersistingAnyPartOfBatch() throws Exception {
        Album album = crearAlbum("Duplicados existentes", 5);
        crearLamina(album, "ARG1", "Escudo existente");

        mockMvc.perform(post("/api/albumes/{albumId}/laminas/lote", album.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"laminas":[
                                  {"numero":"ARG2","nombre":"Nueva"},
                                  {"numero":"arg1","nombre":"Duplicada"}
                                ]}
                                """))
                .andExpect(status().isConflict());

        assertEquals(1, laminas.countByAlbum_Id(album.getId()));
    }

    @Test
    void rejectsBatchThatExceedsAlbumCapacityWithoutPartialCreation() throws Exception {
        Album album = crearAlbum("Capacidad del lote", 2);
        crearLamina(album, "ARG0", "Existente");

        mockMvc.perform(post("/api/albumes/{albumId}/laminas/lote", album.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"laminas":[
                                  {"numero":"ARG1","nombre":"Nueva 1"},
                                  {"numero":"ARG2","nombre":"Nueva 2"}
                                ]}
                                """))
                .andExpect(status().isConflict());

        assertEquals(1, laminas.countByAlbum_Id(album.getId()));
    }

    @Test
    void listsMissingAndRepeatedLaminas() throws Exception {
        Album album = crearAlbum("Faltantes y repetidas", 4);
        crearLamina(album, "ARG1", "No obtenida");
        laminas.saveAndFlush(Lamina.builder()
                .album(album)
                .numero("ARG2")
                .nombre("Con repetidas")
                .obtenida(true)
                .cantidadRepetidas(2)
                .build());
        laminas.saveAndFlush(Lamina.builder()
                .album(album)
                .numero("ARG3")
                .nombre("Obtenida sin repetidas")
                .obtenida(true)
                .build());

        mockMvc.perform(get("/api/albumes/{albumId}/laminas/faltantes", album.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].numero").value("ARG1"))
                .andExpect(jsonPath("$[0].obtenida").value(false));
        mockMvc.perform(get("/api/albumes/{albumId}/laminas/repetidas", album.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.laminas.length()").value(1))
                .andExpect(jsonPath("$.laminas[0].numero").value("ARG2"))
                .andExpect(jsonPath("$.laminas[0].cantidadRepetidas").value(2))
                .andExpect(jsonPath("$.totalRepetidas").value(2));
    }

    @Test
    void reportsProgressForEmptyPartialAndCompleteAlbums() throws Exception {
        Album vacio = crearAlbum("Progreso vacío", 4);
        mockMvc.perform(get("/api/albumes/{id}/progreso", vacio.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.registradas").value(0))
                .andExpect(jsonPath("$.obtenidas").value(0))
                .andExpect(jsonPath("$.faltantes").value(4))
                .andExpect(jsonPath("$.sinRegistrar").value(4))
                .andExpect(jsonPath("$.totalRepetidas").value(0))
                .andExpect(jsonPath("$.porcentaje").value(0));

        Album parcial = crearAlbum("Progreso parcial", 3);
        laminas.saveAndFlush(Lamina.builder()
                .album(parcial)
                .numero("PAR1")
                .nombre("Obtenida")
                .obtenida(true)
                .cantidadRepetidas(2)
                .build());
        crearLamina(parcial, "PAR2", "Faltante");
        mockMvc.perform(get("/api/albumes/{id}/progreso", parcial.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.registradas").value(2))
                .andExpect(jsonPath("$.obtenidas").value(1))
                .andExpect(jsonPath("$.faltantes").value(2))
                .andExpect(jsonPath("$.sinRegistrar").value(1))
                .andExpect(jsonPath("$.totalRepetidas").value(2))
                .andExpect(jsonPath("$.porcentaje").value(33.33));

        Album completo = crearAlbum("Progreso completo", 2);
        laminas.saveAndFlush(Lamina.builder()
                .album(completo)
                .numero("COM1")
                .nombre("Obtenida con repetidas")
                .obtenida(true)
                .cantidadRepetidas(1)
                .build());
        laminas.saveAndFlush(Lamina.builder()
                .album(completo)
                .numero("COM2")
                .nombre("Obtenida sin repetidas")
                .obtenida(true)
                .build());
        mockMvc.perform(get("/api/albumes/{id}/progreso", completo.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.registradas").value(2))
                .andExpect(jsonPath("$.obtenidas").value(2))
                .andExpect(jsonPath("$.faltantes").value(0))
                .andExpect(jsonPath("$.sinRegistrar").value(0))
                .andExpect(jsonPath("$.totalRepetidas").value(1))
                .andExpect(jsonPath("$.porcentaje").value(100));
    }

    private Album crearAlbum(String nombre, int totalLaminas) {
        return albumes.saveAndFlush(Album.builder()
                .nombre(nombre)
                .totalLaminas(totalLaminas)
                .build());
    }

    private Lamina crearLamina(Album album, String numero, String nombre) {
        return laminas.saveAndFlush(Lamina.builder()
                .album(album)
                .numero(numero)
                .nombre(nombre)
                .build());
    }

    private int crearLaminaPorApi(Long albumId, String numero) throws Exception {
        return mockMvc.perform(post("/api/albumes/{albumId}/laminas", albumId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"numero":"%s","nombre":"Lámina","obtenida":false,
                                 "cantidadRepetidas":0}
                                """.formatted(numero)))
                .andReturn()
                .getResponse()
                .getStatus();
    }
}
