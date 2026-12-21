package com.ipss.examen.repository;

import java.util.List;
import java.util.Optional;

import com.ipss.examen.model.LaminaImagen;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LaminaImagenRepository extends JpaRepository<LaminaImagen, Long> {

    Optional<LaminaImagen> findByLamina_Id(Long laminaId);

    boolean existsByLamina_Id(Long laminaId);

    List<LaminaImagen> findAllByLamina_Album_Id(Long albumId);

    @Query("select imagen.lamina.id from LaminaImagen imagen where imagen.lamina.album.id = :albumId")
    List<Long> findLaminaIdsWithImagesByAlbumId(@Param("albumId") Long albumId);
}
