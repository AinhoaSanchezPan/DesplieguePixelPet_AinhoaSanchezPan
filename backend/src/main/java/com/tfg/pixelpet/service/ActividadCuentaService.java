package com.tfg.pixelpet.service;

import com.tfg.pixelpet.model.ActividadCuenta;
import com.tfg.pixelpet.model.TipoEventoCuenta;
import com.tfg.pixelpet.model.Usuario;
import com.tfg.pixelpet.repository.ActividadCuentaRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("!nodb")
public class ActividadCuentaService {

    private final ActividadCuentaRepository actividadCuentaRepository;

    public ActividadCuentaService(ActividadCuentaRepository actividadCuentaRepository) {
        this.actividadCuentaRepository = actividadCuentaRepository;
    }

    public void registrar(Usuario user, Usuario actorUser, TipoEventoCuenta eventType, String description) {
        if (user == null) {
            return;
        }

        ActividadCuenta activity = new ActividadCuenta();
        activity.setUser(user);
        activity.setActorUser(actorUser);
        activity.setEventType(eventType);
        activity.setDescription(description);
        actividadCuentaRepository.save(activity);
    }
}
