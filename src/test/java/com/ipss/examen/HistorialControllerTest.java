package com.ipss.examen;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
class HistorialControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AlbumRepository albumes;

    @Autowired
    private LaminaRepository laminas;

    @Test
    void returnsAlbumHistoryIncludingDeletionAndNotFoundOnlyForUnknownIds() throws Exception {
        Album album = albumes.saveAndFlush(Album.builder()
                .nombre("Álbum inicial")
                .totalLaminas(5)
                .build());

        mockMvc.perform(put("/api/albumes/{id}", album.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Álbum actualizado","totalLaminas":5}
                                """))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/albumes/{id}", album.getId()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/albumes/{id}/historial", album.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].revision").isNumber())
                .andExpect(jsonPath("$[0].fecha").isNotEmpty())
                .andExpect(jsonPath("$[0].tipoCambio").value("CREACION"))
                .andExpect(jsonPath("$[0].datos.nombre").value("Álbum inicial"))
                .andExpect(jsonPath("$[1].tipoCambio").value("MODIFICACION"))
                .andExpect(jsonPath("$[1].datos.nombre").value("Álbum actualizado"))
                .andExpect(jsonPath("$[2].tipoCambio").value("ELIMINACION"))
                .andExpect(jsonPath("$[2].datos.nombre").value("Álbum actualizado"));

        mockMvc.perform(get("/api/albumes/{id}/historial", Long.MAX_VALUE))
                .andExpect(status().isNotFound());
    }

    @Test
    void returnsLaminaHistoryIncludingDeletionAndNotFoundOnlyForUnknownIds() throws Exception {
        Album album = albumes.saveAndFlush(Album.builder()
                .nombre("Álbum de lámina")
                .totalLaminas(5)
                .build());
        Lamina lamina = laminas.saveAndFlush(Lamina.builder()
                .album(album)
                .numero("ARG1")
                .nombre("Escudo inicial")
                .build());

        mockMvc.perform(put("/api/laminas/{id}", lamina.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"numero":"ARG2","nombre":"Escudo actualizado","rareza":"especial",
                                 "obtenida":true,"cantidadRepetidas":1}
                                """))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/laminas/{id}", lamina.getId()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/laminas/{id}/historial", lamina.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].revision").isNumber())
                .andExpect(jsonPath("$[0].fecha").isNotEmpty())
                .andExpect(jsonPath("$[0].tipoCambio").value("CREACION"))
                .andExpect(jsonPath("$[0].datos.numero").value("ARG1"))
                .andExpect(jsonPath("$[0].datos.nombre").value("Escudo inicial"))
                .andExpect(jsonPath("$[1].tipoCambio").value("MODIFICACION"))
                .andExpect(jsonPath("$[1].datos.numero").value("ARG2"))
                .andExpect(jsonPath("$[1].datos.nombre").value("Escudo actualizado"))
                .andExpect(jsonPath("$[1].datos.cantidadRepetidas").value(1))
                .andExpect(jsonPath("$[2].tipoCambio").value("ELIMINACION"))
                .andExpect(jsonPath("$[2].datos.nombre").value("Escudo actualizado"));

        mockMvc.perform(get("/api/laminas/{id}/historial", Long.MAX_VALUE))
                .andExpect(status().isNotFound());
    }
}
