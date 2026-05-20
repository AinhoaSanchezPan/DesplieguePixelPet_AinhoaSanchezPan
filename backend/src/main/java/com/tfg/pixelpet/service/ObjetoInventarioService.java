package com.tfg.pixelpet.service;

import com.tfg.pixelpet.dto.RespuestaMascota;
import com.tfg.pixelpet.dto.RespuestaObjetoInventario;
import com.tfg.pixelpet.dto.SolicitudUsarObjeto;
import com.tfg.pixelpet.mapper.MapeadorMascota;
import com.tfg.pixelpet.mapper.MapeadorObjetoInventario;
import com.tfg.pixelpet.model.EstadoMascota;
import com.tfg.pixelpet.model.Mascota;
import com.tfg.pixelpet.model.Objeto;
import com.tfg.pixelpet.model.ObjetoInventario;
import com.tfg.pixelpet.model.TipoEfectoObjeto;
import com.tfg.pixelpet.model.TipoObjeto;
import com.tfg.pixelpet.model.Usuario;
import com.tfg.pixelpet.repository.MascotaRepository;
import com.tfg.pixelpet.repository.ObjetoInventarioRepository;
import com.tfg.pixelpet.repository.ObjetoRepository;
import com.tfg.pixelpet.repository.UsuarioRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Profile("!nodb")
public class ObjetoInventarioService {

    private static final List<ObjetoInicial> OBJETOS_INICIALES = List.of(
        new ObjetoInicial("APPLE", "Manzana", "Aumenta la saciedad de la mascota.", TipoObjeto.FOOD, TipoEfectoObjeto.SATIETY, 15, 3),
        new ObjetoInicial("SOAP", "Jabon", "Mejora la higiene de la mascota.", TipoObjeto.HYGIENE, TipoEfectoObjeto.HYGIENE, 20, 2),
        new ObjetoInicial("BALL", "Pelota", "Aumenta la felicidad de la mascota.", TipoObjeto.TOY, TipoEfectoObjeto.HAPPINESS, 15, 2),
        new ObjetoInicial("MEDICINE_BASIC", "Medicina basica", "Recupera salud.", TipoObjeto.MEDICINE, TipoEfectoObjeto.HEALTH, 20, 1)
    );

    private final ObjetoInventarioRepository objetoInventarioRepository;
    private final ObjetoRepository objetoRepository;
    private final UsuarioRepository usuarioRepository;
    private final MascotaRepository mascotaRepository;
    private final MascotaEvolucionService mascotaEvolucionService;

    public ObjetoInventarioService(
        ObjetoInventarioRepository objetoInventarioRepository,
        ObjetoRepository objetoRepository,
        UsuarioRepository usuarioRepository,
        MascotaRepository mascotaRepository,
        MascotaEvolucionService mascotaEvolucionService
    ) {
        this.objetoInventarioRepository = objetoInventarioRepository;
        this.objetoRepository = objetoRepository;
        this.usuarioRepository = usuarioRepository;
        this.mascotaRepository = mascotaRepository;
        this.mascotaEvolucionService = mascotaEvolucionService;
    }

    @Transactional
    public List<RespuestaObjetoInventario> consultarInventario(Authentication authentication) {
        Usuario usuario = obtenerUsuarioAutenticado(authentication);
        asegurarInventarioInicial(usuario);

        return objetoInventarioRepository.findByUserId(usuario.getId()).stream()
            .sorted(Comparator.comparing(inventoryItem -> inventoryItem.getItem().getName()))
            .map(MapeadorObjetoInventario::toResponse)
            .toList();
    }

    @Transactional
    public RespuestaMascota usarObjeto(Authentication authentication, SolicitudUsarObjeto solicitud) {
        Usuario usuario = obtenerUsuarioAutenticado(authentication);
        asegurarInventarioInicial(usuario);

        ObjetoInventario inventoryItem = objetoInventarioRepository.findByUserIdAndItemId(
            usuario.getId(),
            solicitud.itemId()
        ).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Objeto no encontrado en el inventario."));

        if (inventoryItem.getQuantity() <= 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No quedan unidades de este objeto.");
        }

        Mascota mascota = mascotaRepository.findByUserId(usuario.getId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Todavía no tienes una mascota."));

        mascotaEvolucionService.aplicarProgresoTemporal(mascota);
        mascotaEvolucionService.actualizarNivelEtapaYEstado(mascota);
        validarUsoPermitido(mascota);
        aplicarEfecto(mascota, inventoryItem.getItem());
        mascotaEvolucionService.actualizarTrasAccion(mascota);

        inventoryItem.setQuantity(inventoryItem.getQuantity() - 1);
        objetoInventarioRepository.save(inventoryItem);

        return MapeadorMascota.toResponse(mascotaRepository.save(mascota));
    }

    @Transactional
    public ObjetoInventario entregarRecompensa(Usuario usuario, String itemCode, int quantity) {
        if (quantity <= 0) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "La recompensa del logro no es valida.");
        }

