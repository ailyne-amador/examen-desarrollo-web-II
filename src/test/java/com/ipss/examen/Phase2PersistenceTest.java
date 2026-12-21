package com.ipss.examen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.hibernate.envers.AuditReaderFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.ipss.examen.model.Album;
import com.ipss.examen.model.Lamina;
import com.ipss.examen.repository.AlbumRepository;
import com.ipss.examen.repository.LaminaRepository;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class Phase2PersistenceTest {

    @Autowired
    private AlbumRepository albumes;

    @Autowired
    private LaminaRepository laminas;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @PersistenceContext
    private EntityManager entityManager;

    private TransactionTemplate transactions;

    @BeforeEach
    void configureTransactions() {
        transactions = new TransactionTemplate(transactionManager);
    }

    @Test
    void auditingDatesAreSetOnInsertAndUpdate() throws InterruptedException {
        Long albumId = transactions.execute(status ->
                albumes.saveAndFlush(Album.builder().nombre("Inicial").totalLaminas(5).build()).getId());
        AlbumDates initial = transactions.execute(status -> {
            Album album = albumes.findById(albumId).orElseThrow();
            return new AlbumDates(album.getId(), album.getCreatedAt(), album.getUpdatedAt());
        });

        assertNotNull(initial.createdAt());
        assertNotNull(initial.updatedAt());
        Thread.sleep(10);

        AlbumDates updated = transactions.execute(status -> {
            Album album = albumes.findById(initial.id()).orElseThrow();
            album.setNombre("Actualizado");
            albumes.flush();
            return new AlbumDates(album.getId(), album.getCreatedAt(), album.getUpdatedAt());
        });

        assertEquals(initial.createdAt(), updated.createdAt());
        assertTrue(updated.updatedAt().isAfter(initial.updatedAt()));
    }

    @Test
    void laminaNumeroIsUniqueWithinAnAlbumIgnoringCase() {
        Long firstAlbumId = transactions.execute(status ->
                albumes.saveAndFlush(Album.builder().nombre("Primero").totalLaminas(5).build()).getId());
        Long secondAlbumId = transactions.execute(status ->
                albumes.saveAndFlush(Album.builder().nombre("Segundo").totalLaminas(5).build()).getId());

        transactions.executeWithoutResult(status -> laminas.saveAndFlush(Lamina.builder()
                .album(albumes.getReferenceById(firstAlbumId)).numero("ARG1").nombre("Escudo").build()));
        transactions.executeWithoutResult(status -> laminas.saveAndFlush(Lamina.builder()
                .album(albumes.getReferenceById(secondAlbumId)).numero("ARG1").nombre("Escudo").build()));

        assertThrows(DataIntegrityViolationException.class, () -> transactions.executeWithoutResult(status ->
                laminas.saveAndFlush(Lamina.builder()
                        .album(albumes.getReferenceById(firstAlbumId)).numero("arg1").nombre("Duplicada").build())));
    }

    @Test
    void enversRecordsInsertUpdateAndJpaCascadeDelete() {
        Long albumId = transactions.execute(status ->
                albumes.saveAndFlush(Album.builder().nombre("Colección").totalLaminas(5).build()).getId());
        transactions.executeWithoutResult(status -> {
            Album album = albumes.findById(albumId).orElseThrow();
            album.setNombre("Colección editada");
        });
        Long laminaId = transactions.execute(status -> laminas.saveAndFlush(Lamina.builder()
                .album(albumes.getReferenceById(albumId)).numero("ARG1").nombre("Escudo").build()).getId());
        transactions.executeWithoutResult(status -> {
            Lamina lamina = laminas.findById(laminaId).orElseThrow();
            lamina.setNombre("Escudo actualizado");
        });

        transactions.executeWithoutResult(status -> albumes.deleteById(albumId));

        boolean laminaDeleted = transactions.execute(status -> laminas.findById(laminaId).isEmpty());
        assertTrue(laminaDeleted);
        List<Number> albumRevisions = transactions.execute(status ->
                AuditReaderFactory.get(entityManager).getRevisions(Album.class, albumId));
        List<Number> laminaRevisions = transactions.execute(status ->
                AuditReaderFactory.get(entityManager).getRevisions(Lamina.class, laminaId));

        assertEquals(3, albumRevisions.size());
        assertEquals(3, laminaRevisions.size());
        Album updatedAlbum = transactions.execute(status -> AuditReaderFactory.get(entityManager)
                .find(Album.class, albumId, albumRevisions.get(1)));
        assertEquals("Colección editada", updatedAlbum.getNombre());
    }

    private record AlbumDates(Long id, Instant createdAt, Instant updatedAt) {
    }
}
