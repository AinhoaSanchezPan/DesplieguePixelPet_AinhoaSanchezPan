import { computed, Injectable, signal } from '@angular/core';

import { RespuestaAmigo, RespuestaSolicitudAmistad } from '../amistad/amistad.service';
import { RespuestaProgresoLogro } from '../logro/logro.service';

export interface AvisoSocial {
  id: string;
  icon: string;
  title: string;
  detail: string;
  panel: 'amigos' | 'rutinas' | 'logros';
}

@Injectable({
  providedIn: 'root',
})
export class NotificacionesSocialesService {
  private readonly solicitudesRecibidas = signal<RespuestaSolicitudAmistad[]>([]);
  private readonly amigosNuevos = signal<RespuestaAmigo[]>([]);
  private readonly rutinaDiariaLista = signal(false);
  private readonly logrosCompletados = signal<RespuestaProgresoLogro[]>([]);

  readonly total = computed(() =>
    this.solicitudesRecibidas().length
    + this.amigosNuevos().length
    + this.logrosCompletados().length
    + (this.rutinaDiariaLista() ? 1 : 0)
  );

  readonly avisos = computed<AvisoSocial[]>(() => [
    ...(this.rutinaDiariaLista()
      ? [
          {
            id: 'daily-routine-ready',
            icon: 'bi-calendar-check-fill',
            title: 'Rutina completada',
            detail: 'Reclama tu recompensa diaria',
            panel: 'rutinas' as const,
          },
        ]
      : []),
    ...this.logrosCompletados().map((logro) => ({
      id: `achievement-${logro.achievement.id}`,
      icon: 'bi-trophy-fill',
      title: 'Logro completado',
      detail: logro.achievement.name,
      panel: 'logros' as const,
    })),
    ...this.solicitudesRecibidas().map((solicitud) => ({
      id: `request-${solicitud.id}`,
      icon: 'bi-person-plus-fill',
      title: 'Solicitud de amistad',
      detail: solicitud.requester.username,
      panel: 'amigos' as const,
    })),
    ...this.amigosNuevos().map((amigo) => ({
      id: `friend-${amigo.userId}`,
      icon: 'bi-stars',
      title: 'Nuevo amigo',
      detail: amigo.username,
      panel: 'amigos' as const,
    })),
  ]);

  actualizarSolicitudes(solicitudes: RespuestaSolicitudAmistad[]): void {
    this.solicitudesRecibidas.set(solicitudes);
  }

  actualizarAmigosNuevos(amigos: RespuestaAmigo[]): void {
    this.amigosNuevos.set(amigos);
  }

  actualizarRutinaDiariaLista(lista: boolean): void {
    this.rutinaDiariaLista.set(lista);
  }

  actualizarLogrosCompletados(logros: RespuestaProgresoLogro[]): void {
    this.logrosCompletados.set(logros.filter((logro) => logro.unlocked && !logro.claimed));
  }

  limpiar(): void {
    this.solicitudesRecibidas.set([]);
    this.amigosNuevos.set([]);
    this.rutinaDiariaLista.set(false);
    this.logrosCompletados.set([]);
  }
}
