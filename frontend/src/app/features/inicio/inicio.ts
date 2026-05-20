import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, HostListener, inject, OnDestroy, OnInit, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { Observable, Subscription } from 'rxjs';

import { AutenticacionService } from '../../core/auth/autenticacion.service';
import {
  AmistadService,
  RespuestaAmigo,
  RespuestaPerfilAmigo,
  RespuestaSolicitudAmistad,
} from '../../core/amistad/amistad.service';
import {
  InventarioService,
  RespuestaObjetoInventario,
  TipoEfectoObjeto,
} from '../../core/inventario/inventario.service';
import { LogroService, RespuestaProgresoLogro } from '../../core/logro/logro.service';
import { AccionMascota, MascotaService, RespuestaMascota } from '../../core/mascota/mascota.service';
import { NotificacionesSocialesService } from '../../core/notificaciones-sociales/notificaciones-sociales.service';
import {
  RespuestaRutinaDiaria,
  RespuestaTareaRutinaDiaria,
  RutinaDiariaService,
} from '../../core/rutina-diaria/rutina-diaria.service';

interface AccionUi {
  accion: AccionMascota;
  label: string;
  icon: string;
  color: string;
}

type EstadisticaAccion = 'satiety' | 'happiness' | 'energy' | 'hygiene' | 'health' | 'experience';

interface EfectoAccionUi {
  tipo: EstadisticaAccion;
  valor: number;
}

interface OpcionAccionUi {
  id: string;
  label: string;
  detalle: string;
  icon: string;
  mensaje: string;
  efectos: EfectoAccionUi[];
}

interface ObjetivoEvolucion {
  etapa: string;
  label: string;
  horas: number;
  nivel: number;
  cuidado: number;
}

type Habitacion = 'salon' | 'cocina' | 'dormitorio' | 'dormitorioNoche' | 'bano' | 'patio';
type TipoMinijuego = 'estrellas' | 'cartas';
type TipoObjetoMinijuego = 'estrella' | 'obstaculo' | 'corazon';
type TipoCartaMinijuego = 'estrella' | 'fresa' | 'pelota' | 'regalo';

interface ObjetoMinijuego {
  id: number;
  tipo: TipoObjetoMinijuego;
  x: number;
  y: number;
  velocidad: number;
}

interface CartaMinijuego {
  id: number;
  tipo: TipoCartaMinijuego;
  imagen: string;
  descubierta: boolean;
  emparejada: boolean;
}

@Component({
  selector: 'app-inicio',
  imports: [ReactiveFormsModule],
  templateUrl: './inicio.html',
  styleUrl: './inicio.scss',
})
export class InicioPage implements OnInit, OnDestroy {
  private static readonly SOCIAL_POLL_MS = 5000;
  private static readonly MINIGAME_DURATION_SECONDS = 30;
  private static readonly MINIGAME_REWARD_SCORE = 30;
  private static readonly MINIGAME_TICK_MS = 50;
  private static readonly MINIGAME_SPAWN_MS = 650;
  private static readonly MINIGAME_HITBOX_TOP = 81;
  private static readonly MINIGAME_HITBOX_BOTTOM = 94;
  private static readonly MINIGAME_HITBOX_X: Record<TipoObjetoMinijuego, number> = {
    estrella: 5.4,
    corazon: 5.8,
    obstaculo: 6.2,
  };
  private static readonly CARD_PAIR_COUNT = 4;
  private static readonly CARD_BACK_IMAGE = '/assets/images/minijuegos/thumbs/cartas/reversoCarta.png';
  private static readonly CARD_REWARD_OPTION = 'hide';
  private static readonly CARD_TYPES: { tipo: TipoCartaMinijuego; imagen: string }[] = [
    { tipo: 'estrella', imagen: '/assets/images/minijuegos/thumbs/cartas/cartaEstrella.png' },
    { tipo: 'fresa', imagen: '/assets/images/minijuegos/thumbs/cartas/cartaFresa.png' },
    { tipo: 'pelota', imagen: '/assets/images/minijuegos/thumbs/cartas/cartaPelota.png' },
    { tipo: 'regalo', imagen: '/assets/images/minijuegos/thumbs/cartas/cartaRegalo.png' },
  ];
  private static readonly ROOM_STORAGE_PREFIX = 'pixelpet.room.';
  private static readonly STAGE_STORAGE_PREFIX = 'pixelpet.stage.';
  private static readonly STAGE_ORDER = ['EGG', 'BABY', 'CHILD', 'TEEN', 'ADULT', 'ELDER'];
  private static readonly EVOLUTION_TARGETS: ObjetivoEvolucion[] = [
    { etapa: 'CHILD', label: 'Pequeña', horas: 6, nivel: 2, cuidado: 40 },
    { etapa: 'TEEN', label: 'Joven', horas: 24, nivel: 3, cuidado: 45 },
    { etapa: 'ADULT', label: 'Adulta', horas: 48, nivel: 5, cuidado: 50 },
    { etapa: 'ELDER', label: 'Veterana', horas: 168, nivel: 8, cuidado: 55 },
  ];

  private readonly fb = inject(NonNullableFormBuilder);
  private readonly route = inject(ActivatedRoute);
  protected readonly autenticacionService = inject(AutenticacionService);
  private readonly amistadService = inject(AmistadService);
  private readonly mascotaService = inject(MascotaService);
  private readonly inventarioService = inject(InventarioService);
  private readonly logroService = inject(LogroService);
  private readonly notificacionesSocialesService = inject(NotificacionesSocialesService);
  private readonly rutinaDiariaService = inject(RutinaDiariaService);
  private mensajeTimeoutId: number | null = null;
  private notificacionTimeoutId: number | null = null;
  private evolucionTimeoutId: number | null = null;
  private animacionTimeoutId: number | null = null;
  private edadIntervalId: number | null = null;
  private socialIntervalId: number | null = null;
  private minijuegoLoopId: number | null = null;
  private minijuegoSpawnId: number | null = null;
  private minijuegoTimerId: number | null = null;
  private minijuegoObjetoId = 0;
  private cartasTimeoutId: number | null = null;
  private routeSubscription: Subscription | null = null;
  private abrirAmigosPendiente = false;
  private abrirRutinasPendiente = false;
  private abrirLogrosPendiente = false;
  private readonly solicitudesConocidas = new Set<string>();
  private readonly amigosConocidos = new Set<string>();
  private amigosInicializados = false;

  protected readonly mascota = signal<RespuestaMascota | null>(null);
  protected readonly cargandoMascota = signal(true);
  protected readonly guardandoMascota = signal(false);
  protected readonly editandoNombre = signal(false);
  protected readonly menuAbierto = signal(false);
  protected readonly submenuAccion = signal<AccionMascota | null>(null);
  protected readonly inventarioAbierto = signal(false);
  protected readonly logrosAbierto = signal(false);
  protected readonly rutinasAbierto = signal(false);
  protected readonly amigosAbierto = signal(false);
  protected readonly minijuegoAbierto = signal(false);
  protected readonly inventario = signal<RespuestaObjetoInventario[]>([]);
  protected readonly cargandoInventario = signal(false);
  protected readonly objetoEnUso = signal<string | null>(null);
  protected readonly logros = signal<RespuestaProgresoLogro[]>([]);
  protected readonly cargandoLogros = signal(false);
  protected readonly logroReclamando = signal<string | null>(null);
  protected readonly rutinaDiaria = signal<RespuestaRutinaDiaria | null>(null);
  protected readonly cargandoRutina = signal(false);
  protected readonly reclamandoRutina = signal(false);
  protected readonly amigos = signal<RespuestaAmigo[]>([]);
  protected readonly solicitudesRecibidas = signal<RespuestaSolicitudAmistad[]>([]);
  protected readonly solicitudesEnviadas = signal<RespuestaSolicitudAmistad[]>([]);
  protected readonly cargandoAmigos = signal(false);
  protected readonly enviandoSolicitudAmistad = signal(false);
  protected readonly solicitudAmistadEnProceso = signal<string | null>(null);
  protected readonly amigoGestionEnProceso = signal<string | null>(null);
  protected readonly perfilAmigo = signal<RespuestaPerfilAmigo | null>(null);
  protected readonly cargandoPerfilAmigo = signal(false);
  protected readonly habitacionActual = signal<Habitacion>('salon');
  protected readonly accionEnCurso = signal<AccionMascota | null>(null);
  protected readonly animacionMascota = signal('');
  protected readonly efectoMascota = signal('');
  protected readonly error = signal('');
  protected readonly mensaje = signal('');
  protected readonly notificacionSocial = signal('');
  protected readonly evolucionMensaje = signal('');
  protected readonly evolucionEtapa = signal('');
  protected readonly ahoraMs = signal(Date.now());
  protected readonly amigosNuevos = signal<RespuestaAmigo[]>([]);
  protected readonly minijuegoActual = signal<TipoMinijuego | null>(null);
  protected readonly minijuegoActivo = signal(false);
  protected readonly minijuegoTerminado = signal(false);
  protected readonly minijuegoObjetos = signal<ObjetoMinijuego[]>([]);
  protected readonly minijuegoJugadorX = signal(50);
  protected readonly minijuegoPuntos = signal(0);
  protected readonly minijuegoVidas = signal(3);
  protected readonly minijuegoTiempo = signal(InicioPage.MINIGAME_DURATION_SECONDS);
  protected readonly minijuegoResultado = signal('');
  protected readonly minijuegoRecompensando = signal(false);
  protected readonly minijuegoRecompensaAplicada = signal(false);
  protected readonly cartasMinijuego = signal<CartaMinijuego[]>([]);
  protected readonly cartasSeleccionadas = signal<number[]>([]);
  protected readonly cartasIntentos = signal(0);
  protected readonly cartasParejas = signal(0);
  protected readonly cartasBloqueadas = signal(false);
  protected readonly cartasTerminado = signal(false);
  protected readonly cartasResultado = signal('');

  protected readonly notificacionesSociales = computed(() => {
    return this.solicitudesRecibidas().length + this.amigosNuevos().length;
  });

  protected readonly logrosPendientes = computed(() => {
    return this.logros().filter((logro) => logro.unlocked && !logro.claimed).length;
  });

  protected readonly acciones: AccionUi[] = [
    { accion: 'feed', label: 'Comer', icon: 'bi-egg-fried', color: 'action-feed' },
    { accion: 'play', label: 'Jugar', icon: 'bi-joystick', color: 'action-play' },
    { accion: 'sleep', label: 'Dormir', icon: 'bi-moon-stars', color: 'action-sleep' },
    { accion: 'wake-up', label: 'Despertar', icon: 'bi-brightness-high', color: 'action-wake' },
    { accion: 'clean', label: 'Limpiar', icon: 'bi-droplet', color: 'action-clean' },
    { accion: 'heal', label: 'Curar', icon: 'bi-heart-pulse', color: 'action-heal' },
    { accion: 'train', label: 'Entrenar', icon: 'bi-lightning-charge', color: 'action-train' },
  ];

