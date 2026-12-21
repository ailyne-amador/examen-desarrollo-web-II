package com.ipss.examen.mapper;

import com.ipss.examen.dto.request.AlbumRequest;
import com.ipss.examen.dto.response.AlbumResponse;
import com.ipss.examen.model.Album;
import org.springframework.stereotype.Component;

@Component
public class AlbumMapper {

    public Album toEntity(AlbumRequest request) {
        return Album.builder()
                .nombre(request.nombre())
                .editorial(request.editorial())
                .totalLaminas(request.totalLaminas())
                .anioLanzamiento(request.anioLanzamiento())
                .categoria(request.categoria())
                .build();
    }

    public void updateEntity(Album album, AlbumRequest request) {
        album.setNombre(request.nombre());
        album.setEditorial(request.editorial());
        album.setTotalLaminas(request.totalLaminas());
        album.setAnioLanzamiento(request.anioLanzamiento());
        album.setCategoria(request.categoria());
    }

    public AlbumResponse toResponse(Album album) {
        return new AlbumResponse(
                album.getId(),
                album.getNombre(),
                album.getEditorial(),
                album.getTotalLaminas(),
                album.getAnioLanzamiento(),
                album.getCategoria(),
                album.getCreatedAt(),
                album.getUpdatedAt());
    }
}
