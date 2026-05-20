package com.tfg.pixelpet.dto;

import java.time.Instant;

public record RespuestaProgresoLogro(
    RespuestaLogro achievement,
    Integer currentValue,
    Integer targetValue,
    Integer progressPercent,
    Boolean unlocked,
    Boolean claimed,
    Instant unlockedAt,
    Instant claimedAt
) {
}
