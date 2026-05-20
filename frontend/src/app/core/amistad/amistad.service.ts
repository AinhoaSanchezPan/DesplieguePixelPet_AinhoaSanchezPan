import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { RespuestaUsuario } from '../auth/autenticacion.service';
import { obtenerApiUrl } from '../config/api-url';
import { RespuestaMascota } from '../mascota/mascota.service';

export interface RespuestaAmigo {
  friendshipId: string;
  userId: string;
  username: string;
  friendsSince: string;
}

export interface RespuestaSolicitudAmistad {
  id: string;
  requester: RespuestaUsuario;
  addressee: RespuestaUsuario;
  status: EstadoSolicitudAmistad;
  createdAt: string;
  respondedAt: string | null;
}

export interface RespuestaPerfilAmigo {
  userId: string;
  username: string;
  friendsSince: string;
  mascota: RespuestaMascota | null;
}

export type EstadoSolicitudAmistad = 'PENDING' | 'ACCEPTED' | 'REJECTED' | 'BLOCKED';

@Injectable({
  providedIn: 'root',
})
export class AmistadService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${obtenerApiUrl()}/friends`;

  consultarAmigos(): Observable<RespuestaAmigo[]> {
    return this.http.get<RespuestaAmigo[]>(this.apiUrl);
  }

  consultarSolicitudesRecibidas(): Observable<RespuestaSolicitudAmistad[]> {
    return this.http.get<RespuestaSolicitudAmistad[]>(`${this.apiUrl}/requests/received`);
  }

  consultarSolicitudesEnviadas(): Observable<RespuestaSolicitudAmistad[]> {
    return this.http.get<RespuestaSolicitudAmistad[]>(`${this.apiUrl}/requests/sent`);
  }

  enviarSolicitud(friendCode: string): Observable<RespuestaSolicitudAmistad> {
    return this.http.post<RespuestaSolicitudAmistad>(`${this.apiUrl}/requests`, { friendCode });
  }

  aceptarSolicitud(requestId: string): Observable<RespuestaSolicitudAmistad> {
    return this.http.post<RespuestaSolicitudAmistad>(`${this.apiUrl}/requests/${requestId}/accept`, {});
  }

  rechazarSolicitud(requestId: string): Observable<RespuestaSolicitudAmistad> {
    return this.http.post<RespuestaSolicitudAmistad>(`${this.apiUrl}/requests/${requestId}/reject`, {});
  }

  consultarPerfil(friendId: string): Observable<RespuestaPerfilAmigo> {
    return this.http.get<RespuestaPerfilAmigo>(`${this.apiUrl}/${friendId}/profile`);
  }

  eliminarAmigo(friendId: string): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${friendId}`);
  }

  bloquearAmigo(friendId: string): Observable<RespuestaSolicitudAmistad> {
    return this.http.post<RespuestaSolicitudAmistad>(`${this.apiUrl}/${friendId}/block`, {});
  }
}
