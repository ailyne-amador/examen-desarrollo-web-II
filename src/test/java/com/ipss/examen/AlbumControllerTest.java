package com.ipss.examen;

import static org.hamcrest.Matchers.hasItem;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
class AlbumControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AlbumRepository albumes;

    @Autowired
    private LaminaRepository laminas;

    @Test
    void createsAlbum() throws Exception {
        mockMvc.perform(post("/api/albumes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Colección","editorial":"Panini","totalLaminas":10,
                                 "anioLanzamiento":2024,"categoria":"Fútbol"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nombre").value("Colección"))
                .andExpect(jsonPath("$.editorial").value("Panini"))
                .andExpect(jsonPath("$.totalLaminas").value(10))
                .andExpect(jsonPath("$.anioLanzamiento").value(2024))
                .andExpect(jsonPath("$.categoria").value("Fútbol"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.updatedAt").isNotEmpty());
    }

    @Test
    void rejectsInvalidAlbum() throws Exception {
        mockMvc.perform(post("/api/albumes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":" ","totalLaminas":0}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.nombre").value("El nombre es obligatorio"))
                .andExpect(jsonPath("$.errores.totalLaminas")
                        .value("El total de láminas debe ser al menos 1"));
    }

    @Test
    void listsAlbums() throws Exception {
        crearAlbum("Álbum visible");

        mockMvc.perform(get("/api/albumes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nombre", hasItem("Álbum visible")));
    }

    @Test
    void getsAlbum() throws Exception {
        Album album = crearAlbum("Álbum buscado");

        mockMvc.perform(get("/api/albumes/{id}", album.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(album.getId()))
                .andExpect(jsonPath("$.nombre").value("Álbum buscado"));
    }

    @Test
    void returnsNotFoundForMissingAlbum() throws Exception {
        mockMvc.perform(get("/api/albumes/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("El álbum con id 999999 no existe"))
                .andExpect(jsonPath("$.path").value("/api/albumes/999999"));
        mockMvc.perform(get("/api/albumes/999999/progreso"))
                .andExpect(status().isNotFound());
    }

    @Test
    void updatesAlbum() throws Exception {
        Album album = crearAlbum("Antes");

        mockMvc.perform(put("/api/albumes/{id}", album.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Después","editorial":"Editorial","totalLaminas":12,
                                 "anioLanzamiento":2025,"categoria":"Deportes"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(album.getId()))
                .andExpect(jsonPath("$.nombre").value("Después"))
                .andExpect(jsonPath("$.totalLaminas").value(12));
    }

    @Test
    void rejectsInvalidAlbumUpdate() throws Exception {
        Album album = crearAlbum("Sin cambios");

        mockMvc.perform(put("/api/albumes/{id}", album.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"","totalLaminas":0}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void returnsNotFoundWhenUpdatingMissingAlbum() throws Exception {
        mockMvc.perform(put("/api/albumes/999999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Nuevo","totalLaminas":5}
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsLoweringTotalBelowRegisteredLaminas() throws Exception {
        Album album = albumes.saveAndFlush(Album.builder()
                .nombre("Álbum con láminas")
                .totalLaminas(3)
                .build());
        laminas.saveAndFlush(Lamina.builder().album(album).numero("ARG1").nombre("Escudo").build());
        laminas.saveAndFlush(Lamina.builder().album(album).numero("ARG2").nombre("Portero").build());

        mockMvc.perform(put("/api/albumes/{id}", album.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Álbum con láminas","totalLaminas":1}
                                """))
                .andExpect(status().isConflict());

        assertTrue(albumes.findById(album.getId()).orElseThrow().getTotalLaminas() == 3);
    }

    @Test
    void deletesAlbumAndItsLaminas() throws Exception {
        Album album = crearAlbum("Álbum para eliminar");
        Lamina lamina = laminas.saveAndFlush(Lamina.builder()
                .album(album)
                .numero("ARG1")
                .nombre("Escudo")
                .build());

        mockMvc.perform(delete("/api/albumes/{id}", album.getId()))
                .andExpect(status().isNoContent());

        assertTrue(albumes.findById(album.getId()).isEmpty());
        assertTrue(laminas.findById(lamina.getId()).isEmpty());
    }

    @Test
    void returnsNotFoundWhenDeletingMissingAlbum() throws Exception {
        mockMvc.perform(delete("/api/albumes/999999"))
                .andExpect(status().isNotFound());
    }

    private Album crearAlbum(String nombre) {
        return albumes.saveAndFlush(Album.builder()
                .nombre(nombre)
                .totalLaminas(10)
                .build());
    }
}
