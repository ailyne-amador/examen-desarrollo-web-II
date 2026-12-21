package com.ipss.examen.controller;

import java.io.IOException;

import com.ipss.examen.dto.response.LaminaImagenResponse;
import com.ipss.examen.service.LaminaImagenService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/laminas/{laminaId}/imagen")
@RequiredArgsConstructor
public class LaminaImagenController {

    private final LaminaImagenService laminaImagenService;

    @PutMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public void subir(@PathVariable Long laminaId, @RequestParam("archivo") MultipartFile archivo)
            throws IOException {
        laminaImagenService.subir(laminaId, archivo);
    }

    @GetMapping
    public ResponseEntity<byte[]> obtener(@PathVariable Long laminaId) {
        LaminaImagenResponse imagen = laminaImagenService.obtener(laminaId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(imagen.contentType()))
                .body(imagen.datos());
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long laminaId) {
        laminaImagenService.eliminar(laminaId);
    }
}
