package com.ipss.examen.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.envers.Audited;
import org.hibernate.envers.NotAudited;

@Entity
@Table(name = "lamina_imagenes")
@Audited
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LaminaImagen extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lamina_id", nullable = false, unique = true)
    private Lamina lamina;

    @Column(name = "nombre_archivo", nullable = false, length = 255)
    private String nombreArchivo;

    @Column(name = "content_type", nullable = false, length = 50)
    private String contentType;

    @Column(name = "tamano_bytes", nullable = false)
    private long tamanoBytes;

    @Lob
    @NotAudited
    @Column(name = "datos", nullable = false, columnDefinition = "MEDIUMBLOB")
    private byte[] datos;

    @Builder
    public LaminaImagen(
            Lamina lamina, String nombreArchivo, String contentType, long tamanoBytes, byte[] datos) {
        this.lamina = lamina;
        this.nombreArchivo = nombreArchivo;
        this.contentType = contentType;
        this.tamanoBytes = tamanoBytes;
        this.datos = datos;
    }
}
