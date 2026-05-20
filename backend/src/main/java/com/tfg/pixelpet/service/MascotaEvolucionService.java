package com.tfg.pixelpet.service;

import com.tfg.pixelpet.model.EstadoMascota;
import com.tfg.pixelpet.model.EtapaMascota;
import com.tfg.pixelpet.model.Mascota;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("!nodb")
public class MascotaEvolucionService {

    private static final long MAX_DEGRADATION_MINUTES = 720;

    private final Clock clock;

    public MascotaEvolucionService(Clock clock) {
        this.clock = clock;
    }

    public boolean aplicarProgresoTemporal(Mascota mascota) {
        Instant now = now();
        Instant lastUpdate = mascota.getLastUpdate();

        if (lastUpdate == null || !now.isAfter(lastUpdate)) {
            return false;
        }

        long elapsedMinutes = Math.min(Duration.between(lastUpdate, now).toMinutes(), MAX_DEGRADATION_MINUTES);
        if (elapsedMinutes < 1) {
            return false;
        }

        if (Boolean.TRUE.equals(mascota.getSleeping())) {
            aplicarProgresoDurmiendo(mascota, elapsedMinutes);
        } else {
            aplicarProgresoDespierto(mascota, elapsedMinutes);
        }

        actualizarNivelEtapaYEstado(mascota);
        mascota.setLastUpdate(now);
        return true;
    }

    public void actualizarTrasAccion(Mascota mascota) {
        actualizarNivelEtapaYEstado(mascota);
        mascota.setLastUpdate(now());
    }

    public void actualizarNivelEtapaYEstado(Mascota mascota) {
        mascota.setLevel(calcularNivel(mascota.getExperience()));
        mascota.setStage(calcularEtapa(mascota));
        actualizarSaludCritica(mascota);
        mascota.setMood(calcularEstado(mascota));
    }

    private void aplicarProgresoDespierto(Mascota mascota, long elapsedMinutes) {
        mascota.setSatiety(reducirPorTiempo(mascota.getSatiety(), elapsedMinutes, 15));
        mascota.setHappiness(reducirPorTiempo(mascota.getHappiness(), elapsedMinutes, 20));
        mascota.setEnergy(reducirPorTiempo(mascota.getEnergy(), elapsedMinutes, 18));
        mascota.setHygiene(reducirPorTiempo(mascota.getHygiene(), elapsedMinutes, 25));

        if (estaEnEstadoCritico(mascota)) {
            mascota.setHealth(reducirPorTiempo(mascota.getHealth(), elapsedMinutes, 30));
        }
    }

    private void aplicarProgresoDurmiendo(Mascota mascota, long elapsedMinutes) {
        mascota.setEnergy(aumentarPorTiempo(mascota.getEnergy(), elapsedMinutes, 15));
        mascota.setSatiety(reducirPorTiempo(mascota.getSatiety(), elapsedMinutes, 24));
        mascota.setHappiness(reducirPorTiempo(mascota.getHappiness(), elapsedMinutes, 45));
        mascota.setHygiene(reducirPorTiempo(mascota.getHygiene(), elapsedMinutes, 35));

        if (mascota.getSatiety() <= 5 || mascota.getHygiene() <= 5) {
            mascota.setHealth(reducirPorTiempo(mascota.getHealth(), elapsedMinutes, 45));
        }
    }

    private void actualizarSaludCritica(Mascota mascota) {
        if (mascota.getHealth() <= 0) {
            mascota.setHealth(0);
            mascota.setAlive(false);
            mascota.setSleeping(false);
        }
    }

    private boolean estaEnEstadoCritico(Mascota mascota) {
        return mascota.getSatiety() <= 10 || mascota.getHygiene() <= 10 || mascota.getEnergy() <= 5;
    }

    private EstadoMascota calcularEstado(Mascota mascota) {
        if (!Boolean.TRUE.equals(mascota.getAlive())) {
            return EstadoMascota.DEAD;
        }
        if (Boolean.TRUE.equals(mascota.getSleeping())) {
            return EstadoMascota.SLEEPING;
        }
        if (mascota.getHealth() <= 30) {
            return EstadoMascota.SICK;
        }
        if (mascota.getHygiene() <= 30) {
            return EstadoMascota.DIRTY;
        }
        if (mascota.getEnergy() <= 25) {
            return EstadoMascota.TIRED;
        }
        if (mascota.getSatiety() <= 30) {
            return EstadoMascota.HUNGRY;
        }
        if (mascota.getHappiness() >= 85) {
            return EstadoMascota.HAPPY;
        }

        return EstadoMascota.NORMAL;
    }

    private EtapaMascota calcularEtapa(Mascota mascota) {
        if (!Boolean.TRUE.equals(mascota.getAlive())) {
            return mascota.getStage();
        }

        long ageHours = Duration.between(mascota.getBirthDate(), now()).toHours();
        int level = calcularNivel(mascota.getExperience());
        int careAverage = mediaCuidado(mascota);

        if (ageHours >= 168 && level >= 8 && careAverage >= 55) {
            return EtapaMascota.ELDER;
        }
        if (ageHours >= 48 && level >= 5 && careAverage >= 50) {
            return EtapaMascota.ADULT;
        }
        if (ageHours >= 24 && level >= 3 && careAverage >= 45) {
            return EtapaMascota.TEEN;
        }
        if (ageHours >= 6 && level >= 2 && careAverage >= 40) {
            return EtapaMascota.CHILD;
        }
        if (mascota.getStage() == EtapaMascota.EGG && ageHours < 1) {
            return EtapaMascota.EGG;
        }

        return EtapaMascota.BABY;
    }

    private int mediaCuidado(Mascota mascota) {
        return (mascota.getSatiety()
            + mascota.getHappiness()
            + mascota.getEnergy()
            + mascota.getHygiene()
            + mascota.getHealth()) / 5;
    }

    private int calcularNivel(Integer experience) {
        return Math.max(1, (experience / 100) + 1);
    }

    private int reducirPorTiempo(Integer value, long elapsedMinutes, int minutesPerPoint) {
        return limitar(value - puntos(elapsedMinutes, minutesPerPoint));
    }

    private int aumentarPorTiempo(Integer value, long elapsedMinutes, int minutesPerPoint) {
        return limitar(value + puntos(elapsedMinutes, minutesPerPoint));
    }

    private int puntos(long elapsedMinutes, int minutesPerPoint) {
        return Math.max(1, (int) (elapsedMinutes / minutesPerPoint));
    }

    private int limitar(Integer value) {
        return Math.max(0, Math.min(100, value));
    }

    private Instant now() {
        return Instant.now(clock);
    }
}