  protected readonly opcionesPorAccion: Record<AccionMascota, OpcionAccionUi[]> = {
    feed: [
      {
        id: 'apple',
        label: 'Manzana',
        detalle: 'Algo ligero y sano.',
        icon: 'bi-apple',
        mensaje: 'Ha comido una manzana.',
        efectos: [
          { tipo: 'satiety', valor: 16 },
          { tipo: 'happiness', valor: 2 },
          { tipo: 'health', valor: 2 },
        ],
      },
      {
        id: 'water',
        label: 'Agua',
        detalle: 'Un vaso fresquito.',
        icon: 'bi-cup-straw',
        mensaje: 'Ha bebido agua.',
        efectos: [
          { tipo: 'satiety', valor: 4 },
          { tipo: 'happiness', valor: 1 },
          { tipo: 'hygiene', valor: 3 },
          { tipo: 'health', valor: 5 },
        ],
      },
      {
        id: 'soup',
        label: 'Sopa',
        detalle: 'Comida calentita.',
        icon: 'bi-bowl-hot-fill',
        mensaje: 'Ha tomado sopa.',
        efectos: [
          { tipo: 'satiety', valor: 24 },
          { tipo: 'happiness', valor: 2 },
          { tipo: 'energy', valor: 2 },
          { tipo: 'health', valor: 8 },
        ],
      },
      {
        id: 'cookie',
        label: 'Galleta',
        detalle: 'Un premio pequeño.',
        icon: 'bi-cookie',
        mensaje: 'Ha comido una galleta.',
        efectos: [
          { tipo: 'satiety', valor: 8 },
          { tipo: 'happiness', valor: 10 },
          { tipo: 'energy', valor: -2 },
          { tipo: 'hygiene', valor: -1 },
          { tipo: 'health', valor: -2 },
        ],
      },
    ],
    play: [
      {
        id: 'ball',
        label: 'Pelota',
        detalle: 'Rebotar un rato.',
        icon: 'bi-circle-fill',
        mensaje: 'Ha jugado con la pelota.',
        efectos: [
          { tipo: 'satiety', valor: -10 },
          { tipo: 'happiness', valor: 22 },
          { tipo: 'energy', valor: -14 },
          { tipo: 'hygiene', valor: -5 },
          { tipo: 'experience', valor: 8 },
        ],
      },
      {
        id: 'dance',
        label: 'Baile',
        detalle: 'Moverse al ritmo.',
        icon: 'bi-music-note-beamed',
        mensaje: 'Ha bailado contigo.',
        efectos: [
          { tipo: 'satiety', valor: -8 },
          { tipo: 'happiness', valor: 18 },
          { tipo: 'energy', valor: -16 },
          { tipo: 'hygiene', valor: -3 },
          { tipo: 'experience', valor: 10 },
        ],
      },
      {
        id: 'hide',
        label: 'Escondite',
        detalle: 'Buscar y encontrar.',
        icon: 'bi-eye-fill',
        mensaje: 'Ha jugado al escondite.',
        efectos: [
          { tipo: 'satiety', valor: -6 },
          { tipo: 'happiness', valor: 14 },
          { tipo: 'energy', valor: -10 },
          { tipo: 'hygiene', valor: -2 },
          { tipo: 'experience', valor: 7 },
        ],
      },
      {
        id: 'stars',
        label: 'Burbujas',
        detalle: 'Juego suave.',
        icon: 'bi-stars',
        mensaje: 'Ha jugado con burbujas.',
        efectos: [
          { tipo: 'satiety', valor: -4 },
          { tipo: 'happiness', valor: 12 },
          { tipo: 'energy', valor: -6 },
          { tipo: 'health', valor: 1 },
          { tipo: 'experience', valor: 5 },
        ],
      },
    ],
    sleep: [
      {
        id: 'nap',
        label: 'Siesta',
        detalle: 'Descanso corto.',
        icon: 'bi-cloud-moon-fill',
        mensaje: 'Ha echado una siesta.',
        efectos: [
          { tipo: 'satiety', valor: -2 },
          { tipo: 'happiness', valor: 1 },
          { tipo: 'energy', valor: 14 },
          { tipo: 'health', valor: 2 },
        ],
      },
      {
        id: 'bed',
        label: 'Cama',
        detalle: 'Dormir en la cama.',
        icon: 'bi-moon-stars-fill',
        mensaje: 'Se ha dormido en la cama.',
        efectos: [
          { tipo: 'energy', valor: 22 },
          { tipo: 'health', valor: 4 },
        ],
      },
      {
        id: 'blanket',
        label: 'Manta',
        detalle: 'Bien arropada.',
        icon: 'bi-square-fill',
        mensaje: 'Se ha tapado con la manta.',
        efectos: [
          { tipo: 'happiness', valor: 2 },
          { tipo: 'energy', valor: 18 },
          { tipo: 'health', valor: 3 },
        ],
      },
    ],
    'wake-up': [
      {
        id: 'curtains',
        label: 'Cortinas',
        detalle: 'Entra la luz.',
        icon: 'bi-brightness-high-fill',
        mensaje: 'Se ha despertado con la luz.',
        efectos: [
          { tipo: 'satiety', valor: -2 },
          { tipo: 'happiness', valor: 3 },
          { tipo: 'energy', valor: -2 },
        ],
      },
      {
        id: 'pet',
        label: 'Caricia',
        detalle: 'Despertar suave.',
        icon: 'bi-hand-index-thumb-fill',
        mensaje: 'Se ha despertado contenta.',
        efectos: [{ tipo: 'happiness', valor: 8 }],
      },
      {
        id: 'music',
        label: 'Música',
        detalle: 'Una melodia alegre.',
        icon: 'bi-music-note',
        mensaje: 'Se ha despertado con musica.',
        efectos: [
          { tipo: 'satiety', valor: -1 },
          { tipo: 'happiness', valor: 6 },
          { tipo: 'energy', valor: -1 },
        ],
      },
    ],
    clean: [
      {
        id: 'shower',
        label: 'Ducha',
        detalle: 'Agua y espuma.',
        icon: 'bi-droplet-fill',
        mensaje: 'Se ha duchado.',
        efectos: [
          { tipo: 'happiness', valor: 4 },
          { tipo: 'energy', valor: -3 },
          { tipo: 'hygiene', valor: 30 },
        ],
      },
      {
        id: 'brush',
        label: 'Cepillo',
        detalle: 'Pelo ordenado.',
        icon: 'bi-brush-fill',
        mensaje: 'Ha quedado bien cepillada.',
        efectos: [
          { tipo: 'happiness', valor: 5 },
          { tipo: 'energy', valor: -1 },
          { tipo: 'hygiene', valor: 18 },
        ],
      },
      {
        id: 'towel',
        label: 'Toalla',
        detalle: 'Secado rapido.',
        icon: 'bi-wind',
        mensaje: 'Se ha secado con la toalla.',
        efectos: [
          { tipo: 'happiness', valor: 2 },
          { tipo: 'hygiene', valor: 12 },
          { tipo: 'health', valor: 1 },
        ],
      },
    ],
    heal: [
      {
        id: 'medicine',
        label: 'Medicina',
        detalle: 'Cuidado basico.',
        icon: 'bi-capsule-pill',
        mensaje: 'Ha tomado medicina.',
        efectos: [
          { tipo: 'happiness', valor: -2 },
          { tipo: 'energy', valor: -2 },
          { tipo: 'health', valor: 32 },
        ],
      },
      {
        id: 'check',
        label: 'Revisión',
        detalle: 'Mirar como esta.',
        icon: 'bi-clipboard2-pulse-fill',
        mensaje: 'Revisión completada.',
        efectos: [
          { tipo: 'happiness', valor: 2 },
          { tipo: 'health', valor: 15 },
        ],
      },
      {
        id: 'rest',
        label: 'Reposo',
        detalle: 'Tranquilidad.',
        icon: 'bi-heart-pulse-fill',
        mensaje: 'Ha descansado para curarse.',
        efectos: [
          { tipo: 'happiness', valor: 3 },
          { tipo: 'energy', valor: 10 },
          { tipo: 'health', valor: 12 },
        ],
      },
    ],
    train: [
      {
        id: 'jump',
        label: 'Saltos',
        detalle: 'Practica energia.',
        icon: 'bi-arrow-up-circle-fill',
        mensaje: 'Ha entrenado saltos.',
        efectos: [
          { tipo: 'satiety', valor: -10 },
          { tipo: 'happiness', valor: 4 },
          { tipo: 'energy', valor: -18 },
          { tipo: 'hygiene', valor: -5 },
          { tipo: 'experience', valor: 16 },
        ],
      },
      {
        id: 'run',
        label: 'Carrera',
        detalle: 'Un sprint corto.',
        icon: 'bi-lightning-charge-fill',
        mensaje: 'Ha hecho una carrera.',
        efectos: [
          { tipo: 'satiety', valor: -14 },
          { tipo: 'happiness', valor: 6 },
          { tipo: 'energy', valor: -24 },
          { tipo: 'hygiene', valor: -10 },
          { tipo: 'experience', valor: 22 },
        ],
      },
      {
        id: 'trick',
        label: 'Truco',
        detalle: 'Aprender algo nuevo.',
        icon: 'bi-magic',
        mensaje: 'Ha practicado un truco.',
        efectos: [
          { tipo: 'satiety', valor: -8 },
          { tipo: 'happiness', valor: 10 },
          { tipo: 'energy', valor: -12 },
          { tipo: 'hygiene', valor: -3 },
          { tipo: 'experience', valor: 18 },
        ],
      },
    ],
  };

