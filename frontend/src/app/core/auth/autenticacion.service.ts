import { HttpClient, HttpContext } from '@angular/common/http';
import { computed, inject, Injectable, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';

import { obtenerApiUrl } from '../config/api-url';
import { OMITIR_REDIRECCION_AUTH } from './auth-context';

export type TipoMascota = 'DOG' | 'CAT' | 'MONKEY' | 'FERRET' | 'DUCK';

export interface RespuestaUsuario {
  id: string;
  email: string;
  username: string;
  friendCode: string;
  preferredPetSpecies: TipoMascota | null;
  role: string;
  createdAt: string;
  updatedAt: string;
}

export interface RespuestaAutenticacion {
  token: string;
  tokenType: string;
  expiresIn: number;
  user: RespuestaUsuario;
}

export interface RespuestaRegistro {
  email: string;
  username: string;
  message: string;
}

export interface SolicitudLogin {
  email: string;
  password: string;
}

export interface SolicitudRegistro {
  email: string;
  username: string;
  password: string;
  preferredPetSpecies: TipoMascota;
}

@Injectable({
  providedIn: 'root',
})
export class AutenticacionService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = obtenerApiUrl();
  private readonly tokenKey = 'pixelpet_token';
  private readonly userKey = 'pixelpet_user';
  private readonly preferredPetSpeciesKey = 'pixelpet_preferred_pet_species';
  private readonly tokenSignal = signal<string | null>(this.leerTokenGuardado());
  private readonly usuarioActualSignal = signal<RespuestaUsuario | null>(this.leerUsuarioGuardado());

  readonly usuarioActual = this.usuarioActualSignal.asReadonly();
  readonly estaAutenticado = computed(() => this.tokenSignal() !== null);

  constructor() {
    this.migrarSesionTemporalAnterior();
  }

  registrar(solicitud: SolicitudRegistro): Observable<RespuestaRegistro> {
    return this.http
      .post<RespuestaRegistro>(`${this.apiUrl}/auth/register`, solicitud)
      .pipe(tap(() => {
        this.guardarMascotaPreferida(solicitud.preferredPetSpecies);
      }));
  }

  login(solicitud: SolicitudLogin): Observable<RespuestaAutenticacion> {
    return this.http
      .post<RespuestaAutenticacion>(`${this.apiUrl}/auth/login`, solicitud)
      .pipe(tap((respuesta) => this.guardarSesion(respuesta)));
  }

  cargarUsuarioActual(options?: { omitirRedireccionAuth?: boolean }): Observable<RespuestaUsuario> {
    const context = options?.omitirRedireccionAuth
      ? new HttpContext().set(OMITIR_REDIRECCION_AUTH, true)
      : undefined;

    return this.http
      .get<RespuestaUsuario>(`${this.apiUrl}/auth/me`, { context })
      .pipe(tap((usuario) => this.guardarUsuario(usuario)));
  }

  obtenerToken(): string | null {
    const token = this.tokenSignal();
    if (token && this.tokenExpirado(token)) {
      this.cerrarSesion();
      return null;
    }

    return token;
  }

  obtenerMascotaPreferida(): TipoMascota | null {
    const species = this.leerValorGuardado(this.preferredPetSpeciesKey);
    return species === 'DOG' || species === 'CAT' || species === 'MONKEY' || species === 'FERRET' || species === 'DUCK'
      ? species
      : null;
  }

  esAdmin(): boolean {
    return this.usuarioActualSignal()?.role === 'ADMIN';
  }

  cerrarSesion(): void {
    localStorage.removeItem(this.tokenKey);
    localStorage.removeItem(this.userKey);
    localStorage.removeItem(this.preferredPetSpeciesKey);
    sessionStorage.removeItem(this.tokenKey);
    sessionStorage.removeItem(this.userKey);
    sessionStorage.removeItem(this.preferredPetSpeciesKey);
    this.tokenSignal.set(null);
    this.usuarioActualSignal.set(null);
  }

  private guardarMascotaPreferida(species: TipoMascota): void {
    localStorage.setItem(this.preferredPetSpeciesKey, species);
    sessionStorage.removeItem(this.preferredPetSpeciesKey);
  }

  private guardarSesion(respuesta: RespuestaAutenticacion): void {
    localStorage.setItem(this.tokenKey, respuesta.token);
    sessionStorage.removeItem(this.tokenKey);
    this.tokenSignal.set(respuesta.token);
    this.guardarUsuario(respuesta.user);
  }

  private guardarUsuario(usuario: RespuestaUsuario): void {
    localStorage.setItem(this.userKey, JSON.stringify(usuario));
    sessionStorage.removeItem(this.userKey);
    this.usuarioActualSignal.set(usuario);

    if (this.esTipoMascota(usuario.preferredPetSpecies)) {
      this.guardarMascotaPreferida(usuario.preferredPetSpecies);
    }
  }

  private leerUsuarioGuardado(): RespuestaUsuario | null {
    const rawUser = this.leerValorGuardado(this.userKey);
    if (!rawUser) {
      return null;
    }

    try {
      return JSON.parse(rawUser) as RespuestaUsuario;
    } catch {
      localStorage.removeItem(this.userKey);
      sessionStorage.removeItem(this.userKey);
      return null;
    }
  }

  private leerTokenGuardado(): string | null {
    const token = this.leerValorGuardado(this.tokenKey);
    if (!token) {
      return null;
    }

    if (this.tokenExpirado(token)) {
      localStorage.removeItem(this.tokenKey);
      localStorage.removeItem(this.userKey);
      localStorage.removeItem(this.preferredPetSpeciesKey);
      sessionStorage.removeItem(this.tokenKey);
      sessionStorage.removeItem(this.userKey);
      sessionStorage.removeItem(this.preferredPetSpeciesKey);
      return null;
    }

    return token;
  }

  private leerValorGuardado(key: string): string | null {
    return localStorage.getItem(key) ?? sessionStorage.getItem(key);
  }

  private migrarSesionTemporalAnterior(): void {
    this.migrarValorTemporal(this.tokenKey);
    this.migrarValorTemporal(this.userKey);
    this.migrarValorTemporal(this.preferredPetSpeciesKey);
  }

  private migrarValorTemporal(key: string): void {
    const temporalValue = sessionStorage.getItem(key);
    if (temporalValue && !localStorage.getItem(key)) {
      localStorage.setItem(key, temporalValue);
    }

    sessionStorage.removeItem(key);
  }

  private esTipoMascota(species: string | null | undefined): species is TipoMascota {
    return species === 'DOG' || species === 'CAT' || species === 'MONKEY' || species === 'FERRET' || species === 'DUCK';
  }

  private tokenExpirado(token: string): boolean {
    try {
      const [, payload] = token.split('.');
      if (!payload) {
        return true;
      }

      const normalizedPayload = payload.replace(/-/g, '+').replace(/_/g, '/');
      const paddedPayload = normalizedPayload.padEnd(
        normalizedPayload.length + ((4 - normalizedPayload.length % 4) % 4),
        '=',
      );
      const claims = JSON.parse(atob(paddedPayload)) as { exp?: number };

      if (!claims.exp) {
        return true;
      }

      return claims.exp * 1000 <= Date.now();
    } catch {
      return true;
    }
  }
}
