package com.tfg.pixelpet.dto;

import java.time.LocalDate;
import java.util.List;

public record RespuestaRutinaDiaria(
    LocalDate routineDate,
    int completedTasks,
    int totalTasks,
    boolean readyToClaim,
    boolean rewardClaimed,
    List<RespuestaTareaRutinaDiaria> tasks,
    List<RespuestaRecompensaRutinaDiaria> rewards
) {
}
