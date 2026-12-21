package com.ipss.examen.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.envers.Audited;

@Entity
@Table(name = "laminas", uniqueConstraints =
        @UniqueConstraint(name = "uk_laminas_album_numero", columnNames = {"album_id", "numero"}))
@Audited
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Lamina extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "album_id", nullable = false)
    private Album album;

    @Column(name = "numero", nullable = false, length = 20)
    private String numero;

    @Column(name = "nombre", nullable = false, length = 150)
    private String nombre;

    @Column(name = "rareza", length = 50)
    private String rareza;

    @Column(name = "obtenida", nullable = false)
    private boolean obtenida;

    @Column(name = "cantidad_repetidas", nullable = false)
    private int cantidadRepetidas;

    @Builder
    public Lamina(Album album, String numero, String nombre, String rareza, boolean obtenida, int cantidadRepetidas) {
        this.album = album;
        this.numero = numero;
        this.nombre = nombre;
        this.rareza = rareza;
        this.obtenida = obtenida;
        this.cantidadRepetidas = cantidadRepetidas;
    }
}
