package com.tfg.pixelpet.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "achievements")
@Getter
@Setter
@NoArgsConstructor
public class Logro {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 80)
    @NotBlank
    @Size(max = 80)
    private String code;

    @Column(nullable = false, length = 100)
    @NotBlank
    @Size(max = 100)
    private String name;

    @Column(nullable = false, columnDefinition = "text")
    @NotBlank
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "condition_type", nullable = false, length = 50)
    @NotNull
    private TipoCondicionLogro conditionType;

    @Column(name = "target_value", nullable = false)
    @Positive
    private Integer targetValue;

    @Column(name = "reward_item_code", nullable = false, length = 80)
    @NotBlank
    @Size(max = 80)
    private String rewardItemCode;

    @Column(name = "reward_quantity", nullable = false)
    @Positive
    private Integer rewardQuantity;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