        asegurarInventarioInicial(usuario);
        Objeto objeto = obtenerOCrearObjetoInicial(itemCode);
        ObjetoInventario inventoryItem = objetoInventarioRepository
            .findByUserIdAndItemId(usuario.getId(), objeto.getId())
            .orElseGet(() -> {
                ObjetoInventario nuevoObjetoInventario = new ObjetoInventario();
                nuevoObjetoInventario.setUser(usuario);
                nuevoObjetoInventario.setItem(objeto);
                nuevoObjetoInventario.setQuantity(0);
                return nuevoObjetoInventario;
            });

        inventoryItem.setQuantity(inventoryItem.getQuantity() + quantity);
        return objetoInventarioRepository.save(inventoryItem);
    }

    private void asegurarInventarioInicial(Usuario usuario) {
        List<Objeto> objetos = asegurarObjetosIniciales();
        if (!objetoInventarioRepository.findByUserId(usuario.getId()).isEmpty()) {
            return;
        }

        for (ObjetoInicial objetoInicial : OBJETOS_INICIALES) {
            ObjetoInventario inventoryItem = new ObjetoInventario();
            inventoryItem.setUser(usuario);
            inventoryItem.setItem(buscarObjetoPorCodigo(objetos, objetoInicial.code()));
            inventoryItem.setQuantity(objetoInicial.initialQuantity());
            objetoInventarioRepository.save(inventoryItem);
        }
    }

    private List<Objeto> asegurarObjetosIniciales() {
        for (ObjetoInicial objetoInicial : OBJETOS_INICIALES) {
            objetoRepository.findByCode(objetoInicial.code()).orElseGet(() -> objetoRepository.save(crearObjeto(objetoInicial)));
        }

        return objetoRepository.findAll();
    }

    private Objeto obtenerOCrearObjetoInicial(String code) {
        return objetoRepository.findByCode(code)
            .orElseGet(() -> objetoRepository.save(crearObjeto(buscarObjetoInicialPorCodigo(code))));
    }

    private Objeto crearObjeto(ObjetoInicial objetoInicial) {
        Objeto objeto = new Objeto();
        objeto.setCode(objetoInicial.code());
        objeto.setName(objetoInicial.name());
        objeto.setDescription(objetoInicial.description());
        objeto.setType(objetoInicial.type());
        objeto.setEffectType(objetoInicial.effectType());
        objeto.setEffectValue(objetoInicial.effectValue());
        return objeto;
    }

    private Objeto buscarObjetoPorCodigo(List<Objeto> objetos, String code) {
        return objetos.stream()
            .filter(objeto -> objeto.getCode().equals(code))
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Objeto inicial no encontrado."));
    }

    private ObjetoInicial buscarObjetoInicialPorCodigo(String code) {
        return OBJETOS_INICIALES.stream()
            .filter(objetoInicial -> objetoInicial.code().equals(code))
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Recompensa de logro no configurada."));
    }

    private void validarUsoPermitido(Mascota mascota) {
        if (!Boolean.TRUE.equals(mascota.getAlive()) || mascota.getMood() == EstadoMascota.DEAD) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No se pueden usar objetos con una mascota sin vida.");
        }

        if (Boolean.TRUE.equals(mascota.getSleeping())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No se pueden usar objetos mientras la mascota duerme.");
        }
    }

    private void aplicarEfecto(Mascota mascota, Objeto objeto) {
        int effectValue = objeto.getEffectValue();

        switch (objeto.getEffectType()) {
            case SATIETY -> mascota.setSatiety(aumentar(mascota.getSatiety(), effectValue));
            case HAPPINESS -> mascota.setHappiness(aumentar(mascota.getHappiness(), effectValue));
            case ENERGY -> mascota.setEnergy(aumentar(mascota.getEnergy(), effectValue));
            case HYGIENE -> mascota.setHygiene(aumentar(mascota.getHygiene(), effectValue));
            case HEALTH -> mascota.setHealth(aumentar(mascota.getHealth(), effectValue));
        }
    }

    private int aumentar(Integer value, int amount) {
        return Math.max(0, Math.min(100, value + amount));
    }

    private Usuario obtenerUsuarioAutenticado(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "No hay una sesión iniciada.");
        }

        String email = authentication.getName().toLowerCase(Locale.ROOT).trim();
        return usuarioRepository.findByEmail(email)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario autenticado no encontrado."));
    }

    private record ObjetoInicial(
        String code,
        String name,
        String description,
        TipoObjeto type,
        TipoEfectoObjeto effectType,
        Integer effectValue,
        Integer initialQuantity
    ) {
    }
}
