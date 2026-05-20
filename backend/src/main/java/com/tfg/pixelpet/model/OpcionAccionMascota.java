package com.tfg.pixelpet.model;

import java.util.Arrays;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public enum OpcionAccionMascota {
    APPLE("apple", AccionMascota.FEED, 16, 2, 0, 0, 2, 0),
    WATER("water", AccionMascota.FEED, 4, 1, 0, 3, 5, 0),
    SOUP("soup", AccionMascota.FEED, 24, 2, 2, 0, 8, 0),
    COOKIE("cookie", AccionMascota.FEED, 8, 10, -2, -1, -2, 0),

    BALL("ball", AccionMascota.PLAY, -10, 22, -14, -5, 0, 8),
    DANCE("dance", AccionMascota.PLAY, -8, 18, -16, -3, 0, 10),
    HIDE("hide", AccionMascota.PLAY, -6, 14, -10, -2, 0, 7),
    STARS("stars", AccionMascota.PLAY, -4, 12, -6, 0, 1, 5),

    NAP("nap", AccionMascota.SLEEP, -2, 1, 14, 0, 2, 0),
    BED("bed", AccionMascota.SLEEP, 0, 0, 22, 0, 4, 0),
    BLANKET("blanket", AccionMascota.SLEEP, 0, 2, 18, 0, 3, 0),

    CURTAINS("curtains", AccionMascota.WAKE_UP, -2, 3, -2, 0, 0, 0),
    PET("pet", AccionMascota.WAKE_UP, 0, 8, 0, 0, 0, 0),
    MUSIC("music", AccionMascota.WAKE_UP, -1, 6, -1, 0, 0, 0),

    SHOWER("shower", AccionMascota.CLEAN, 0, 4, -3, 30, 0, 0),
    BRUSH("brush", AccionMascota.CLEAN, 0, 5, -1, 18, 0, 0),
    TOWEL("towel", AccionMascota.CLEAN, 0, 2, 0, 12, 1, 0),

    MEDICINE("medicine", AccionMascota.HEAL, 0, -2, -2, 0, 32, 0),
    CHECK("check", AccionMascota.HEAL, 0, 2, 0, 0, 15, 0),
    REST("rest", AccionMascota.HEAL, 0, 3, 10, 0, 12, 0),

    JUMP("jump", AccionMascota.TRAIN, -10, 4, -18, -5, 0, 16),
    RUN("run", AccionMascota.TRAIN, -14, 6, -24, -10, 0, 22),
    TRICK("trick", AccionMascota.TRAIN, -8, 10, -12, -3, 0, 18);

    private final String code;
    private final AccionMascota action;
    private final int satietyDelta;
    private final int happinessDelta;
    private final int energyDelta;
    private final int hygieneDelta;
    private final int healthDelta;
    private final int experienceDelta;

    OpcionAccionMascota(
        String code,
        AccionMascota action,
        int satietyDelta,
        int happinessDelta,
        int energyDelta,
        int hygieneDelta,
        int healthDelta,
        int experienceDelta
    ) {
        this.code = code;
        this.action = action;
        this.satietyDelta = satietyDelta;
        this.happinessDelta = happinessDelta;
        this.energyDelta = energyDelta;
        this.hygieneDelta = hygieneDelta;
        this.healthDelta = healthDelta;
        this.experienceDelta = experienceDelta;
    }

    public static OpcionAccionMascota fromCode(String code) {
        if (code == null || code.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Debes elegir una opcion.");
        }

        return Arrays.stream(values())
            .filter(option -> option.code.equalsIgnoreCase(code.trim()))
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Opción de acción no válida."));
    }

    public String getCode() {
        return code;
    }

    public AccionMascota getAction() {
        return action;
    }

    public int getSatietyDelta() {
        return satietyDelta;
    }

    public int getHappinessDelta() {
        return happinessDelta;
    }

    public int getEnergyDelta() {
        return energyDelta;
    }

    public int getHygieneDelta() {
        return hygieneDelta;
    }

    public int getHealthDelta() {
        return healthDelta;
    }

    public int getExperienceDelta() {
        return experienceDelta;
    }
}
