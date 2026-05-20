import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';

import { MascotaService, RespuestaMascota } from './mascota.service';

describe('MascotaService', () => {
  let service: MascotaService;
  let httpMock: HttpTestingController;

  const mascota: RespuestaMascota = {
    id: 'pet-id',
    userId: 'user-id',
    name: 'Pixel',
    species: 'PIXELPET',
    stage: 'BABY',
    mood: 'NORMAL',
    satiety: 80,
    happiness: 80,
    energy: 80,
    hygiene: 80,
    health: 100,
    experience: 0,
    level: 1,
    alive: true,
    sleeping: false,
    birthDate: '2026-05-12T00:00:00Z',
    lastUpdate: '2026-05-12T00:00:00Z',
    createdAt: '2026-05-12T00:00:00Z',
    updatedAt: '2026-05-12T00:00:00Z',
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [MascotaService, provideHttpClient(), provideHttpClientTesting()],
    });

    service = TestBed.inject(MascotaService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('should request current pet', () => {
    service.obtenerActual().subscribe((respuesta) => {
      expect(respuesta.name).toBe('Pixel');
    });

    const request = httpMock.expectOne('http://localhost:8080/api/pets/current');
    expect(request.request.method).toBe('GET');
    request.flush(mascota);
  });

  it('should call action endpoint', () => {
    service.ejecutarAccion('feed').subscribe((respuesta) => {
      expect(respuesta.satiety).toBe(80);
    });

    const request = httpMock.expectOne('http://localhost:8080/api/pets/current/feed');
    expect(request.request.method).toBe('POST');
    request.flush(mascota);
  });

  it('should call detailed action endpoint', () => {
    service.ejecutarOpcionAccion({ action: 'feed', option: 'apple' }).subscribe((respuesta) => {
      expect(respuesta.name).toBe('Pixel');
    });

    const request = httpMock.expectOne('http://localhost:8080/api/pets/current/action');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({ action: 'feed', option: 'apple' });
    request.flush(mascota);
  });
});
