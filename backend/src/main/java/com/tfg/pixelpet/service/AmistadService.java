package com.tfg.pixelpet.service;

import com.tfg.pixelpet.dto.RespuestaAmigo;
import com.tfg.pixelpet.dto.RespuestaPerfilAmigo;
import com.tfg.pixelpet.dto.RespuestaSolicitudAmistad;
import com.tfg.pixelpet.dto.SolicitudCrearSolicitudAmistad;
import com.tfg.pixelpet.mapper.MapeadorAmistad;
import com.tfg.pixelpet.mapper.MapeadorMascota;
import com.tfg.pixelpet.model.EstadoSolicitudAmistad;
import com.tfg.pixelpet.model.Mascota;
import com.tfg.pixelpet.model.SolicitudAmistad;
import com.tfg.pixelpet.model.Usuario;
import com.tfg.pixelpet.repository.MascotaRepository;
import com.tfg.pixelpet.repository.SolicitudAmistadRepository;
import com.tfg.pixelpet.repository.UsuarioRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Profile("!nodb")
public class AmistadService {

    private final SolicitudAmistadRepository solicitudAmistadRepository;
    private final MascotaRepository mascotaRepository;
    private final UsuarioRepository usuarioRepository;
    private final Clock clock;

    public AmistadService(
        SolicitudAmistadRepository solicitudAmistadRepository,
        MascotaRepository mascotaRepository,
        UsuarioRepository usuarioRepository,
        Clock clock
    ) {
        this.solicitudAmistadRepository = solicitudAmistadRepository;
        this.mascotaRepository = mascotaRepository;
        this.usuarioRepository = usuarioRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<RespuestaAmigo> consultarAmigos(Authentication authentication) {
        Usuario usuario = obtenerUsuarioAutenticado(authentication);

        return solicitudAmistadRepository
            .findByUserIdAndStatus(usuario.getId(), EstadoSolicitudAmistad.ACCEPTED)
            .stream()
            .map(amistad -> MapeadorAmistad.toAmigoResponse(amistad, usuario))
            .sorted(Comparator.comparing(RespuestaAmigo::username))
            .toList();
    }

    @Transactional(readOnly = true)
    public List<RespuestaSolicitudAmistad> consultarSolicitudesRecibidas(Authentication authentication) {
        Usuario usuario = obtenerUsuarioAutenticado(authentication);

        return solicitudAmistadRepository
            .findByAddresseeIdAndStatusOrderByCreatedAtDesc(usuario.getId(), EstadoSolicitudAmistad.PENDING)
            .stream()
            .map(MapeadorAmistad::toSolicitudResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<RespuestaSolicitudAmistad> consultarSolicitudesEnviadas(Authentication authentication) {
        Usuario usuario = obtenerUsuarioAutenticado(authentication);

        return solicitudAmistadRepository
            .findByRequesterIdAndStatusOrderByCreatedAtDesc(usuario.getId(), EstadoSolicitudAmistad.PENDING)
            .stream()
            .map(MapeadorAmistad::toSolicitudResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public RespuestaPerfilAmigo consultarPerfil(Authentication authentication, UUID friendId) {
        Usuario usuario = obtenerUsuarioAutenticado(authentication);
        SolicitudAmistad amistad = obtenerAmistadAceptada(usuario, friendId);
        Usuario amigo = obtenerOtroUsuario(amistad, usuario);
        Mascota mascota = mascotaRepository.findByUserId(amigo.getId()).orElse(null);

        return new RespuestaPerfilAmigo(
            amigo.getId(),
            amigo.getUsername(),
            amistad.getRespondedAt() == null ? amistad.getCreatedAt() : amistad.getRespondedAt(),
            mascota == null ? null : MapeadorMascota.toResponse(mascota)
        );
    }

    @Transactional
    public RespuestaSolicitudAmistad enviarSolicitud(
        Authentication authentication,
        SolicitudCrearSolicitudAmistad solicitud
    ) {
        Usuario usuario = obtenerUsuarioAutenticado(authentication);
        String friendCode = normalizarCodigoAmigo(solicitud.friendCode());
        Usuario destinatario = usuarioRepository.findByFriendCode(friendCode)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No existe ningún usuario con ese código."));

        if (usuario.getId().equals(destinatario.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No puedes agregarte a ti misma.");
        }

        SolicitudAmistad solicitudAmistad = solicitudAmistadRepository
            .findBetweenUsers(usuario.getId(), destinatario.getId())
            .map(existing -> {
                if (existing.getStatus() == EstadoSolicitudAmistad.BLOCKED) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "No se puede enviar solicitud a este usuario.");
                }
                if (existing.getStatus() == EstadoSolicitudAmistad.ACCEPTED) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya sois amigos.");
                }
                if (existing.getStatus() == EstadoSolicitudAmistad.PENDING) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una solicitud pendiente.");
                }

                existing.setRequester(usuario);
                existing.setAddressee(destinatario);
                existing.setStatus(EstadoSolicitudAmistad.PENDING);
                existing.setRespondedAt(null);
                return existing;
            })
            .orElseGet(() -> {
                SolicitudAmistad nuevaSolicitud = new SolicitudAmistad();
                nuevaSolicitud.setRequester(usuario);
                nuevaSolicitud.setAddressee(destinatario);
                nuevaSolicitud.setStatus(EstadoSolicitudAmistad.PENDING);
                return nuevaSolicitud;
            });

        return MapeadorAmistad.toSolicitudResponse(solicitudAmistadRepository.save(solicitudAmistad));
    }

    @Transactional
    public void eliminarAmigo(Authentication authentication, UUID friendId) {
        Usuario usuario = obtenerUsuarioAutenticado(authentication);
        SolicitudAmistad amistad = obtenerAmistadAceptada(usuario, friendId);
        solicitudAmistadRepository.delete(amistad);
    }

    @Transactional
    public RespuestaSolicitudAmistad bloquearAmigo(Authentication authentication, UUID friendId) {
        Usuario usuario = obtenerUsuarioAutenticado(authentication);
        Usuario amigo = usuarioRepository.findById(friendId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado."));

        if (usuario.getId().equals(amigo.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No puedes bloquearte a ti misma.");
        }

        SolicitudAmistad amistad = solicitudAmistadRepository
            .findBetweenUsers(usuario.getId(), amigo.getId())
            .orElseGet(SolicitudAmistad::new);

        amistad.setRequester(usuario);
        amistad.setAddressee(amigo);
        amistad.setStatus(EstadoSolicitudAmistad.BLOCKED);
        amistad.setRespondedAt(Instant.now(clock));

        return MapeadorAmistad.toSolicitudResponse(solicitudAmistadRepository.save(amistad));
    }

    @Transactional
    public RespuestaSolicitudAmistad aceptarSolicitud(Authentication authentication, UUID requestId) {
        Usuario usuario = obtenerUsuarioAutenticado(authentication);
        SolicitudAmistad solicitud = obtenerSolicitudRecibidaPendiente(usuario, requestId);
        solicitud.setStatus(EstadoSolicitudAmistad.ACCEPTED);
        solicitud.setRespondedAt(Instant.now(clock));
        return MapeadorAmistad.toSolicitudResponse(solicitudAmistadRepository.save(solicitud));
    }

    @Transactional
    public RespuestaSolicitudAmistad rechazarSolicitud(Authentication authentication, UUID requestId) {
        Usuario usuario = obtenerUsuarioAutenticado(authentication);
        SolicitudAmistad solicitud = obtenerSolicitudRecibidaPendiente(usuario, requestId);
        solicitud.setStatus(EstadoSolicitudAmistad.REJECTED);
        solicitud.setRespondedAt(Instant.now(clock));
        return MapeadorAmistad.toSolicitudResponse(solicitudAmistadRepository.save(solicitud));
    }

    private SolicitudAmistad obtenerSolicitudRecibidaPendiente(Usuario usuario, UUID requestId) {
        SolicitudAmistad solicitud = solicitudAmistadRepository.findById(requestId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Solicitud no encontrada."));

        if (!solicitud.getAddressee().getId().equals(usuario.getId())
            || solicitud.getStatus() != EstadoSolicitudAmistad.PENDING) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No puedes responder esta solicitud.");
        }

        return solicitud;
    }

    private SolicitudAmistad obtenerAmistadAceptada(Usuario usuario, UUID friendId) {
        SolicitudAmistad amistad = solicitudAmistadRepository.findBetweenUsers(usuario.getId(), friendId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Amistad no encontrada."));

        if (amistad.getStatus() != EstadoSolicitudAmistad.ACCEPTED
            || (!amistad.getRequester().getId().equals(usuario.getId())
                && !amistad.getAddressee().getId().equals(usuario.getId()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No puedes gestionar esta amistad.");
        }

        return amistad;
    }

    private Usuario obtenerOtroUsuario(SolicitudAmistad amistad, Usuario usuario) {
        return amistad.getRequester().getId().equals(usuario.getId())
            ? amistad.getAddressee()
            : amistad.getRequester();
    }

    private Usuario obtenerUsuarioAutenticado(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "No hay una sesión iniciada.");
        }

        String email = authentication.getName().toLowerCase(Locale.ROOT).trim();
        return usuarioRepository.findByEmail(email)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario autenticado no encontrado."));
    }

    private String normalizarCodigoAmigo(String friendCode) {
        String normalized = friendCode.toUpperCase(Locale.ROOT).trim().replace(" ", "");
        if (!normalized.startsWith("PX-") && normalized.length() == 8 && normalized.startsWith("PX")) {
            return "PX-" + normalized.substring(2);
        }

        return normalized;
    }
}
