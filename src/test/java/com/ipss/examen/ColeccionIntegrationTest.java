package com.ipss.examen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import com.ipss.examen.model.Album;
import com.ipss.examen.model.Lamina;
import com.ipss.examen.repository.AlbumRepository;
import com.ipss.examen.repository.LaminaImagenRepository;
import com.ipss.examen.repository.LaminaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ColeccionIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AlbumRepository albumes;

    @Autowired
    private LaminaRepository laminas;

    @Autowired
    private LaminaImagenRepository imagenes;

    @Test
    void completesCollectionFlowWithSampleImages() throws Exception {
        String nombreAlbum = "Colección de integración " + UUID.randomUUID();
        mockMvc.perform(post("/api/albumes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"%s","totalLaminas":3}
                                """.formatted(nombreAlbum)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value(nombreAlbum));

        Album album = albumes.findAll().stream()
                .filter(candidato -> nombreAlbum.equals(candidato.getNombre()))
                .findFirst()
                .orElseThrow();
        Long albumId = album.getId();

        mockMvc.perform(post("/api/albumes/{albumId}/laminas/lote", albumId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"laminas":[
                                  {"numero":"INT1","nombre":"Escudo"},
                                  {"numero":"INT2","nombre":"Portero"},
                                  {"numero":"INT3","nombre":"Balón"}
                                ]}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(3));

        Map<String, Long> idsPorNumero = laminas.findAllByAlbum_Id(albumId).stream()
                .collect(Collectors.toMap(Lamina::getNumero, Lamina::getId));
        assertEquals(Set.of("INT1", "INT2", "INT3"), idsPorNumero.keySet());

        for (int indice = 1; indice <= 3; indice++) {
            String numero = "INT" + indice;
            String nombreArchivo = "imagen_prueba_" + indice + ".jpg";
            byte[] datos = Files.readAllBytes(Path.of("docs", "images", nombreArchivo));

            mockMvc.perform(multipart(HttpMethod.PUT, "/api/laminas/{id}/imagen", idsPorNumero.get(numero))
                            .file(new MockMultipartFile(
                                    "archivo", nombreArchivo, MediaType.IMAGE_JPEG_VALUE, datos)))
                    .andExpect(status().isOk());
            mockMvc.perform(get("/api/laminas/{id}/imagen", idsPorNumero.get(numero)))
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                    .andExpect(content().bytes(datos));
        }

        for (String numero : List.of("INT1", "INT2")) {
            mockMvc.perform(patch("/api/laminas/{id}/coleccion", idsPorNumero.get(numero))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"obtenida":true,"cantidadRepetidas":1}
                                    """))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(get("/api/albumes/{id}/progreso", albumId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.registradas").value(3))
                .andExpect(jsonPath("$.obtenidas").value(2))
                .andExpect(jsonPath("$.faltantes").value(1))
                .andExpect(jsonPath("$.sinRegistrar").value(0))
                .andExpect(jsonPath("$.totalRepetidas").value(2))
                .andExpect(jsonPath("$.porcentaje").value(66.67));

        mockMvc.perform(delete("/api/albumes/{id}", albumId))
                .andExpect(status().isNoContent());
        assertFalse(albumes.existsById(albumId));
        assertEquals(0, laminas.countByAlbum_Id(albumId));
        idsPorNumero.values().forEach(laminaId -> assertFalse(imagenes.existsByLamina_Id(laminaId)));
    }
}
