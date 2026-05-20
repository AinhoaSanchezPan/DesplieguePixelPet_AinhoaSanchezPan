import { TestBed } from '@angular/core/testing';

import { RespuestaProgresoLogro } from '../logro/logro.service';
import { NotificacionesSocialesService } from './notificaciones-sociales.service';

describe('NotificacionesSocialesService', () => {
  let service: NotificacionesSocialesService;

  const logroCompletado: RespuestaProgresoLogro = {
    achievement: {
      id: 'achievement-id',
      code: 'FIRST_FEED',
      name: 'Primer bocado',
      description: 'Da de comer por primera vez.',
      conditionType: 'FEED_COUNT',
      targetValue: 1,
      rewardItemCode: 'apple',
      rewardQuantity: 1,
      createdAt: '2026-05-20T00:00:00Z',
    },
    currentValue: 1,
    targetValue: 1,
    progressPercent: 100,
    unlocked: true,
    claimed: false,
    unlockedAt: '2026-05-20T00:00:00Z',
    claimedAt: null,
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [NotificacionesSocialesService],
    });

    service = TestBed.inject(NotificacionesSocialesService);
  });

  it('should show completed unclaimed achievements in notices', () => {
    service.actualizarLogrosCompletados([logroCompletado]);

    expect(service.total()).toBe(1);
    expect(service.avisos()).toContainEqual({
      id: 'achievement-achievement-id',
      icon: 'bi-trophy-fill',
      title: 'Logro completado',
      detail: 'Primer bocado',
      panel: 'logros',
    });
  });

  it('should remove achievement notice when it is already claimed', () => {
    service.actualizarLogrosCompletados([{ ...logroCompletado, claimed: true }]);

    expect(service.total()).toBe(0);
    expect(service.avisos()).toEqual([]);
  });
});