  protected readonly crearForm = this.fb.group({
    name: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(80)]],
  });

  protected readonly editarForm = this.fb.group({
    name: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(80)]],
  });

  protected readonly amigoForm = this.fb.group({
    friendCode: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(16)]],
  });

  protected readonly estadisticas = computed(() => {
    const mascota = this.mascota();
    if (!mascota) {
      return [];
    }

    return [
      { label: 'Saciedad', value: mascota.satiety, icon: 'bi-egg-fried', tone: 'tone-satiety' },
      { label: 'Felicidad', value: mascota.happiness, icon: 'bi-emoji-smile', tone: 'tone-happiness' },
      { label: 'Energía', value: mascota.energy, icon: 'bi-lightning-charge', tone: 'tone-energy' },
      { label: 'Higiene', value: mascota.hygiene, icon: 'bi-stars', tone: 'tone-hygiene' },
      { label: 'Salud', value: mascota.health, icon: 'bi-heart-pulse', tone: 'tone-health' },
    ];
  });

  protected readonly tituloPantalla = computed(() => {
    if (this.editandoNombre()) {
      return 'NOMBRE';
    }
    const submenuAccion = this.submenuAccion();
    if (submenuAccion) {
      return this.acciones.find((accion) => accion.accion === submenuAccion)?.label.toUpperCase() ?? 'MENU';
    }
    if (this.menuAbierto()) {
      return 'MENU';
    }
    if (!this.cargandoMascota() && !this.mascota()) {
      return 'NUEVA';
    }

    return this.autenticacionService.usuarioActual()?.username || 'JUGADOR';
  });

  protected readonly edadMascota = computed(() => {
    const birthDate = this.mascota()?.birthDate;
    if (!birthDate) {
      return '0m';
    }

    return this.formatearEdad(birthDate);
  });

  protected readonly mediaCuidados = computed(() => {
    const mascota = this.mascota();
    if (!mascota) {
      return 0;
    }

    return Math.floor(
      (mascota.satiety + mascota.happiness + mascota.energy + mascota.hygiene + mascota.health) / 5
    );
  });

  protected readonly siguienteEvolucion = computed(() => {
    const mascota = this.mascota();
    if (!mascota?.alive) {
      return null;
    }

    const etapaActual = this.indiceEtapa(mascota.stage);
    return InicioPage.EVOLUTION_TARGETS.find((target) => this.indiceEtapa(target.etapa) > etapaActual) ?? null;
  });

  protected readonly progresoSiguienteEvolucion = computed(() => {
    const mascota = this.mascota();
    const objetivo = this.siguienteEvolucion();
    if (!mascota || !objetivo) {
      return 100;
    }

    const progresoEdad = (this.edadHorasMascota(mascota) / objetivo.horas) * 100;
    const progresoNivel = (mascota.level / objetivo.nivel) * 100;
    const progresoCuidado = (this.mediaCuidados() / objetivo.cuidado) * 100;

    return Math.min(100, Math.floor(Math.min(progresoEdad, progresoNivel, progresoCuidado)));
  });

  protected readonly requisitosSiguienteEvolucion = computed(() => {
    const mascota = this.mascota();
    const objetivo = this.siguienteEvolucion();
    if (!mascota || !objetivo) {
      return [];
    }

    return [
      `Edad ${this.formatearHorasObjetivo(Math.min(this.edadHorasMascota(mascota), objetivo.horas))}/${this.formatearHorasObjetivo(objetivo.horas)}`,
      `Nivel ${Math.min(mascota.level, objetivo.nivel)}/${objetivo.nivel}`,
      `Cuidados ${Math.min(this.mediaCuidados(), objetivo.cuidado)}/${objetivo.cuidado}`,
    ];
  });

  protected readonly progresoTiempoMinijuego = computed(() => {
    return Math.max(0, Math.floor((this.minijuegoTiempo() / InicioPage.MINIGAME_DURATION_SECONDS) * 100));
  });

  protected readonly textoRecompensaMinijuego = computed(() => {
    if (this.minijuegoPuntos() < InicioPage.MINIGAME_REWARD_SCORE) {
      return `Necesitas ${InicioPage.MINIGAME_REWARD_SCORE} puntos para premio.`;
    }

    return 'Premio: Felicidad +12, Salud +1 y EXP +5.';
  });

  protected readonly progresoCartasMinijuego = computed(() => {
    return Math.floor((this.cartasParejas() / InicioPage.CARD_PAIR_COUNT) * 100);
  });

  protected readonly textoRecompensaCartas = computed(() => {
    if (!this.cartasTerminado()) {
      return 'Encuentra las 4 parejas para ganar el premio.';
    }

    return 'Premio: Felicidad +14 y EXP +7.';
  });

  ngOnInit(): void {
    this.edadIntervalId = window.setInterval(() => this.ahoraMs.set(Date.now()), 60000);
    this.routeSubscription = this.route.queryParamMap.subscribe((params) => {
      const panel = params.get('panel');
      if (panel !== 'amigos' && panel !== 'rutinas' && panel !== 'logros') {
        this.abrirAmigosPendiente = false;
        this.abrirRutinasPendiente = false;
        this.abrirLogrosPendiente = false;
        return;
      }

      if (this.mascota()) {
        if (panel === 'amigos') {
          this.abrirAmigosDesdeNotificaciones();
        } else if (panel === 'rutinas') {
          this.abrirRutinasDesdeNotificaciones();
        } else {
          this.abrirLogrosDesdeNotificaciones();
        }
        return;
      }

      this.abrirAmigosPendiente = panel === 'amigos';
      this.abrirRutinasPendiente = panel === 'rutinas';
      this.abrirLogrosPendiente = panel === 'logros';
    });

    this.autenticacionService.cargarUsuarioActual().subscribe({
      next: () => this.cargarMascota(),
      error: () => {
        this.error.set('No se pudo cargar la sesión actual.');
        this.cargandoMascota.set(false);
      },
    });
  }

  ngOnDestroy(): void {
    this.limpiarTemporizadorMensaje();
    this.limpiarTemporizadorNotificacion();
    this.limpiarTemporizadorEvolucion();
    this.limpiarTemporizadorAnimacion();
    this.limpiarTemporizadorEdad();
    this.limpiarTemporizadorSocial();
    this.detenerMinijuego();
    this.routeSubscription?.unsubscribe();
  }

  @HostListener('window:keydown', ['$event'])
  protected controlarMinijuegoTeclado(event: KeyboardEvent): void {
    if (this.minijuegoActual() !== 'estrellas' || !this.minijuegoActivo()) {
      return;
    }

    if (event.key === 'ArrowLeft' || event.key.toLowerCase() === 'a') {
      event.preventDefault();
      this.moverMinijuego('izquierda');
    }

    if (event.key === 'ArrowRight' || event.key.toLowerCase() === 'd') {
      event.preventDefault();
      this.moverMinijuego('derecha');
    }
  }

  protected cerrarSesion(): void {
    this.autenticacionService.cerrarSesion();
  }

  protected crearMascota(): void {
    this.limpiarFeedback();

    if (this.crearForm.invalid) {
      this.crearForm.markAllAsTouched();
      return;
    }

    this.guardandoMascota.set(true);
    this.mascotaService.crear({
      ...this.crearForm.getRawValue(),
      species: this.autenticacionService.obtenerMascotaPreferida() ?? 'DOG',
    }).subscribe({
      next: (mascota) => {
        this.actualizarMascotaLocal(mascota, false);
        this.editarForm.setValue({ name: mascota.name });
        this.crearForm.reset();
        this.menuAbierto.set(false);
        this.inventarioAbierto.set(false);
        this.logrosAbierto.set(false);
        this.rutinasAbierto.set(false);
        this.amigosAbierto.set(false);
        this.minijuegoAbierto.set(false);
        this.establecerHabitacion(this.habitacionInicialMascota(mascota));
        this.mostrarMensajeTemporal('Mascota creada.');
        this.cargarInventario();
        this.cargarLogros();
        this.cargarRutinaDiaria();
        this.iniciarNotificacionesSociales();
        this.abrirAmigosSiPendiente();
        this.guardandoMascota.set(false);
      },
      error: (error: unknown) => {
        this.mostrarError(this.obtenerMensajeError(error, 'No se pudo crear la mascota.'));
        this.guardandoMascota.set(false);
      },
    });
  }

  protected activarEdicion(): void {
    const mascota = this.mascota();
    if (!mascota) {
      return;
    }

    this.editarForm.setValue({ name: mascota.name });
    this.menuAbierto.set(false);
    this.editandoNombre.set(true);
    this.limpiarFeedback();
  }

  protected cancelarEdicion(): void {
    this.editandoNombre.set(false);
    this.error.set('');
  }

  protected abrirMenu(): void {
    if (!this.mascota() || this.editandoNombre()) {
      return;
    }

    this.menuAbierto.set(true);
    this.submenuAccion.set(null);
    this.inventarioAbierto.set(false);
    this.logrosAbierto.set(false);
    this.rutinasAbierto.set(false);
    this.amigosAbierto.set(false);
    this.minijuegoAbierto.set(false);
    this.detenerMinijuego();
    this.limpiarFeedback();
    this.cargarInventario();
    this.cargarLogros();
    this.cargarRutinaDiaria();
    this.cargarAmistades();
  }

  protected cerrarMenu(): void {
    this.menuAbierto.set(false);
    this.submenuAccion.set(null);
    this.inventarioAbierto.set(false);
    this.logrosAbierto.set(false);
    this.rutinasAbierto.set(false);
    this.amigosAbierto.set(false);
    this.minijuegoAbierto.set(false);
    this.detenerMinijuego();
  }

  protected alternarMenu(): void {
    if (this.menuAbierto()) {
      this.cerrarMenu();
      return;
    }

    this.abrirMenu();
  }

  protected abrirInventario(): void {
    this.submenuAccion.set(null);
    this.inventarioAbierto.set(true);
    this.logrosAbierto.set(false);
    this.rutinasAbierto.set(false);
    this.amigosAbierto.set(false);
    this.minijuegoAbierto.set(false);
    this.detenerMinijuego();
    this.cargarInventario();
  }

  protected abrirLogros(): void {
    this.submenuAccion.set(null);
    this.logrosAbierto.set(true);
    this.inventarioAbierto.set(false);
    this.rutinasAbierto.set(false);
    this.amigosAbierto.set(false);
    this.minijuegoAbierto.set(false);
    this.detenerMinijuego();
    this.cargarLogros();
  }

  protected abrirRutinas(): void {
    this.submenuAccion.set(null);
    this.rutinasAbierto.set(true);
    this.inventarioAbierto.set(false);
    this.logrosAbierto.set(false);
    this.amigosAbierto.set(false);
    this.minijuegoAbierto.set(false);
    this.detenerMinijuego();
    this.cargarRutinaDiaria();
  }

  protected abrirAmigos(): void {
    this.submenuAccion.set(null);
    this.amigosAbierto.set(true);
    this.inventarioAbierto.set(false);
    this.logrosAbierto.set(false);
    this.rutinasAbierto.set(false);
    this.minijuegoAbierto.set(false);
    this.detenerMinijuego();
    this.cargarAmistades();
  }

  protected abrirMinijuego(): void {
    if (this.accionDeshabilitada('play')) {
      return;
    }

    this.submenuAccion.set(null);
    this.menuAbierto.set(false);
    this.minijuegoAbierto.set(true);
    this.minijuegoActual.set(null);
    this.inventarioAbierto.set(false);
    this.logrosAbierto.set(false);
    this.rutinasAbierto.set(false);
    this.amigosAbierto.set(false);
    this.detenerMinijuego();
    this.limpiarFeedback();
  }

  protected seleccionarMinijuego(tipo: TipoMinijuego): void {
    if (this.accionDeshabilitada('play')) {
      return;
    }

    this.minijuegoActual.set(tipo);
    this.limpiarFeedback();

    if (tipo === 'estrellas') {
      this.establecerHabitacion('patio');
      this.prepararMinijuego();
      return;
    }

    this.prepararCartas();
  }

  protected volverASeleccionMinijuego(): void {
    this.detenerMinijuego();
    this.minijuegoActual.set(null);
    this.prepararMinijuego();
    this.limpiarCartas();
  }

  protected cerrarMinijuego(): void {
    this.minijuegoAbierto.set(false);
    this.minijuegoActual.set(null);
    this.detenerMinijuego();
    this.minijuegoActivo.set(false);
    this.minijuegoObjetos.set([]);
    this.minijuegoResultado.set('');
    this.limpiarCartas();
  }

  protected iniciarMinijuego(): void {
    if (
      this.minijuegoActual() !== 'estrellas' ||
      this.minijuegoActivo() ||
      this.minijuegoRecompensando() ||
      this.accionDeshabilitada('play')
    ) {
      return;
    }

    this.detenerMinijuego();
    this.minijuegoActivo.set(true);
    this.minijuegoTerminado.set(false);
    this.minijuegoPuntos.set(0);
    this.minijuegoVidas.set(3);
    this.minijuegoTiempo.set(InicioPage.MINIGAME_DURATION_SECONDS);
    this.minijuegoObjetos.set([]);
    this.minijuegoJugadorX.set(50);
    this.minijuegoResultado.set('');
    this.minijuegoRecompensaAplicada.set(false);
    this.limpiarFeedback();

    this.minijuegoLoopId = window.setInterval(() => this.actualizarMinijuego(), InicioPage.MINIGAME_TICK_MS);
    this.minijuegoSpawnId = window.setInterval(() => this.crearObjetoMinijuego(), InicioPage.MINIGAME_SPAWN_MS);
    this.minijuegoTimerId = window.setInterval(() => {
      this.minijuegoTiempo.update((tiempo) => Math.max(0, tiempo - 1));
      if (this.minijuegoTiempo() <= 0) {
        this.finalizarMinijuego('Tiempo terminado.');
      }
    }, 1000);
    this.crearObjetoMinijuego();
  }

  protected moverMinijuego(direccion: 'izquierda' | 'derecha'): void {
    if (this.minijuegoActual() !== 'estrellas') {
      return;
    }

    const delta = direccion === 'izquierda' ? -10 : 10;
    this.minijuegoJugadorX.update((posicion) => this.limitarMinijuego(posicion + delta, 8, 92));
  }

  protected moverMinijuegoPuntero(event: PointerEvent): void {
    if (this.minijuegoActual() !== 'estrellas' || !this.minijuegoActivo()) {
      return;
    }

    const elemento = event.currentTarget as HTMLElement | null;
    if (!elemento) {
      return;
    }

    const rect = elemento.getBoundingClientRect();
    const posicion = ((event.clientX - rect.left) / rect.width) * 100;
    this.minijuegoJugadorX.set(this.limitarMinijuego(posicion, 8, 92));
  }

  protected spriteObjetoMinijuego(tipo: TipoObjetoMinijuego): string {
    const sprites: Record<TipoObjetoMinijuego, string> = {
      estrella: '/assets/images/minijuegos/thumbs/estrella.png',
      obstaculo: '/assets/images/minijuegos/thumbs/obstaculo.png',
      corazon: '/assets/images/minijuegos/thumbs/corazon.png',
    };

    return sprites[tipo];
  }

  protected reversoCartaMinijuego(): string {
    return InicioPage.CARD_BACK_IMAGE;
  }

  protected nombreCartaMinijuego(tipo: TipoCartaMinijuego): string {
    const nombres: Record<TipoCartaMinijuego, string> = {
      estrella: 'Estrella',
      fresa: 'Fresa',
      pelota: 'Pelota',
      regalo: 'Regalo',
    };

    return nombres[tipo];
  }

  protected cartaMinijuegoDeshabilitada(carta: CartaMinijuego): boolean {
    return (
      this.cartasBloqueadas() ||
      this.cartasTerminado() ||
      this.minijuegoRecompensando() ||
      carta.descubierta ||
      carta.emparejada
    );
  }

  protected girarCartaMinijuego(carta: CartaMinijuego): void {
    if (this.minijuegoActual() !== 'cartas' || this.cartaMinijuegoDeshabilitada(carta)) {
      return;
    }

    const cartasDescubiertas = this.cartasMinijuego().map((actual) =>
      actual.id === carta.id ? { ...actual, descubierta: true } : actual,
    );
    const seleccionadas = [...this.cartasSeleccionadas(), carta.id];

    this.cartasMinijuego.set(cartasDescubiertas);
    this.cartasSeleccionadas.set(seleccionadas);

    if (seleccionadas.length < 2) {
      return;
    }

    this.cartasIntentos.update((intentos) => intentos + 1);
    this.cartasBloqueadas.set(true);

    const [primera, segunda] = seleccionadas.map((id) => cartasDescubiertas.find((actual) => actual.id === id));
    if (!primera || !segunda) {
      this.cartasSeleccionadas.set([]);
      this.cartasBloqueadas.set(false);
      return;
    }

    if (primera.tipo === segunda.tipo) {
      this.cartasMinijuego.set(
        cartasDescubiertas.map((actual) =>
          seleccionadas.includes(actual.id) ? { ...actual, emparejada: true } : actual,
        ),
      );
      this.cartasSeleccionadas.set([]);
      this.cartasBloqueadas.set(false);
      const parejas = this.cartasParejas() + 1;
      this.cartasParejas.set(parejas);

      if (parejas >= InicioPage.CARD_PAIR_COUNT) {
        this.finalizarCartasMinijuego();
      }
      return;
    }

    this.cartasTimeoutId = window.setTimeout(() => {
      this.cartasMinijuego.update((cartas) =>
        cartas.map((actual) =>
          seleccionadas.includes(actual.id) ? { ...actual, descubierta: false } : actual,
        ),
      );
      this.cartasSeleccionadas.set([]);
      this.cartasBloqueadas.set(false);
      this.cartasTimeoutId = null;
    }, 760);
  }

  protected reiniciarCartasMinijuego(): void {
    if (this.minijuegoRecompensando()) {
      return;
    }

    this.prepararCartas();
  }

  protected minijuegoMascotaImagen(): string {
    const species = this.prefijoSpriteMascota(this.mascota()?.species);
    return `/assets/images/pets/thumbs/${species}Bebe.png`;
  }

  protected abrirAmigosDesdeNotificaciones(): void {
    if (!this.mascota() || this.editandoNombre()) {
      return;
    }

    this.menuAbierto.set(true);
    this.submenuAccion.set(null);
    this.inventarioAbierto.set(false);
    this.logrosAbierto.set(false);
    this.rutinasAbierto.set(false);
    this.amigosAbierto.set(true);
    this.minijuegoAbierto.set(false);
    this.detenerMinijuego();
    this.actualizarAmigosNuevos([]);
    this.cargarAmistades();
  }

  protected abrirRutinasDesdeNotificaciones(): void {
    if (!this.mascota() || this.editandoNombre()) {
      return;
    }

    this.menuAbierto.set(true);
    this.submenuAccion.set(null);
    this.inventarioAbierto.set(false);
    this.logrosAbierto.set(false);
    this.rutinasAbierto.set(true);
    this.amigosAbierto.set(false);
    this.minijuegoAbierto.set(false);
    this.detenerMinijuego();
    this.cargarRutinaDiaria();
  }

  protected abrirLogrosDesdeNotificaciones(): void {
    if (!this.mascota() || this.editandoNombre()) {
      return;
    }

    this.menuAbierto.set(true);
    this.submenuAccion.set(null);
    this.inventarioAbierto.set(false);
    this.logrosAbierto.set(true);
    this.rutinasAbierto.set(false);
    this.amigosAbierto.set(false);
    this.minijuegoAbierto.set(false);
    this.detenerMinijuego();
    this.cargarLogros();
  }

  protected reclamarLogro(logro: RespuestaProgresoLogro): void {
    if (!logro.unlocked || logro.claimed || this.logroReclamando()) {
      return;
    }

    this.limpiarFeedback();
    this.logroReclamando.set(logro.achievement.id);

    this.logroService.reclamar(logro.achievement.id).subscribe({
      next: (logroActualizado) => {
        this.logros.update((logros) => this.ordenarLogros(logros.map((item) =>
          item.achievement.id === logroActualizado.achievement.id ? logroActualizado : item
        )));
        this.notificacionesSocialesService.actualizarLogrosCompletados(this.logros());
        this.cargarInventario();
        this.mostrarMensajeTemporal(`Recompensa: ${this.textoRecompensa(logroActualizado)}.`);
        this.logroReclamando.set(null);
      },
      error: (error: unknown) => {
        this.mostrarError(this.obtenerMensajeError(error, 'No se pudo reclamar el logro.'));
        this.logroReclamando.set(null);
      },
    });
  }

  protected reclamarRutinaDiaria(): void {
    const rutina = this.rutinaDiaria();
    if (!rutina?.readyToClaim || rutina.rewardClaimed || this.reclamandoRutina()) {
      return;
    }

    this.limpiarFeedback();
    this.reclamandoRutina.set(true);
    this.rutinaDiariaService.reclamar().subscribe({
      next: (rutinaActualizada) => {
        this.rutinaDiaria.set(rutinaActualizada);
        this.notificacionesSocialesService.actualizarRutinaDiariaLista(
          rutinaActualizada.readyToClaim && !rutinaActualizada.rewardClaimed
        );
        this.cargarInventario();
        this.mostrarMensajeTemporal(`Recompensa diaria: ${this.textoRecompensasRutina(rutinaActualizada)}.`);
        this.reclamandoRutina.set(false);
      },
      error: (error: unknown) => {
        this.mostrarError(this.obtenerMensajeError(error, 'No se pudo reclamar la rutina diaria.'));
        this.reclamandoRutina.set(false);
      },
    });
  }

  protected progresoTareaRutina(tarea: RespuestaTareaRutinaDiaria): number {
    if (tarea.targetValue <= 0) {
      return 0;
    }

    return Math.min(100, Math.floor((tarea.currentValue / tarea.targetValue) * 100));
  }

  protected textoRecompensasRutina(rutina: RespuestaRutinaDiaria): string {
    return rutina.rewards.map((reward) => `x${reward.quantity} ${reward.itemName}`).join(', ');
  }

  protected volverAAcciones(): void {
    this.submenuAccion.set(null);
    this.inventarioAbierto.set(false);
    this.logrosAbierto.set(false);
    this.rutinasAbierto.set(false);
    this.amigosAbierto.set(false);
    this.minijuegoAbierto.set(false);
    this.detenerMinijuego();
  }

  protected enviarSolicitudAmistad(): void {
    this.limpiarFeedback();

    if (this.amigoForm.invalid || this.enviandoSolicitudAmistad()) {
      this.amigoForm.markAllAsTouched();
      return;
    }

    this.enviandoSolicitudAmistad.set(true);
    this.amistadService.enviarSolicitud(this.amigoForm.getRawValue().friendCode).subscribe({
      next: () => {
        this.amigoForm.reset();
        this.cargarAmistades();
        this.mostrarMensajeTemporal('Solicitud enviada.');
        this.enviandoSolicitudAmistad.set(false);
      },
      error: (error: unknown) => {
        this.mostrarError(this.obtenerMensajeError(error, 'No se pudo enviar la solicitud.'));
        this.enviandoSolicitudAmistad.set(false);
      },
    });
  }

  protected copiarCodigoAmistad(): void {
    const friendCode = this.autenticacionService.usuarioActual()?.friendCode;
    if (!friendCode) {
      this.mostrarError('No se pudo copiar el código.');
      return;
    }

    navigator.clipboard.writeText(friendCode).then(
      () => this.mostrarMensajeTemporal('Código copiado.'),
      () => this.mostrarError('No se pudo copiar el código.')
    );
  }

  protected aceptarSolicitudAmistad(solicitud: RespuestaSolicitudAmistad): void {
    this.responderSolicitudAmistad(solicitud, true);
  }

  protected rechazarSolicitudAmistad(solicitud: RespuestaSolicitudAmistad): void {
    this.responderSolicitudAmistad(solicitud, false);
  }

  protected verPerfilAmigo(amigo: RespuestaAmigo): void {
    this.limpiarFeedback();
    this.cargandoPerfilAmigo.set(true);
    this.perfilAmigo.set(null);

    this.amistadService.consultarPerfil(amigo.userId).subscribe({
      next: (perfil) => {
        this.perfilAmigo.set(perfil);
        this.cargandoPerfilAmigo.set(false);
      },
      error: (error: unknown) => {
        this.mostrarError(this.obtenerMensajeError(error, 'No se pudo cargar el perfil.'));
        this.cargandoPerfilAmigo.set(false);
      },
    });
  }

  protected cerrarPerfilAmigo(): void {
    this.perfilAmigo.set(null);
  }

  protected eliminarAmigo(amigo: RespuestaAmigo): void {
    if (this.amigoGestionEnProceso()) {
      return;
    }

    if (!window.confirm(`Eliminar a ${amigo.username} de tus amigos?`)) {
      return;
    }

    this.gestionarAmigo(amigo, () => this.amistadService.eliminarAmigo(amigo.userId), 'Amigo eliminado.');
  }

  protected bloquearAmigo(amigo: RespuestaAmigo): void {
    if (this.amigoGestionEnProceso()) {
      return;
    }

    if (!window.confirm(`Bloquear a ${amigo.username}? No podra volver a agregarte.`)) {
      return;
    }

    this.gestionarAmigo(amigo, () => this.amistadService.bloquearAmigo(amigo.userId), 'Amigo bloqueado.');
  }

  protected guardarNombre(): void {
    this.limpiarFeedback();

    if (this.editarForm.invalid) {
      this.editarForm.markAllAsTouched();
      return;
    }

    this.guardandoMascota.set(true);
    this.mascotaService.actualizar(this.editarForm.getRawValue()).subscribe({
      next: (mascota) => {
        this.actualizarMascotaLocal(mascota);
        this.editandoNombre.set(false);
        this.mostrarMensajeTemporal('Nombre actualizado.');
        this.guardandoMascota.set(false);
      },
      error: (error: unknown) => {
        this.mostrarError(this.obtenerMensajeError(error, 'No se pudo actualizar la mascota.'));
        this.guardandoMascota.set(false);
      },
    });
  }

  protected ejecutarAccion(accion: AccionMascota): void {
    this.ejecutarOpcionAccion(accion, null, this.mensajeAccion(accion));
  }

  protected abrirSubmenuAccion(accion: AccionMascota): void {
    if (this.accionDeshabilitada(accion)) {
      return;
    }

    this.submenuAccion.set(accion);
    this.inventarioAbierto.set(false);
    this.logrosAbierto.set(false);
    this.rutinasAbierto.set(false);
    this.amigosAbierto.set(false);
    this.limpiarFeedback();
  }

  protected opcionesAccionActual(): OpcionAccionUi[] {
    const accion = this.submenuAccion();
    return accion ? this.opcionesPorAccion[accion] : [];
  }

  protected efectosPositivos(opcion: OpcionAccionUi): EfectoAccionUi[] {
    return opcion.efectos.filter((efecto) => efecto.valor > 0);
  }

  protected etiquetaEfectoAccion(tipo: EstadisticaAccion): string {
    const labels: Record<EstadisticaAccion, string> = {
      satiety: 'Saciedad',
      happiness: 'Felicidad',
      energy: 'Energía',
      hygiene: 'Higiene',
      health: 'Salud',
      experience: 'EXP',
    };

    return labels[tipo];
  }

  protected valorEfectoAccion(valor: number): string {
    return valor > 0 ? `+${valor}` : `${valor}`;
  }

  protected claseEfectoAccion(valor: number): string {
    return valor > 0 ? 'effect-positive' : 'effect-negative';
  }

  protected ejecutarOpcionActual(opcion: OpcionAccionUi): void {
    const accion = this.submenuAccion();
    if (!accion) {
      return;
    }

    this.ejecutarOpcionAccion(accion, opcion.id, opcion.mensaje);
  }

  protected accionActualDeshabilitada(): boolean {
    const accion = this.submenuAccion();
    return !accion || this.accionDeshabilitada(accion);
  }

  private ejecutarOpcionAccion(accion: AccionMascota, opcionId: string | null, mensaje: string): void {
    if (this.accionDeshabilitada(accion)) {
      return;
    }

    this.limpiarFeedback();
    this.establecerHabitacion(this.habitacionPorAccion(accion));
    this.accionEnCurso.set(accion);

    const accionRequest = opcionId
      ? this.mascotaService.ejecutarOpcionAccion({ action: accion, option: opcionId })
      : this.mascotaService.ejecutarAccion(accion);

    accionRequest.subscribe({
      next: (mascota) => {
        this.actualizarMascotaLocal(mascota);
        this.menuAbierto.set(false);
        this.submenuAccion.set(null);
        this.mostrarMensajeTemporal(mensaje);
        this.animarMascota(accion);
        this.cargarLogros();
        this.cargarRutinaDiaria();
        this.accionEnCurso.set(null);
      },
      error: (error: unknown) => {
        this.mostrarError(this.obtenerMensajeError(error, 'No se pudo realizar la acción.'));
        this.accionEnCurso.set(null);
      },
    });
  }

  protected usarObjeto(inventoryItem: RespuestaObjetoInventario): void {
    if (inventoryItem.quantity <= 0 || this.objetoEnUso()) {
      return;
    }

    this.limpiarFeedback();
    this.objetoEnUso.set(inventoryItem.item.id);
    this.establecerHabitacion(this.habitacionPorEfecto(inventoryItem.item.effectType));

    this.inventarioService.usarObjeto(inventoryItem.item.id).subscribe({
      next: (mascota) => {
        this.actualizarMascotaLocal(mascota);
        this.mostrarMensajeTemporal(`${inventoryItem.item.name} usado.`);
        this.animarMascotaPorEfecto(inventoryItem.item.effectType);
        this.cargarInventario();
        this.cargarLogros();
        this.objetoEnUso.set(null);
      },
      error: (error: unknown) => {
        this.mostrarError(this.obtenerMensajeError(error, 'No se pudo usar el objeto.'));
        this.objetoEnUso.set(null);
      },
    });
  }

  protected iconoObjeto(effectType: TipoEfectoObjeto): string {
    const icons: Record<TipoEfectoObjeto, string> = {
      SATIETY: 'bi-egg-fried',
      HAPPINESS: 'bi-emoji-smile',
      ENERGY: 'bi-lightning-charge',
      HYGIENE: 'bi-droplet',
      HEALTH: 'bi-heart-pulse',
    };

    return icons[effectType];
  }

  protected etiquetaEfecto(effectType: TipoEfectoObjeto): string {
    const labels: Record<TipoEfectoObjeto, string> = {
      SATIETY: 'Saciedad',
      HAPPINESS: 'Felicidad',
      ENERGY: 'Energía',
      HYGIENE: 'Higiene',
      HEALTH: 'Salud',
    };

    return labels[effectType];
  }

  protected textoRecompensa(logro: RespuestaProgresoLogro): string {
    return `x${logro.achievement.rewardQuantity} ${this.nombreObjetoRecompensa(logro.achievement.rewardItemCode)}`;
  }

  protected accionDeshabilitada(accion: AccionMascota): boolean {
    const mascota = this.mascota();
    if (!mascota || this.accionEnCurso() !== null || !mascota.alive || this.editandoNombre()) {
      return true;
    }

    if (accion === 'wake-up') {
      return !mascota.sleeping;
    }

    if (mascota.sleeping) {
      return true;
    }

    if (accion === 'sleep') {
      return mascota.sleeping;
    }

    if (accion === 'train') {
      return mascota.energy < 20;
    }

    return false;
  }

  protected campoCrearInvalido(): boolean {
    const control = this.crearForm.controls.name;
    return control.invalid && (control.dirty || control.touched);
  }

  protected campoEditarInvalido(): boolean {
    const control = this.editarForm.controls.name;
    return control.invalid && (control.dirty || control.touched);
  }

  protected etiquetaEtapa(stage: string): string {
    const labels: Record<string, string> = {
      EGG: 'Huevo',
      BABY: 'Bebe',
      CHILD: 'Pequeña',
      TEEN: 'Joven',
      ADULT: 'Adulta',
      ELDER: 'Veterana',
    };

    return labels[stage] ?? stage;
  }

  protected etiquetaEstado(mood: string): string {
    const labels: Record<string, string> = {
      NORMAL: 'Normal',
      HAPPY: 'Feliz',
      HUNGRY: 'Con hambre',
      TIRED: 'Cansada',
      DIRTY: 'Sucia',
      SICK: 'Enferma',
      SLEEPING: 'Dormida',
      DEAD: 'Sin vida',
    };

    return labels[mood] ?? mood;
  }

  protected claseEstadoMascota(): string {
    const mascota = this.mascota();
    if (!mascota?.alive || mascota?.mood === 'DEAD') {
      return 'pet-mood-dead';
    }

    if (mascota.sleeping || mascota.mood === 'SLEEPING') {
      return 'pet-mood-sleeping';
    }

    const mood = mascota.mood.toLowerCase();
    return `pet-mood-${mood}`;
  }

  protected edadPerfilMascota(mascota: RespuestaMascota): string {
    return this.formatearEdad(mascota.birthDate);
  }

  protected mascotaPerfilImagen(mascota: RespuestaMascota): string {
    return this.rutaSpriteMascota(mascota);
  }

  protected descripcionEscena(): string {
    const mascota = this.mascota();
    if (!mascota) {
      return 'Pantalla de PixelPet sin mascota';
    }

    return `${mascota.name}, ${this.etiquetaEstado(mascota.mood)}, en ${this.etiquetaHabitacion(this.habitacionActual())}`;
  }

  protected clasePosicionMascota(): string {
    const mascota = this.mascota();

    if (mascota?.sleeping || mascota?.mood === 'SLEEPING') {
      return 'pet-place-bed';
    }

    const places: Record<Habitacion, string> = {
      salon: 'pet-place-living-rug',
      cocina: 'pet-place-kitchen-chair',
      dormitorio: 'pet-place-bedroom-rug',
      dormitorioNoche: 'pet-place-bed',
      bano: 'pet-place-bath-mat',
      patio: 'pet-place-patio-grass',
    };

    return places[this.habitacionActual()];
  }

  protected estadoLogro(logro: RespuestaProgresoLogro): string {
    if (logro.claimed) {
      return 'Reclamado';
    }

    if (logro.unlocked) {
      return 'Listo';
    }

    return 'En progreso';
  }

  protected spriteClass(): string {
    const mood = this.mascota()?.mood.toLowerCase() ?? 'normal';
    const stage = this.mascota()?.stage.toLowerCase() ?? 'baby';
    const animation = this.animacionMascota();
    return `pixel-pet pixel-pet-${mood} pixel-pet-stage-${stage}${animation ? ` ${animation}` : ''}`;
  }

  protected habitacionImagen(): string {
    const rooms: Record<Habitacion, string> = {
      salon: '/assets/images/rooms/salon.png',
      cocina: '/assets/images/rooms/cocina.png',
      dormitorio: '/assets/images/rooms/dormitorio.png',
      dormitorioNoche: '/assets/images/rooms/dormitorioNoche.png',
      patio: '/assets/images/rooms/patio.png',
      bano: '/assets/images/rooms/baño.png',
    };

    return rooms[this.habitacionActual()];
  }

  private etiquetaHabitacion(habitacion: Habitacion): string {
    const labels: Record<Habitacion, string> = {
      salon: 'el salon',
      cocina: 'la cocina',
      dormitorio: 'el dormitorio',
      dormitorioNoche: 'el dormitorio de noche',
      patio: 'el patio',
      bano: 'el bano',
    };

    return labels[habitacion];
  }

  private nombreObjetoRecompensa(itemCode: string): string {
    const labels: Record<string, string> = {
      APPLE: 'Manzana',
      BALL: 'Pelota',
      SOAP: 'Jabon',
      MEDICINE_BASIC: 'Medicina basica',
    };

    return labels[itemCode] ?? itemCode;
  }

  protected mascotaImagen(): string {
    return this.rutaSpriteMascota(this.mascota());
  }

  private rutaSpriteMascota(mascota: RespuestaMascota | null): string {
    const species = this.prefijoSpriteMascota(mascota?.species);

    if (mascota?.sleeping || mascota?.mood === 'SLEEPING') {
      return `/assets/images/pets/display/${species}Dormido.png`;
    }

    const age = mascota?.stage === 'ADULT' || mascota?.stage === 'ELDER' ? 'Mayor' : 'Bebe';
    return `/assets/images/pets/display/${species}${age}.png`;
  }

  private prefijoSpriteMascota(species: string | null | undefined): string {
    const normalizedSpecies = species?.toUpperCase();

    if (normalizedSpecies === 'CAT') {
      return 'gato';
    }

    if (normalizedSpecies === 'MONKEY') {
      return 'mono';
    }

    if (normalizedSpecies === 'FERRET') {
      return 'huron';
    }

    if (normalizedSpecies === 'DUCK') {
      return 'pato';
    }

    return 'perro';
  }

  private animarMascota(accion: AccionMascota): void {
    const animations: Record<AccionMascota, string> = {
      feed: 'pet-action-feed',
      play: 'pet-action-play',
      sleep: 'pet-action-sleep',
      'wake-up': 'pet-action-wake',
      clean: 'pet-action-clean',
      heal: 'pet-action-heal',
      train: 'pet-action-train',
    };
    const effects: Record<AccionMascota, string> = {
      feed: 'pet-effect-food',
      play: 'pet-effect-play',
      sleep: 'pet-effect-sleep',
      'wake-up': 'pet-effect-wake',
      clean: 'pet-effect-clean',
      heal: 'pet-effect-heal',
      train: 'pet-effect-train',
    };

    this.reproducirAnimacion(animations[accion], effects[accion]);
  }

  private mensajeAccion(accion: AccionMascota): string {
    const mensajes: Record<AccionMascota, string> = {
      feed: 'Comida servida.',
      play: 'Juego completado.',
      sleep: 'Mascota dormida.',
      'wake-up': 'Mascota despierta.',
      clean: 'Mascota limpia.',
      heal: 'Mascota curada.',
      train: 'Entrenamiento completado.',
    };

    return mensajes[accion];
  }

  private cargarMascota(): void {
    this.cargandoMascota.set(true);
    this.error.set('');

    this.mascotaService.obtenerActual().subscribe({
      next: (mascota) => {
        this.actualizarMascotaLocal(mascota);
        this.editarForm.setValue({ name: mascota.name });
        this.establecerHabitacion(this.habitacionInicialMascota(mascota));
        this.cargarInventario();
        this.cargarLogros();
        this.cargarRutinaDiaria();
        this.iniciarNotificacionesSociales();
        this.abrirAmigosSiPendiente();
        this.cargandoMascota.set(false);
      },
      error: (error: unknown) => {
        if (error instanceof HttpErrorResponse && error.status === 404) {
          this.mascota.set(null);
          this.rutinaDiaria.set(null);
          this.notificacionesSocialesService.limpiar();
          this.cargandoMascota.set(false);
          return;
        }

        this.mostrarError(this.obtenerMensajeError(error, 'No se pudo cargar la mascota.'));
        this.cargandoMascota.set(false);
      },
    });
  }

  private limpiarFeedback(): void {
    this.limpiarTemporizadorMensaje();
    this.error.set('');
    this.mensaje.set('');
  }

  private cargarInventario(): void {
    if (!this.mascota()) {
      return;
    }

    this.cargandoInventario.set(true);
    this.inventarioService.consultar().subscribe({
      next: (inventario) => {
        this.inventario.set(inventario);
        this.cargandoInventario.set(false);
      },
      error: () => {
        this.cargandoInventario.set(false);
      },
    });
  }

  private cargarLogros(): void {
    if (!this.mascota()) {
      return;
    }

    this.cargandoLogros.set(true);
    this.logroService.consultarUsuario().subscribe({
      next: (logros) => {
        const logrosOrdenados = this.ordenarLogros(logros);
        this.logros.set(logrosOrdenados);
        this.notificacionesSocialesService.actualizarLogrosCompletados(logrosOrdenados);
        this.cargandoLogros.set(false);
      },
      error: () => {
        this.cargandoLogros.set(false);
      },
    });
  }

  private cargarRutinaDiaria(): void {
    if (!this.mascota()) {
      this.notificacionesSocialesService.actualizarRutinaDiariaLista(false);
      return;
    }

    this.cargandoRutina.set(true);
    this.rutinaDiariaService.consultarActual().subscribe({
      next: (rutina) => {
        const rutinaAnterior = this.rutinaDiaria();
        const estabaLista = Boolean(rutinaAnterior?.readyToClaim && !rutinaAnterior.rewardClaimed);
        const estaLista = rutina.readyToClaim && !rutina.rewardClaimed;

        this.rutinaDiaria.set(rutina);
        this.notificacionesSocialesService.actualizarRutinaDiariaLista(estaLista);
        if (rutinaAnterior && estaLista && !estabaLista) {
          this.mostrarNotificacionSocial('Rutina diaria completada. Reclama tu recompensa.');
        }
        this.cargandoRutina.set(false);
      },
      error: () => {
        this.cargandoRutina.set(false);
      },
    });
  }

  private abrirAmigosSiPendiente(): void {
    if (!this.mascota()) {
      return;
    }

    if (this.abrirAmigosPendiente) {
      this.abrirAmigosPendiente = false;
      this.abrirAmigosDesdeNotificaciones();
    }

    if (this.abrirRutinasPendiente) {
      this.abrirRutinasPendiente = false;
      this.abrirRutinasDesdeNotificaciones();
    }

    if (this.abrirLogrosPendiente) {
      this.abrirLogrosPendiente = false;
      this.abrirLogrosDesdeNotificaciones();
    }
  }

  private actualizarSolicitudesRecibidas(solicitudes: RespuestaSolicitudAmistad[]): void {
    this.solicitudesRecibidas.set(solicitudes);
    this.notificacionesSocialesService.actualizarSolicitudes(solicitudes);
  }

  private actualizarAmigosNuevos(amigos: RespuestaAmigo[]): void {
    this.amigosNuevos.set(amigos);
    this.notificacionesSocialesService.actualizarAmigosNuevos(amigos);
  }

  private cargarAmistades(): void {
    if (!this.mascota()) {
      return;
    }

    this.cargandoAmigos.set(true);
    this.amistadService.consultarAmigos().subscribe({
      next: (amigos) => {
        this.amigos.set(amigos);
        this.registrarAmigosConocidos(amigos, false);
        this.cargandoAmigos.set(false);
      },
      error: () => this.cargandoAmigos.set(false),
    });

    this.amistadService.consultarSolicitudesRecibidas().subscribe({
      next: (solicitudes) => {
        this.actualizarSolicitudesRecibidas(solicitudes);
        this.notificarSolicitudesNuevas(solicitudes, true);
      },
      error: () => this.actualizarSolicitudesRecibidas([]),
    });

    this.amistadService.consultarSolicitudesEnviadas().subscribe({
      next: (solicitudes) => this.solicitudesEnviadas.set(solicitudes),
      error: () => this.solicitudesEnviadas.set([]),
    });
  }

  private iniciarNotificacionesSociales(): void {
    if (this.socialIntervalId !== null) {
      return;
    }

    this.sincronizarNotificacionesSociales(false);
    this.socialIntervalId = window.setInterval(() => {
      this.sincronizarNotificacionesSociales(true);
    }, InicioPage.SOCIAL_POLL_MS);
  }

  private sincronizarNotificacionesSociales(notificar: boolean): void {
    if (!this.mascota()) {
      return;
    }

    this.amistadService.consultarSolicitudesRecibidas().subscribe({
      next: (solicitudes) => {
        this.actualizarSolicitudesRecibidas(solicitudes);
        this.notificarSolicitudesNuevas(solicitudes, notificar);
      },
    });

    this.amistadService.consultarAmigos().subscribe({
      next: (amigos) => {
        this.amigos.set(amigos);
        this.registrarAmigosConocidos(amigos, notificar);
      },
    });
  }

  private notificarSolicitudesNuevas(
    solicitudes: RespuestaSolicitudAmistad[],
    notificar: boolean
  ): void {
    const nuevas = solicitudes.filter((solicitud) => !this.solicitudesConocidas.has(solicitud.id));
    solicitudes.forEach((solicitud) => this.solicitudesConocidas.add(solicitud.id));

    if (!notificar || nuevas.length === 0) {
      return;
    }

    this.mostrarNotificacionSocial(
      nuevas.length === 1 ? 'Nueva solicitud de amistad.' : `${nuevas.length} solicitudes nuevas.`
    );
  }

  private registrarAmigosConocidos(amigos: RespuestaAmigo[], notificar: boolean): void {
    const nuevos = amigos.filter((amigo) => !this.amigosConocidos.has(amigo.userId));
    amigos.forEach((amigo) => this.amigosConocidos.add(amigo.userId));

    if (!this.amigosInicializados) {
      this.amigosInicializados = true;
      return;
    }

    if (!notificar || nuevos.length === 0) {
      return;
    }

    const amigosNuevosActuales = this.amigosNuevos();
    const idsActuales = new Set(amigosNuevosActuales.map((amigo) => amigo.userId));
    this.actualizarAmigosNuevos([
      ...amigosNuevosActuales,
      ...nuevos.filter((amigo) => !idsActuales.has(amigo.userId)),
    ]);

    this.mostrarNotificacionSocial(
      nuevos.length === 1 ? `${nuevos[0].username} ahora es tu amiga.` : `${nuevos.length} amigos nuevos.`
    );
  }

  private prepararMinijuego(): void {
    this.detenerMinijuego();
    this.minijuegoActivo.set(false);
    this.minijuegoTerminado.set(false);
    this.minijuegoObjetos.set([]);
    this.minijuegoJugadorX.set(50);
    this.minijuegoPuntos.set(0);
    this.minijuegoVidas.set(3);
    this.minijuegoTiempo.set(InicioPage.MINIGAME_DURATION_SECONDS);
    this.minijuegoResultado.set('');
    this.minijuegoRecompensando.set(false);
    this.minijuegoRecompensaAplicada.set(false);
  }

  private prepararCartas(): void {
    this.detenerMinijuego();
    this.minijuegoActivo.set(false);
    this.minijuegoTerminado.set(false);
    this.minijuegoObjetos.set([]);
    this.minijuegoPuntos.set(0);
    this.minijuegoVidas.set(3);
    this.minijuegoTiempo.set(InicioPage.MINIGAME_DURATION_SECONDS);
    this.minijuegoResultado.set('');
    this.minijuegoRecompensando.set(false);
    this.minijuegoRecompensaAplicada.set(false);
    this.cartasSeleccionadas.set([]);
    this.cartasIntentos.set(0);
    this.cartasParejas.set(0);
    this.cartasBloqueadas.set(false);
    this.cartasTerminado.set(false);
    this.cartasResultado.set('');

    const cartas = InicioPage.CARD_TYPES.flatMap((carta, index) => [
      { id: index * 2 + 1, tipo: carta.tipo, imagen: carta.imagen, descubierta: false, emparejada: false },
      { id: index * 2 + 2, tipo: carta.tipo, imagen: carta.imagen, descubierta: false, emparejada: false },
    ]);

    this.cartasMinijuego.set(this.barajarCartas(cartas));
  }

  private limpiarCartas(): void {
    if (this.cartasTimeoutId !== null) {
      window.clearTimeout(this.cartasTimeoutId);
      this.cartasTimeoutId = null;
    }

    this.cartasMinijuego.set([]);
    this.cartasSeleccionadas.set([]);
    this.cartasIntentos.set(0);
    this.cartasParejas.set(0);
    this.cartasBloqueadas.set(false);
    this.cartasTerminado.set(false);
    this.cartasResultado.set('');
  }

  private barajarCartas(cartas: CartaMinijuego[]): CartaMinijuego[] {
    const resultado = [...cartas];
    for (let i = resultado.length - 1; i > 0; i--) {
      const j = Math.floor(Math.random() * (i + 1));
      [resultado[i], resultado[j]] = [resultado[j], resultado[i]];
    }

    return resultado;
  }

  private finalizarCartasMinijuego(): void {
    this.cartasTerminado.set(true);
    this.cartasResultado.set(`Completado en ${this.cartasIntentos()} intentos.`);
    this.aplicarRecompensaCartas();
  }

  private aplicarRecompensaCartas(): void {
    if (this.minijuegoRecompensaAplicada() || this.minijuegoRecompensando()) {
      return;
    }

    this.minijuegoRecompensando.set(true);
    this.mascotaService.ejecutarOpcionAccion({ action: 'play', option: InicioPage.CARD_REWARD_OPTION }).subscribe({
      next: (mascota) => {
        this.actualizarMascotaLocal(mascota);
        this.minijuegoRecompensaAplicada.set(true);
        this.minijuegoRecompensando.set(false);
        this.mostrarMensajeTemporal('Premio del juego de cartas recibido.');
        this.animarMascota('play');
        this.cargarLogros();
        this.cargarRutinaDiaria();
      },
      error: (error: unknown) => {
        this.minijuegoRecompensando.set(false);
        this.mostrarError(this.obtenerMensajeError(error, 'No se pudo aplicar el premio del juego de cartas.'));
      },
    });
  }

  private crearObjetoMinijuego(): void {
    if (!this.minijuegoActivo()) {
      return;
    }

    const random = Math.random();
    const tipo: TipoObjetoMinijuego = random < 0.68 ? 'estrella' : random < 0.84 ? 'obstaculo' : 'corazon';
    const objeto: ObjetoMinijuego = {
      id: ++this.minijuegoObjetoId,
      tipo,
      x: 8 + Math.random() * 84,
      y: -12,
      velocidad: 1.2 + Math.random() * 1.1,
    };

    this.minijuegoObjetos.update((objetos) => [...objetos, objeto].slice(-12));
  }

  private actualizarMinijuego(): void {
    if (!this.minijuegoActivo()) {
      return;
    }

    let puntos = this.minijuegoPuntos();
    let vidas = this.minijuegoVidas();
    const jugadorX = this.minijuegoJugadorX();
    const objetosRestantes: ObjetoMinijuego[] = [];

    for (const objeto of this.minijuegoObjetos()) {
      const actualizado = { ...objeto, y: objeto.y + objeto.velocidad };
      const colision =
        actualizado.y >= InicioPage.MINIGAME_HITBOX_TOP &&
        actualizado.y <= InicioPage.MINIGAME_HITBOX_BOTTOM &&
        Math.abs(actualizado.x - jugadorX) <= InicioPage.MINIGAME_HITBOX_X[actualizado.tipo];

      if (colision) {
        if (actualizado.tipo === 'estrella') {
          puntos += 10;
        } else if (actualizado.tipo === 'corazon') {
          puntos += 5;
          vidas = Math.min(3, vidas + 1);
        } else {
          puntos = Math.max(0, puntos - 5);
          vidas -= 1;
        }
        continue;
      }

      if (actualizado.y <= 108) {
        objetosRestantes.push(actualizado);
      }
    }

    this.minijuegoPuntos.set(puntos);
    this.minijuegoVidas.set(vidas);
    this.minijuegoObjetos.set(objetosRestantes);

    if (vidas <= 0) {
      this.finalizarMinijuego('Te quedaste sin corazones.');
    }
  }

  private finalizarMinijuego(motivo: string): void {
    if (!this.minijuegoActivo()) {
      return;
    }

    this.detenerMinijuego();
    this.minijuegoActivo.set(false);
    this.minijuegoTerminado.set(true);
    this.minijuegoObjetos.set([]);
    this.minijuegoResultado.set(`${motivo} Puntos: ${this.minijuegoPuntos()}.`);

    if (this.minijuegoPuntos() >= InicioPage.MINIGAME_REWARD_SCORE) {
      this.aplicarRecompensaMinijuego();
    }
  }

  private aplicarRecompensaMinijuego(): void {
    if (this.minijuegoRecompensaAplicada() || this.minijuegoRecompensando()) {
      return;
    }

    this.minijuegoRecompensando.set(true);
    this.mascotaService.ejecutarOpcionAccion({ action: 'play', option: 'stars' }).subscribe({
      next: (mascota) => {
        this.actualizarMascotaLocal(mascota);
        this.minijuegoRecompensaAplicada.set(true);
        this.minijuegoRecompensando.set(false);
        this.mostrarMensajeTemporal('Premio del minijuego recibido.');
        this.animarMascota('play');
        this.cargarLogros();
        this.cargarRutinaDiaria();
      },
      error: (error: unknown) => {
        this.minijuegoRecompensando.set(false);
        this.mostrarError(this.obtenerMensajeError(error, 'No se pudo aplicar el premio del minijuego.'));
      },
    });
  }

  private detenerMinijuego(): void {
    if (this.minijuegoLoopId !== null) {
      window.clearInterval(this.minijuegoLoopId);
      this.minijuegoLoopId = null;
    }

    if (this.minijuegoSpawnId !== null) {
      window.clearInterval(this.minijuegoSpawnId);
      this.minijuegoSpawnId = null;
    }

    if (this.minijuegoTimerId !== null) {
      window.clearInterval(this.minijuegoTimerId);
      this.minijuegoTimerId = null;
    }

    if (this.cartasTimeoutId !== null) {
      window.clearTimeout(this.cartasTimeoutId);
      this.cartasTimeoutId = null;
    }
  }

  private limitarMinijuego(valor: number, minimo: number, maximo: number): number {
    return Math.max(minimo, Math.min(maximo, valor));
  }

  private actualizarMascotaLocal(mascota: RespuestaMascota, notificarEvolucion = true): void {
    const etapaAnterior = this.etapaAnteriorMascota(mascota);

    this.mascota.set(mascota);

    if (notificarEvolucion && etapaAnterior && etapaAnterior !== mascota.stage) {
      this.mostrarEvolucionMascota(mascota);
    }

    this.guardarEtapaMascota(mascota);
  }

  private etapaAnteriorMascota(mascota: RespuestaMascota): string | null {
    const mascotaActual = this.mascota();
    if (mascotaActual?.id === mascota.id) {
      return mascotaActual.stage;
    }

    return this.leerEtapaGuardada(mascota);
  }

  private mostrarEvolucionMascota(mascota: RespuestaMascota): void {
    this.limpiarTemporizadorEvolucion();
    this.evolucionEtapa.set(this.etiquetaEtapa(mascota.stage).toUpperCase());
    this.evolucionMensaje.set(`${mascota.name} ha evolucionado.`);
    this.reproducirAnimacion('pet-action-evolve', 'pet-effect-evolve');
    this.evolucionTimeoutId = window.setTimeout(() => {
      this.evolucionMensaje.set('');
      this.evolucionEtapa.set('');
      this.evolucionTimeoutId = null;
    }, 3600);
  }

  private guardarEtapaMascota(mascota: RespuestaMascota): void {
    try {
      localStorage.setItem(this.claveEtapaMascota(mascota), mascota.stage);
    } catch {
      // Si localStorage no está disponible, la evolución se detecta igualmente durante la sesión.
    }
  }

  private leerEtapaGuardada(mascota: RespuestaMascota): string | null {
    try {
      return localStorage.getItem(this.claveEtapaMascota(mascota));
    } catch {
      return null;
    }
  }

  private claveEtapaMascota(mascota: RespuestaMascota): string {
    return `${InicioPage.STAGE_STORAGE_PREFIX}${mascota.userId}.${mascota.id}`;
  }

  private responderSolicitudAmistad(solicitud: RespuestaSolicitudAmistad, aceptar: boolean): void {
    if (this.solicitudAmistadEnProceso()) {
      return;
    }

    this.limpiarFeedback();
    this.solicitudAmistadEnProceso.set(solicitud.id);
    const request = aceptar
      ? this.amistadService.aceptarSolicitud(solicitud.id)
      : this.amistadService.rechazarSolicitud(solicitud.id);

    request.subscribe({
      next: () => {
        this.cargarAmistades();
        this.mostrarMensajeTemporal(aceptar ? 'Solicitud aceptada.' : 'Solicitud rechazada.');
        this.solicitudAmistadEnProceso.set(null);
      },
      error: (error: unknown) => {
        this.mostrarError(this.obtenerMensajeError(error, 'No se pudo responder la solicitud.'));
        this.solicitudAmistadEnProceso.set(null);
      },
    });
  }

  private gestionarAmigo(
    amigo: RespuestaAmigo,
    accion: () => Observable<unknown>,
    mensajeOk: string
  ): void {
    this.limpiarFeedback();
    this.amigoGestionEnProceso.set(amigo.userId);

    accion().subscribe({
      next: () => {
        this.amigos.update((amigos) => amigos.filter((item) => item.userId !== amigo.userId));
        this.actualizarAmigosNuevos(this.amigosNuevos().filter((item) => item.userId !== amigo.userId));
        if (this.perfilAmigo()?.userId === amigo.userId) {
          this.perfilAmigo.set(null);
        }
        this.cargarAmistades();
        this.mostrarMensajeTemporal(mensajeOk);
        this.amigoGestionEnProceso.set(null);
      },
      error: (error: unknown) => {
        this.mostrarError(this.obtenerMensajeError(error, 'No se pudo gestionar la amistad.'));
        this.amigoGestionEnProceso.set(null);
      },
    });
  }

  private formatearEdad(birthDate: string): string {
    const elapsedMinutes = Math.max(
      0,
      Math.floor((this.ahoraMs() - new Date(birthDate).getTime()) / 60000)
    );
    const days = Math.floor(elapsedMinutes / 1440);
    const hours = Math.floor((elapsedMinutes % 1440) / 60);
    const minutes = elapsedMinutes % 60;

    if (days > 0) {
      return `${days}d ${hours}h`;
    }

    if (hours > 0) {
      return `${hours}h ${minutes}m`;
    }

    return `${minutes}m`;
  }

  private edadHorasMascota(mascota: RespuestaMascota): number {
    return Math.max(0, (this.ahoraMs() - new Date(mascota.birthDate).getTime()) / 3600000);
  }

  private formatearHorasObjetivo(hours: number): string {
    const roundedHours = Math.floor(hours);
    if (roundedHours >= 24) {
      const days = Math.floor(roundedHours / 24);
      const remainingHours = roundedHours % 24;
      return remainingHours > 0 ? `${days}d ${remainingHours}h` : `${days}d`;
    }

    return `${roundedHours}h`;
  }

  private indiceEtapa(stage: string): number {
    const index = InicioPage.STAGE_ORDER.indexOf(stage);
    return index >= 0 ? index : 0;
  }

  private habitacionInicialMascota(mascota: RespuestaMascota): Habitacion {
    if (mascota.sleeping || mascota.mood === 'SLEEPING') {
      return 'dormitorioNoche';
    }

    return this.leerHabitacionGuardada(mascota) ?? 'salon';
  }

  private establecerHabitacion(habitacion: Habitacion): void {
    this.habitacionActual.set(habitacion);
    this.guardarHabitacion(habitacion);
  }

  private guardarHabitacion(habitacion: Habitacion): void {
    const mascota = this.mascota();
    if (!mascota) {
      return;
    }

    try {
      localStorage.setItem(this.claveHabitacionMascota(mascota), habitacion);
    } catch {
      // Si el navegador bloquea localStorage, la app sigue funcionando con el estado en memoria.
    }
  }

  private leerHabitacionGuardada(mascota: RespuestaMascota): Habitacion | null {
    try {
      const habitacion = localStorage.getItem(this.claveHabitacionMascota(mascota));
      return this.esHabitacion(habitacion) ? habitacion : null;
    } catch {
      return null;
    }
  }

  private claveHabitacionMascota(mascota: RespuestaMascota): string {
    return `${InicioPage.ROOM_STORAGE_PREFIX}${mascota.userId}.${mascota.id}`;
  }

  private esHabitacion(habitacion: string | null): habitacion is Habitacion {
    return (
      habitacion === 'salon' ||
      habitacion === 'cocina' ||
      habitacion === 'dormitorio' ||
      habitacion === 'dormitorioNoche' ||
      habitacion === 'bano' ||
      habitacion === 'patio'
    );
  }

  private habitacionPorAccion(accion: AccionMascota): Habitacion {
    const rooms: Record<AccionMascota, Habitacion> = {
      feed: 'cocina',
      play: 'patio',
      sleep: 'dormitorioNoche',
      'wake-up': 'dormitorio',
      clean: 'bano',
      heal: 'bano',
      train: 'patio',
    };

    return rooms[accion];
  }

  private habitacionPorEfecto(effectType: TipoEfectoObjeto): Habitacion {
    const rooms: Record<TipoEfectoObjeto, Habitacion> = {
      SATIETY: 'cocina',
      HAPPINESS: 'patio',
      ENERGY: 'dormitorio',
      HYGIENE: 'bano',
      HEALTH: 'bano',
    };

    return rooms[effectType];
  }

  private animarMascotaPorEfecto(effectType: TipoEfectoObjeto): void {
    const animations: Record<TipoEfectoObjeto, string> = {
      SATIETY: 'pet-action-feed',
      HAPPINESS: 'pet-action-play',
      ENERGY: 'pet-action-sleep',
      HYGIENE: 'pet-action-clean',
      HEALTH: 'pet-action-heal',
    };
    const effects: Record<TipoEfectoObjeto, string> = {
      SATIETY: 'pet-effect-food',
      HAPPINESS: 'pet-effect-play',
      ENERGY: 'pet-effect-sleep',
      HYGIENE: 'pet-effect-clean',
      HEALTH: 'pet-effect-heal',
    };

    this.reproducirAnimacion(animations[effectType], effects[effectType]);
  }

  private mostrarMensajeTemporal(texto: string): void {
    this.limpiarTemporizadorMensaje();
    this.error.set('');
    this.mensaje.set(texto);
    this.mensajeTimeoutId = window.setTimeout(() => {
      if (this.mensaje() === texto) {
        this.mensaje.set('');
      }
      this.mensajeTimeoutId = null;
    }, 1800);
  }

  private mostrarNotificacionSocial(texto: string): void {
    this.limpiarTemporizadorNotificacion();
    this.notificacionSocial.set(texto);
    this.notificacionTimeoutId = window.setTimeout(() => {
      if (this.notificacionSocial() === texto) {
        this.notificacionSocial.set('');
      }
      this.notificacionTimeoutId = null;
    }, 3200);
  }

  private mostrarError(texto: string): void {
    this.limpiarTemporizadorMensaje();
    this.mensaje.set('');
    this.error.set(texto);
  }

  private limpiarTemporizadorMensaje(): void {
    if (this.mensajeTimeoutId === null) {
      return;
    }

    window.clearTimeout(this.mensajeTimeoutId);
    this.mensajeTimeoutId = null;
  }

  private limpiarTemporizadorNotificacion(): void {
    if (this.notificacionTimeoutId === null) {
      return;
    }

    window.clearTimeout(this.notificacionTimeoutId);
    this.notificacionTimeoutId = null;
    this.notificacionSocial.set('');
  }

  private limpiarTemporizadorEvolucion(): void {
    if (this.evolucionTimeoutId === null) {
      return;
    }

    window.clearTimeout(this.evolucionTimeoutId);
    this.evolucionTimeoutId = null;
    this.evolucionMensaje.set('');
    this.evolucionEtapa.set('');
  }

  private reproducirAnimacion(animation: string, effect: string): void {
    this.limpiarTemporizadorAnimacion();
    this.animacionMascota.set(animation);
    this.efectoMascota.set(effect);
    this.animacionTimeoutId = window.setTimeout(() => {
      this.animacionMascota.set('');
      this.efectoMascota.set('');
      this.animacionTimeoutId = null;
    }, 900);
  }

  private limpiarTemporizadorAnimacion(): void {
    if (this.animacionTimeoutId === null) {
      return;
    }

    window.clearTimeout(this.animacionTimeoutId);
    this.animacionTimeoutId = null;
    this.animacionMascota.set('');
    this.efectoMascota.set('');
  }

  private limpiarTemporizadorEdad(): void {
    if (this.edadIntervalId === null) {
      return;
    }

    window.clearInterval(this.edadIntervalId);
    this.edadIntervalId = null;
  }

  private limpiarTemporizadorSocial(): void {
    if (this.socialIntervalId === null) {
      return;
    }

    window.clearInterval(this.socialIntervalId);
    this.socialIntervalId = null;
  }

  private obtenerMensajeError(error: unknown, fallback: string): string {
    if (error instanceof HttpErrorResponse && typeof error.error?.message === 'string') {
      return error.error.message;
    }

    return fallback;
  }

  private ordenarLogros(logros: RespuestaProgresoLogro[]): RespuestaProgresoLogro[] {
    return [...logros].sort((a, b) => {
      const priority = this.prioridadLogro(a) - this.prioridadLogro(b);
      if (priority !== 0) {
        return priority;
      }

      return a.achievement.name.localeCompare(b.achievement.name);
    });
  }

  private prioridadLogro(logro: RespuestaProgresoLogro): number {
    if (logro.unlocked && !logro.claimed) {
      return 0;
    }

    if (!logro.unlocked) {
      return 1;
    }

    return 2;
  }
}
