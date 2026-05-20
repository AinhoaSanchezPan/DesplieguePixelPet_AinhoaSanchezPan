import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { obtenerApiUrl } from '../config/api-url';

export interface RespuestaTareaRutinaDiaria {
  code: string;
  title: string;
  description: string;
  icon: string;
  currentValue: number;
  targetValue: number;
  completed: boolean;
}

export interface RespuestaRecompensaRutinaDiaria {
  itemCode: string;
  itemName: string;
  quantity: number;
}

export interface RespuestaRutinaDiaria {
  routineDate: string;
  completedTasks: number;
  totalTasks: number;
  readyToClaim: boolean;
  rewardClaimed: boolean;
  tasks: RespuestaTareaRutinaDiaria[];
  rewards: RespuestaRecompensaRutinaDiaria[];
}

@Injectable({
  providedIn: 'root',
})
export class RutinaDiariaService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${obtenerApiUrl()}/daily-routines`;

  consultarActual(): Observable<RespuestaRutinaDiaria> {
    return this.http.get<RespuestaRutinaDiaria>(`${this.apiUrl}/current`);
  }

  reclamar(): Observable<RespuestaRutinaDiaria> {
    return this.http.post<RespuestaRutinaDiaria>(`${this.apiUrl}/claim`, {});
  }
}
