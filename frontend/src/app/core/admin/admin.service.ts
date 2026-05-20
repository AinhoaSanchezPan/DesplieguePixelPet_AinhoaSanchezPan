import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { obtenerApiUrl } from '../config/api-url';

export interface Pagina<T> {
  content: T[];
  number: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface RespuestaAdminUsuario {
  id: string;
  email: string;
  username: string;
  friendCode: string;
  role: 'USER' | 'ADMIN';
  enabled: boolean;
  deleted: boolean;
  disabledAt: string | null;
  deletedAt: string | null;
  lockedUntil: string | null;
  lastLoginAt: string | null;
  createdAt: string;
  updatedAt: string;
  hasPet: boolean;
  petName: string | null;
  petSpecies: string | null;
  petStage: string | null;
}

export interface RespuestaActividadCuenta {
  id: string;
  eventType: string;
  description: string | null;
  actorUsername: string | null;
  ipAddress: string | null;
  userAgent: string | null;
  createdAt: string;
}

export interface RespuestaAuditoriaAdmin {
  id: string;
  adminUsername: string | null;
  targetUsername: string | null;
  action: string;
  reason: string | null;
  metadata: string | null;
  createdAt: string;
}

export interface RespuestaAdminResumen {
  totalUsers: number;
  adminUsers: number;
  disabledUsers: number;
}

export interface RespuestaResetPassword {
  userId: string;
  temporaryPassword: string;
  message: string;
}

@Injectable({
  providedIn: 'root',
})
export class AdminService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${obtenerApiUrl()}/admin`;

  consultarResumen(): Observable<RespuestaAdminResumen> {
    return this.http.get<RespuestaAdminResumen>(`${this.apiUrl}/dashboard`);
  }

  listarUsuarios(search = '', page = 0, size = 20): Observable<Pagina<RespuestaAdminUsuario>> {
    return this.http.get<Pagina<RespuestaAdminUsuario>>(`${this.apiUrl}/users`, {
      params: {
        search,
        page,
        size,
      },
    });
  }

  obtenerUsuario(userId: string): Observable<RespuestaAdminUsuario> {
    return this.http.get<RespuestaAdminUsuario>(`${this.apiUrl}/users/${userId}`);
  }

  consultarActividad(userId: string): Observable<RespuestaActividadCuenta[]> {
    return this.http.get<RespuestaActividadCuenta[]>(`${this.apiUrl}/users/${userId}/activity`);
  }

  consultarAuditoria(): Observable<RespuestaAuditoriaAdmin[]> {
    return this.http.get<RespuestaAuditoriaAdmin[]>(`${this.apiUrl}/audit-logs`);
  }

  activarUsuario(userId: string, reason: string): Observable<RespuestaAdminUsuario> {
    return this.http.patch<RespuestaAdminUsuario>(`${this.apiUrl}/users/${userId}/enable`, { reason });
  }

  desactivarUsuario(userId: string, reason: string): Observable<RespuestaAdminUsuario> {
    return this.http.patch<RespuestaAdminUsuario>(`${this.apiUrl}/users/${userId}/disable`, { reason });
  }

  eliminarUsuario(userId: string, reason: string): Observable<RespuestaAdminUsuario> {
    return this.http.request<RespuestaAdminUsuario>('DELETE', `${this.apiUrl}/users/${userId}`, {
      body: { reason },
    });
  }

  cambiarRol(userId: string, role: 'USER' | 'ADMIN', reason: string): Observable<RespuestaAdminUsuario> {
    return this.http.patch<RespuestaAdminUsuario>(`${this.apiUrl}/users/${userId}/role`, { role, reason });
  }

  resetearPassword(userId: string, reason: string): Observable<RespuestaResetPassword> {
    return this.http.post<RespuestaResetPassword>(`${this.apiUrl}/users/${userId}/reset-password`, { reason });
  }
}
