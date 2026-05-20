import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { obtenerApiUrl } from '../config/api-url';
import { RespuestaMascota } from '../mascota/mascota.service';

export interface RespuestaObjeto {
  id: string;
  code: string;
  name: string;
  description: string;
  type: TipoObjeto;
  effectType: TipoEfectoObjeto;
  effectValue: number;
  imageUrl: string | null;
  createdAt: string;
}

export interface RespuestaObjetoInventario {
  id: string;
  userId: string;
  item: RespuestaObjeto;
  quantity: number;
  createdAt: string;
  updatedAt: string;
}

export type TipoObjeto = 'FOOD' | 'MEDICINE' | 'TOY' | 'HYGIENE' | 'ACCESSORY';
export type TipoEfectoObjeto = 'SATIETY' | 'HAPPINESS' | 'ENERGY' | 'HYGIENE' | 'HEALTH';

@Injectable({
  providedIn: 'root',
})
export class InventarioService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${obtenerApiUrl()}/inventory`;

  consultar(): Observable<RespuestaObjetoInventario[]> {
    return this.http.get<RespuestaObjetoInventario[]>(this.apiUrl);
  }

  usarObjeto(itemId: string): Observable<RespuestaMascota> {
    return this.http.post<RespuestaMascota>(`${this.apiUrl}/use-item`, { itemId });
  }
}
