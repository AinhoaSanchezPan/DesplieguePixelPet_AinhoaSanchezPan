package com.tfg.pixelpet.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "pets")
@Getter
@Setter
@NoArgsConstructor
public class Mascota {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private Usuario user;

    @Column(nullable = false, length = 80)
    @NotBlank
    @Size(max = 80)
    private String name;

    @Column(nullable = false, length = 60)
    @NotBlank
    @Size(max = 60)
    private String species = "PIXELPET";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EtapaMascota stage = EtapaMascota.BABY;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EstadoMascota mood = EstadoMascota.NORMAL;

    @Column(nullable = false)
    @Min(0)
    @Max(100)
    private Integer satiety = 80;

    @Column(nullable = false)
    @Min(0)
    @Max(100)
    private Integer happiness = 80;

    @Column(nullable = false)
    @Min(0)
    @Max(100)
    private Integer energy = 80;

    @Column(nullable = false)
    @Min(0)
    @Max(100)
    private Integer hygiene = 80;

    @Column(nullable = false)
    @Min(0)
    @Max(100)
    private Integer health = 100;

    @Column(nullable = false)
    @PositiveOrZero
    private Integer experience = 0;

    @Column(name = "feed_count", nullable = false)
    @PositiveOrZero
    private Integer feedCount = 0;

    @Column(name = "play_count", nullable = false)
    @PositiveOrZero
    private Integer playCount = 0;

    @Column(name = "action_count", nullable = false)
    @PositiveOrZero
    private Integer actionCount = 0;

    @Column(nullable = false)
    @Positive
    private Integer level = 1;

    @Column(name = "is_alive", nullable = false)
    private Boolean alive = true;

    @Column(name = "is_sleeping", nullable = false)
    private Boolean sleeping = false;

    @Column(name = "birth_date", nullable = false)
    private Instant birthDate = Instant.now();

    @Column(name = "last_update", nullable = false)
    private Instant lastUpdate = Instant.now();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
