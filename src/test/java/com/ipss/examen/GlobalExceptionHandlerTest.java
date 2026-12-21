package com.ipss.examen;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Year;

import com.ipss.examen.dto.request.AlbumRequest;
import com.ipss.examen.dto.request.LaminaRequest;
import com.ipss.examen.exception.GlobalExceptionHandler;
import com.ipss.examen.exception.ReglaNegocioException;
import com.ipss.examen.exception.RecursoNoEncontradoException;
import jakarta.validation.Valid;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void configureMockMvc() {
        mockMvc = MockMvcBuilders.standaloneSetup(new TestController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void returnsSpanishValidationErrorsForLaminaRule() throws Exception {
        String response = mockMvc.perform(post("/test/laminas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"numero":"ARG1","nombre":"","obtenida":false,"cantidadRepetidas":1}
                                """))
                .andExpect(status().isBadRequest())
                .andReturn().getResponse().getContentAsString();

        assertTrue(response.contains("\"mensaje\":\"Error de validación\""));
        assertTrue(response.contains("\"path\":\"/test/laminas\""));
        assertTrue(response.contains("El nombre es obligatorio"));
        assertTrue(response.contains("la cantidad de repetidas debe ser 0"));
    }

    @Test
    void validatesAlbumYearAgainstTheCurrentYear() throws Exception {
        String request = """
                {"nombre":"","totalLaminas":0,"anioLanzamiento":%d}
                """.formatted(Year.now().getValue() + 2);
        String response = mockMvc.perform(post("/test/albumes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest())
                .andReturn().getResponse().getContentAsString();

        assertTrue(response.contains("El nombre es obligatorio"));
        assertTrue(response.contains("debe ser al menos 1"));
        assertTrue(response.contains("entre 1900 y el próximo año"));
    }

    @Test
    void returnsBadRequestForMalformedJson() throws Exception {
        String response = mockMvc.perform(post("/test/laminas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{mal"))
                .andExpect(status().isBadRequest())
                .andReturn().getResponse().getContentAsString();

        assertTrue(response.contains("El cuerpo JSON no es válido"));
        assertTrue(response.contains("\"errores\":{}"));
    }

    @Test
    void returnsNotFoundForMissingResources() throws Exception {
        String response = mockMvc.perform(get("/test/no-encontrado"))
                .andExpect(status().isNotFound())
                .andReturn().getResponse().getContentAsString();

        assertTrue(response.contains("\"status\":404"));
        assertTrue(response.contains("El álbum no existe"));
        assertTrue(response.contains("\"path\":\"/test/no-encontrado\""));
    }

    @Test
    void returnsConflictForBusinessAndDatabaseConstraints() throws Exception {
        mockMvc.perform(get("/test/conflicto"))
                .andExpect(status().isConflict());

        String response = mockMvc.perform(get("/test/integridad"))
                .andExpect(status().isConflict())
                .andReturn().getResponse().getContentAsString();

        assertTrue(response.contains("Conflicto de integridad de datos"));
        assertFalse(response.contains("detalle SQL interno"));
    }

    @Test
    void hidesUnexpectedExceptionDetailsFromInternalServerError() throws Exception {
        String response = mockMvc.perform(get("/test/error"))
                .andExpect(status().isInternalServerError())
                .andReturn().getResponse().getContentAsString();

        assertTrue(response.contains("Error interno del servidor"));
        assertFalse(response.contains("secreto interno"));
        assertFalse(response.contains("IllegalStateException"));
    }

    @RestController
    static class TestController {

        @PostMapping("/test/laminas")
        @ResponseStatus(HttpStatus.NO_CONTENT)
        void crearLamina(@Valid @RequestBody LaminaRequest request) {
        }

        @PostMapping("/test/albumes")
        @ResponseStatus(HttpStatus.NO_CONTENT)
        void crearAlbum(@Valid @RequestBody AlbumRequest request) {
        }

        @GetMapping("/test/no-encontrado")
        void noEncontrado() {
            throw new RecursoNoEncontradoException("El álbum no existe");
        }

        @GetMapping("/test/conflicto")
        void conflicto() {
            throw new ReglaNegocioException("Conflicto de negocio");
        }

        @GetMapping("/test/integridad")
        void integridad() {
            throw new DataIntegrityViolationException("detalle SQL interno");
        }

        @GetMapping("/test/error")
        void error() {
            throw new IllegalStateException("secreto interno");
        }
    }
}
