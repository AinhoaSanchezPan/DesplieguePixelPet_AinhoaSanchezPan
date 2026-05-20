import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { obtenerApiUrl } from '../config/api-url';

export interface RespuestaLogro {
  id: string;
  code: string;
  name: string;
  description: string;
  conditionType: TipoCondicionLogro;
  targetValue: number;
  rewardItemCode: string;
  rewardQuantity: number;
  createdAt: string;
}

export interface RespuestaLogroUsuario {
  id: string;
  userId: string;
  achievement: RespuestaLogro;
  unlockedAt: string;
  claimedAt: string | null;
}

export interface RespuestaProgresoLogro {
  achievement: RespuestaLogro;
  currentValue: number;
  targetValue: number;
  progressPercent: number;
  unlocked: boolean;
  claimed: boolean;
  unlockedAt: string | null;
  claimedAt: string | null;
}

export type TipoCondicionLogro =
  | 'FEED_COUNT'
  | 'PLAY_COUNT'
  | 'PET_LEVEL'
  | 'PET_STAGE_ADULT'
  | 'ACTION_COUNT';

@Injectable({
  providedIn: 'root',
})
export class LogroService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = obtenerApiUrl();

  consultarUsuario(): Observable<RespuestaProgresoLogro[]> {
    return this.http.get<RespuestaProgresoLogro[]>(`${this.apiUrl}/users/me/achievements/progress`);
  }

  reclamar(achievementId: string): Observable<RespuestaProgresoLogro> {
    return this.http.post<RespuestaProgresoLogro>(
      `${this.apiUrl}/users/me/achievements/${achievementId}/claim`,
      {}
    );
  }
}
