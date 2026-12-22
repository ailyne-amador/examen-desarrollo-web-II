package com.ipss.examen;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import javax.imageio.ImageIO;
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
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class LaminaImagenControllerTest {

    private static final int MAX_TAMANO_BYTES = 5 * 1024 * 1024;
    private static final byte[] PNG = crearImagen("png", 0x00FF00);
    private static final byte[] JPEG = crearImagen("jpeg", 0x0000FF);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AlbumRepository albumes;

    @Autowired
    private LaminaRepository laminas;

    @Autowired
    private LaminaImagenRepository imagenes;

    @Test
    void subeReemplazaDescargaBytesYCalculaTieneImagen() throws Exception {
        LaminaFixture fixture = crearLamina();
        mockMvc.perform(get("/api/laminas/{id}", fixture.laminaId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tieneImagen").value(false));
        mockMvc.perform(get("/api/laminas/{id}/imagen", fixture.laminaId()))
                .andExpect(status().isNotFound());

        mockMvc.perform(solicitudSubida(fixture.laminaId(),
                        new MockMultipartFile("archivo", "foto.txt", "text/plain", PNG)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/laminas/{id}", fixture.laminaId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tieneImagen").value(true));
        mockMvc.perform(get("/api/albumes/{albumId}/laminas", fixture.albumId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tieneImagen").value(true));
        mockMvc.perform(get("/api/laminas/{id}/imagen", fixture.laminaId()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(content().bytes(PNG));

        mockMvc.perform(solicitudSubida(fixture.laminaId(),
                        new MockMultipartFile("archivo", "foto.png", "image/png", JPEG)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/laminas/{id}/imagen", fixture.laminaId()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(content().bytes(JPEG));

        mockMvc.perform(delete("/api/laminas/{id}/imagen", fixture.laminaId()))
                .andExpect(status().isNoContent());
        assertFalse(imagenes.existsByLamina_Id(fixture.laminaId()));
        mockMvc.perform(get("/api/laminas/{id}/imagen", fixture.laminaId()))
                .andExpect(status().isNotFound());
    }

    @Test
    void rechazaArchivoVacioFormatoInvalidoYArchivoFalsoRenombrado() throws Exception {
        Long laminaId = crearLamina().laminaId();
        mockMvc.perform(solicitudSubida(laminaId,
                        new MockMultipartFile("archivo", "vacio.png", "image/png", new byte[0])))
                .andExpect(status().isBadRequest());

        byte[] texto = "no es una imagen".getBytes(StandardCharsets.UTF_8);
        mockMvc.perform(solicitudSubida(laminaId,
                        new MockMultipartFile("archivo", "documento.pdf", "application/pdf", texto)))
                .andExpect(status().isUnsupportedMediaType());
        mockMvc.perform(solicitudSubida(laminaId,
                        new MockMultipartFile("archivo", "falsa.png", "image/png", texto)))
                .andExpect(status().isUnsupportedMediaType());
        assertFalse(imagenes.existsByLamina_Id(laminaId));
    }

    @Test
    void rechazaImagenesQueExcedenCincoMegabytes() throws Exception {
        Long laminaId = crearLamina().laminaId();
        byte[] datos = new byte[MAX_TAMANO_BYTES + 1];
        System.arraycopy(PNG, 0, datos, 0, PNG.length);

        mockMvc.perform(solicitudSubida(laminaId,
                        new MockMultipartFile("archivo", "grande.png", "image/png", datos)))
                .andExpect(status().is(413))
                .andExpect(jsonPath("$.status").value(413));
        assertFalse(imagenes.existsByLamina_Id(laminaId));
    }

    @Test
    void rechazaLaminaInexistenteEnLosEndpointsDeImagen() throws Exception {
        Long laminaId = 999999L;
        MockMultipartFile archivo = new MockMultipartFile(
                "archivo", "foto.jpg", MediaType.IMAGE_JPEG_VALUE, JPEG);

        mockMvc.perform(solicitudSubida(laminaId, archivo))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/laminas/{id}/imagen", laminaId))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/laminas/{id}/imagen", laminaId))
                .andExpect(status().isNotFound());
    }

    @Test
    void eliminaLaImagenAlEliminarLaLaminaOElAlbum() throws Exception {
        LaminaFixture lamina = crearLamina();
        mockMvc.perform(solicitudSubida(lamina.laminaId(),
                        new MockMultipartFile("archivo", "foto.png", "image/png", PNG)))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/laminas/{id}", lamina.laminaId()))
                .andExpect(status().isNoContent());
        assertFalse(imagenes.existsByLamina_Id(lamina.laminaId()));

        LaminaFixture album = crearLamina();
        mockMvc.perform(solicitudSubida(album.laminaId(),
                        new MockMultipartFile("archivo", "foto.png", "image/png", PNG)))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/albumes/{id}", album.albumId()))
                .andExpect(status().isNoContent());
        assertFalse(imagenes.existsByLamina_Id(album.laminaId()));
    }

    private MockMultipartHttpServletRequestBuilder solicitudSubida(Long laminaId, MockMultipartFile archivo) {
        return multipart(HttpMethod.PUT, "/api/laminas/{laminaId}/imagen", laminaId).file(archivo);
    }

    private LaminaFixture crearLamina() {
        Album album = albumes.saveAndFlush(Album.builder()
                .nombre("Álbum de imágenes " + UUID.randomUUID())
                .totalLaminas(1)
                .build());
        Lamina lamina = laminas.saveAndFlush(Lamina.builder()
                .album(album)
                .numero("ARG1")
                .nombre("Escudo")
                .build());
        return new LaminaFixture(album.getId(), lamina.getId());
    }

    private static byte[] crearImagen(String formato, int color) {
        BufferedImage imagen = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        imagen.setRGB(0, 0, color);
        try (ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            if (!ImageIO.write(imagen, formato, salida)) {
                throw new IllegalStateException("No hay un escritor para " + formato);
            }
            return salida.toByteArray();
        } catch (IOException ex) {
            throw new ExceptionInInitializerError(ex);
        }
    }

    private record LaminaFixture(Long albumId, Long laminaId) {
    }
}
