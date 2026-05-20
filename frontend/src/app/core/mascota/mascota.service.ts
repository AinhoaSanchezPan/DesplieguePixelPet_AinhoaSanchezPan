import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { obtenerApiUrl } from '../config/api-url';

export interface RespuestaMascota {
  id: string;
  userId: string;
  name: string;
  species: string;
  stage: string;
  mood: string;
  satiety: number;
  happiness: number;
  energy: number;
  hygiene: number;
  health: number;
  experience: number;
  level: number;
  alive: boolean;
  sleeping: boolean;
  birthDate: string;
  lastUpdate: string;
  createdAt: string;
  updatedAt: string;
}

export interface SolicitudMascota {
  name: string;
  species?: string;
}

export type AccionMascota = 'feed' | 'play' | 'sleep' | 'wake-up' | 'clean' | 'heal' | 'train';

export interface SolicitudAccionDetallada {
  action: AccionMascota;
  option: string;
}

@Injectable({
  providedIn: 'root',
})
export class MascotaService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${obtenerApiUrl()}/pets`;

  obtenerActual(): Observable<RespuestaMascota> {
    return this.http.get<RespuestaMascota>(`${this.apiUrl}/current`);
  }

  crear(solicitud: SolicitudMascota): Observable<RespuestaMascota> {
    return this.http.post<RespuestaMascota>(this.apiUrl, solicitud);
  }

  actualizar(solicitud: SolicitudMascota): Observable<RespuestaMascota> {
    return this.http.put<RespuestaMascota>(`${this.apiUrl}/current`, solicitud);
  }

  ejecutarAccion(accion: AccionMascota): Observable<RespuestaMascota> {
    return this.http.post<RespuestaMascota>(`${this.apiUrl}/current/${accion}`, {});
  }

  ejecutarOpcionAccion(solicitud: SolicitudAccionDetallada): Observable<RespuestaMascota> {
    return this.http.post<RespuestaMascota>(`${this.apiUrl}/current/action`, solicitud);
  }
}
