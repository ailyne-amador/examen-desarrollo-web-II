package com.ipss.examen.service.impl;

import java.time.Instant;
import java.util.List;
import java.util.function.Function;

import com.ipss.examen.dto.response.AlbumResponse;
import com.ipss.examen.dto.response.HistorialResponse;
import com.ipss.examen.dto.response.LaminaHistorialDatosResponse;
import com.ipss.examen.exception.RecursoNoEncontradoException;
import com.ipss.examen.mapper.AlbumMapper;
import com.ipss.examen.mapper.LaminaMapper;
import com.ipss.examen.model.Album;
import com.ipss.examen.model.Lamina;
import com.ipss.examen.model.Revision;
import com.ipss.examen.service.HistorialService;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.RevisionType;
import org.hibernate.envers.query.AuditEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class HistorialServiceImpl implements HistorialService {

    private final EntityManager entityManager;
    private final AlbumMapper albumMapper;
    private final LaminaMapper laminaMapper;

    @Override
    public List<HistorialResponse<AlbumResponse>> historialAlbum(Long id) {
        return buscarHistorial(Album.class, id, "El álbum", albumMapper::toResponse);
    }

    @Override
    public List<HistorialResponse<LaminaHistorialDatosResponse>> historialLamina(Long id) {
        return buscarHistorial(Lamina.class, id, "La lámina", laminaMapper::toHistorialDatos);
    }

    private <E, D> List<HistorialResponse<D>> buscarHistorial(
            Class<E> tipoEntidad, Long id, String nombreRecurso, Function<E, D> mapear) {
        List<?> revisiones = AuditReaderFactory.get(entityManager)
                .createQuery()
                .forRevisionsOfEntity(tipoEntidad, false, true)
                .add(AuditEntity.id().eq(id))
                .addOrder(AuditEntity.revisionNumber().asc())
                .getResultList();
        if (revisiones.isEmpty()) {
            throw new RecursoNoEncontradoException(nombreRecurso + " con id " + id + " no existe");
        }

        return revisiones.stream()
                .map(Object[].class::cast)
                .map(resultado -> {
                    Revision revision = (Revision) resultado[1];
                    RevisionType tipo = (RevisionType) resultado[2];
                    return new HistorialResponse<>(
                            revision.getId(),
                            Instant.ofEpochMilli(revision.getTimestamp()),
                            tipoCambio(tipo),
                            mapear.apply(tipoEntidad.cast(resultado[0])));
                })
                .toList();
    }

    private static String tipoCambio(RevisionType tipo) {
        return switch (tipo) {
            case ADD -> "CREACION";
            case MOD -> "MODIFICACION";
            case DEL -> "ELIMINACION";
        };
    }
}
