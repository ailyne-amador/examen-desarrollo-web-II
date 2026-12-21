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

        mockMvc.perform(get("/api/albumes/{albumId}/laminas", idInexistente))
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
