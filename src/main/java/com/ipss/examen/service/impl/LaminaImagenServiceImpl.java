package com.ipss.examen.service.impl;

import java.io.IOException;

import com.ipss.examen.dto.response.LaminaImagenResponse;
import com.ipss.examen.exception.ImagenInvalidaException;
import com.ipss.examen.exception.RecursoNoEncontradoException;
import com.ipss.examen.model.Lamina;
import com.ipss.examen.model.LaminaImagen;
import com.ipss.examen.repository.LaminaImagenRepository;
import com.ipss.examen.repository.LaminaRepository;
import com.ipss.examen.service.LaminaImagenService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
@Transactional
public class LaminaImagenServiceImpl implements LaminaImagenService {

    private static final long MAX_TAMANO_BYTES = 5L * 1024 * 1024;
    private static final byte[] FIRMA_PNG = {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    };

    private final LaminaRepository laminaRepository;
    private final LaminaImagenRepository laminaImagenRepository;

    @Override
    public void subir(Long laminaId, MultipartFile archivo) throws IOException {
        Lamina lamina = laminaRepository.findById(laminaId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "La lámina con id " + laminaId + " no existe"));

        if (archivo.isEmpty()) {
            throw new ImagenInvalidaException(HttpStatus.BAD_REQUEST, "El archivo está vacío");
        }
        if (archivo.getSize() > MAX_TAMANO_BYTES) {
            throw new ImagenInvalidaException(
                    HttpStatusCode.valueOf(413), "El archivo supera el tamaño máximo permitido");
        }

        byte[] datos = archivo.getBytes();
        String contentType = detectarContentType(datos);
        String nombreArchivo = archivo.getOriginalFilename();
        if (nombreArchivo == null || nombreArchivo.isBlank()) {
            nombreArchivo = "imagen";
        }

        LaminaImagen imagen = laminaImagenRepository.findByLamina_Id(laminaId)
                .orElseGet(() -> LaminaImagen.builder().lamina(lamina).build());
        imagen.setNombreArchivo(nombreArchivo);
        imagen.setContentType(contentType);
        imagen.setTamanoBytes(datos.length);
        imagen.setDatos(datos);
        laminaImagenRepository.saveAndFlush(imagen);
    }

    @Override
    @Transactional(readOnly = true)
    public LaminaImagenResponse obtener(Long laminaId) {
        LaminaImagen imagen = laminaImagenRepository.findByLamina_Id(laminaId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "La lámina con id " + laminaId + " no tiene imagen"));
        return new LaminaImagenResponse(imagen.getDatos(), imagen.getContentType());
    }

    @Override
    public void eliminar(Long laminaId) {
        if (!laminaRepository.existsById(laminaId)) {
            throw new RecursoNoEncontradoException("La lámina con id " + laminaId + " no existe");
        }
        laminaImagenRepository.findByLamina_Id(laminaId).ifPresent(laminaImagenRepository::delete);
    }

    private String detectarContentType(byte[] datos) {
        if (datos.length >= 3
                && datos[0] == (byte) 0xFF
                && datos[1] == (byte) 0xD8
                && datos[2] == (byte) 0xFF) {
            return "image/jpeg";
        }
        if (empiezaCon(datos, FIRMA_PNG)) {
            return "image/png";
        }
        if (datos.length >= 12
                && datos[0] == 'R' && datos[1] == 'I' && datos[2] == 'F' && datos[3] == 'F'
                && datos[8] == 'W' && datos[9] == 'E' && datos[10] == 'B' && datos[11] == 'P') {
            return "image/webp";
        }
        throw new ImagenInvalidaException(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Formato de imagen no soportado. Use JPG, PNG o WEBP");
    }

    private boolean empiezaCon(byte[] datos, byte[] firma) {
        if (datos.length < firma.length) {
            return false;
        }
        for (int i = 0; i < firma.length; i++) {
            if (datos[i] != firma[i]) {
                return false;
            }
        }
        return true;
    }
}
