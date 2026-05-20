import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';

import { AdminService, RespuestaAdminUsuario } from './admin.service';

describe('AdminService', () => {
  let service: AdminService;
  let httpMock: HttpTestingController;

  const usuario: RespuestaAdminUsuario = {
    id: 'user-id',
    email: 'pixel@pixelpet.test',
    username: 'pixel',
    friendCode: 'PX-ABC123',
    role: 'USER',
    enabled: true,
    deleted: false,
    disabledAt: null,
    deletedAt: null,
    lockedUntil: null,
    lastLoginAt: null,
    createdAt: '2026-05-20T00:00:00Z',
    updatedAt: '2026-05-20T00:00:00Z',
    hasPet: true,
    petName: 'Pixel',
    petSpecies: 'DOG',
    petStage: 'BABY',
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [AdminService, provideHttpClient(), provideHttpClientTesting()],
    });

    service = TestBed.inject(AdminService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('should request dashboard summary', () => {
    service.consultarResumen().subscribe((resumen) => {
      expect(resumen.totalUsers).toBe(4);
    });

    const request = httpMock.expectOne('http://localhost:8080/api/admin/dashboard');
    expect(request.request.method).toBe('GET');
    request.flush({ totalUsers: 4, adminUsers: 1, disabledUsers: 0 });
  });

  it('should pass search and pagination params when listing users', () => {
    service.listarUsuarios('pix', 2, 10).subscribe((pagina) => {
      expect(pagina.content[0].username).toBe('pixel');
    });

    const request = httpMock.expectOne(
      'http://localhost:8080/api/admin/users?search=pix&page=2&size=10',
    );
    expect(request.request.method).toBe('GET');
    request.flush({
      content: [usuario],
      number: 2,
      size: 10,
      totalElements: 1,
      totalPages: 3,
    });
  });

  it('should send reason when disabling user', () => {
    service.desactivarUsuario(usuario.id, 'Revisión de seguridad').subscribe((respuesta) => {
      expect(respuesta.enabled).toBe(false);
    });

    const request = httpMock.expectOne('http://localhost:8080/api/admin/users/user-id/disable');
    expect(request.request.method).toBe('PATCH');
    expect(request.request.body).toEqual({ reason: 'Revisión de seguridad' });
    request.flush({ ...usuario, enabled: false });
  });

  it('should send body with DELETE user request', () => {
    service.eliminarUsuario(usuario.id, 'Solicitud del usuario').subscribe((respuesta) => {
      expect(respuesta.deleted).toBe(true);
    });

    const request = httpMock.expectOne('http://localhost:8080/api/admin/users/user-id');
    expect(request.request.method).toBe('DELETE');
    expect(request.request.body).toEqual({ reason: 'Solicitud del usuario' });
    request.flush({ ...usuario, deleted: true });
  });
});
