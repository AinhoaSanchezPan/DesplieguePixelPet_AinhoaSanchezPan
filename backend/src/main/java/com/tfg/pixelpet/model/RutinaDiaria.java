package com.tfg.pixelpet.model;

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
import jakarta.validation.constraints.PositiveOrZero;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(
    name = "daily_routines",
    uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "routine_date"})
)
@Getter
@Setter
@NoArgsConstructor
public class RutinaDiaria {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private Usuario user;

    @Column(name = "routine_date", nullable = false)
    private LocalDate routineDate;

    @Column(name = "feed_count", nullable = false)
    @PositiveOrZero
    private Integer feedCount = 0;

    @Column(name = "play_count", nullable = false)
    @PositiveOrZero
    private Integer playCount = 0;

    @Column(name = "clean_count", nullable = false)
    @PositiveOrZero
    private Integer cleanCount = 0;

    @Column(name = "status_checked", nullable = false)
    private Boolean statusChecked = false;

    @Column(name = "reward_claimed_at")
    private Instant rewardClaimedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
