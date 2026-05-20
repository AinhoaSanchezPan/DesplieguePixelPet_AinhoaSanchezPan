import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';

import { AutenticacionService, RespuestaAutenticacion, RespuestaUsuario } from './autenticacion.service';

describe('AutenticacionService', () => {
  let service: AutenticacionService;
  let httpMock: HttpTestingController;

  const usuario: RespuestaUsuario = {
    id: 'user-id',
    email: 'pixel@pixelpet.test',
    username: 'pixel',
    friendCode: 'PX-ABC123',
    preferredPetSpecies: 'DUCK',
    role: 'USER',
    createdAt: '2026-05-20T00:00:00Z',
    updatedAt: '2026-05-20T00:00:00Z',
  };

  beforeEach(() => {
    localStorage.clear();
    sessionStorage.clear();

    TestBed.configureTestingModule({
      providers: [AutenticacionService, provideHttpClient(), provideHttpClientTesting()],
    });

    service = TestBed.inject(AutenticacionService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
    localStorage.clear();
    sessionStorage.clear();
  });

  it('should store preferred pet after successful registration', () => {
    service
      .registrar({
        email: 'pixel@pixelpet.test',
        username: 'pixel',
        password: 'Password123!',
        preferredPetSpecies: 'FERRET',
      })
      .subscribe((respuesta) => {
        expect(respuesta.message).toBe('Cuenta creada correctamente.');
      });

    const request = httpMock.expectOne('http://localhost:8080/api/auth/register');
    expect(request.request.method).toBe('POST');
    expect(request.request.body.preferredPetSpecies).toBe('FERRET');
    request.flush({
      email: 'pixel@pixelpet.test',
      username: 'pixel',
      message: 'Cuenta creada correctamente.',
    });

    expect(service.obtenerMascotaPreferida()).toBe('FERRET');
    expect(localStorage.getItem('pixelpet_preferred_pet_species')).toBe('FERRET');
  });

  it('should store token and user after login', () => {
    const respuesta: RespuestaAutenticacion = {
      token: tokenConExpiracion(Math.floor(Date.now() / 1000) + 3600),
      tokenType: 'Bearer',
      expiresIn: 86_400_000,
      user: usuario,
    };

    service.login({ email: usuario.email, password: 'Password123!' }).subscribe((login) => {
      expect(login.user.username).toBe('pixel');
    });

    const request = httpMock.expectOne('http://localhost:8080/api/auth/login');
    expect(request.request.method).toBe('POST');
    request.flush(respuesta);

    expect(service.obtenerToken()).toBe(respuesta.token);
    expect(service.usuarioActual()?.email).toBe(usuario.email);
    expect(service.obtenerMascotaPreferida()).toBe('DUCK');
    expect(localStorage.getItem('pixelpet_user')).toContain('"username":"pixel"');
  });

  it('should clear session when token is expired', () => {
    service.login({
      email: usuario.email,
      password: 'Password123!',
    }).subscribe();

    const request = httpMock.expectOne('http://localhost:8080/api/auth/login');
    request.flush({
      token: tokenConExpiracion(Math.floor(Date.now() / 1000) - 60),
      tokenType: 'Bearer',
      expiresIn: 86_400_000,
      user: usuario,
    });

    expect(service.obtenerToken()).toBeNull();
    expect(localStorage.getItem('pixelpet_token')).toBeNull();
    expect(localStorage.getItem('pixelpet_user')).toBeNull();
  });

  it('should load and persist current user', () => {
    service.cargarUsuarioActual().subscribe((respuesta) => {
      expect(respuesta.friendCode).toBe('PX-ABC123');
    });

    const request = httpMock.expectOne('http://localhost:8080/api/auth/me');
    expect(request.request.method).toBe('GET');
    request.flush(usuario);

    expect(service.usuarioActual()?.friendCode).toBe('PX-ABC123');
    expect(service.obtenerMascotaPreferida()).toBe('DUCK');
  });
});

function tokenConExpiracion(exp: number): string {
  const payload = btoa(JSON.stringify({ exp }))
    .replace(/\+/g, '-')
    .replace(/\//g, '_')
    .replace(/=+$/, '');

  return `header.${payload}.signature`;
}
