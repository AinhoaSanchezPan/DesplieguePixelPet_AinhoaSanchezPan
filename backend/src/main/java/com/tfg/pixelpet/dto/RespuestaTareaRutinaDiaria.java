package com.tfg.pixelpet.dto;

public record RespuestaTareaRutinaDiaria(
    String code,
    String title,
    String description,
    String icon,
    int currentValue,
    int targetValue,
    boolean completed
) {
}
