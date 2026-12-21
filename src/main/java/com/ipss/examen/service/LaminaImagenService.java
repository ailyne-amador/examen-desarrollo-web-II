package com.ipss.examen.service;

import java.io.IOException;

import com.ipss.examen.dto.response.LaminaImagenResponse;
import org.springframework.web.multipart.MultipartFile;

public interface LaminaImagenService {

    void subir(Long laminaId, MultipartFile archivo) throws IOException;

    LaminaImagenResponse obtener(Long laminaId);

    void eliminar(Long laminaId);
}
