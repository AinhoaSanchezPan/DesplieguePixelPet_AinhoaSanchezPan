import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { finalize } from 'rxjs';

import {
  AdminService,
  Pagina,
  RespuestaActividadCuenta,
  RespuestaAdminResumen,
  RespuestaAdminUsuario,
  RespuestaAuditoriaAdmin,
} from '../../core/admin/admin.service';

@Component({
  selector: 'app-admin',
  imports: [DatePipe, ReactiveFormsModule, RouterLink],
  templateUrl: './admin.html',
  styleUrl: './admin.scss',
})
export class AdminPage {
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly adminService = inject(AdminService);

  protected readonly cargando = signal(false);
  protected readonly accionando = signal(false);
  protected readonly error = signal('');
  protected readonly mensaje = signal('');
  protected readonly passwordTemporal = signal('');
  protected readonly resumen = signal<RespuestaAdminResumen | null>(null);
  protected readonly paginaUsuarios = signal<Pagina<RespuestaAdminUsuario> | null>(null);
  protected readonly usuarioSeleccionado = signal<RespuestaAdminUsuario | null>(null);
  protected readonly actividad = signal<RespuestaActividadCuenta[]>([]);
  protected readonly auditoria = signal<RespuestaAuditoriaAdmin[]>([]);

  protected readonly filtrosForm = this.fb.group({
    search: [''],
  });

  protected readonly accionForm = this.fb.group({
    reason: [''],
  });

  constructor() {
    this.cargarPanel();
  }

  protected cargarPanel(page = 0): void {
    this.error.set('');
    this.cargando.set(true);
    const selectedId = this.usuarioSeleccionado()?.id;

    this.adminService.consultarResumen().subscribe({
      next: (resumen) => this.resumen.set(resumen),
      error: (error: unknown) => this.error.set(this.obtenerMensajeError(error)),
    });

    this.adminService.consultarAuditoria().subscribe({
      next: (auditoria) => this.auditoria.set(auditoria),
      error: () => this.auditoria.set([]),
    });

    this.adminService
      .listarUsuarios(this.filtrosForm.controls.search.value, page)
      .pipe(finalize(() => this.cargando.set(false)))
      .subscribe({
        next: (pagina) => {
          this.paginaUsuarios.set(pagina);

          const usuarioActualizado = selectedId
            ? pagina.content.find((usuario) => usuario.id === selectedId)
            : null;

          if (usuarioActualizado) {
            this.seleccionarUsuario(usuarioActualizado);
          } else if (!this.usuarioSeleccionado() && pagina.content.length > 0) {
            this.seleccionarUsuario(pagina.content[0]);
          } else if (pagina.content.length === 0) {
            this.usuarioSeleccionado.set(null);
            this.actividad.set([]);
          }
        },
        error: (error: unknown) => this.error.set(this.obtenerMensajeError(error)),
      });
  }

  protected seleccionarUsuario(usuario: RespuestaAdminUsuario): void {
    this.usuarioSeleccionado.set(usuario);
    this.passwordTemporal.set('');
    this.adminService.consultarActividad(usuario.id).subscribe({
      next: (actividad) => this.actividad.set(actividad),
      error: () => this.actividad.set([]),
    });
  }

  protected buscar(): void {
    this.usuarioSeleccionado.set(null);
    this.cargarPanel(0);
  }

  protected cambiarPagina(delta: number): void {
    const pagina = this.paginaUsuarios();
    if (!pagina) {
      return;
    }

    const nextPage = pagina.number + delta;
    if (nextPage < 0 || nextPage >= pagina.totalPages) {
      return;
    }

    this.cargarPanel(nextPage);
  }

  protected desactivar(usuario: RespuestaAdminUsuario): void {
    if (!window.confirm(`¿Desactivar la cuenta de ${usuario.username}?`)) {
      return;
    }

    this.ejecutarAccion(() => this.adminService.desactivarUsuario(usuario.id, this.accionForm.controls.reason.value));
  }

  protected activar(usuario: RespuestaAdminUsuario): void {
    this.ejecutarAccion(() => this.adminService.activarUsuario(usuario.id, this.accionForm.controls.reason.value));
  }

  protected eliminar(usuario: RespuestaAdminUsuario): void {
    if (!window.confirm(`¿Eliminar la cuenta de ${usuario.username}? Se liberará su correo y nombre de usuario para poder registrarlos de nuevo.`)) {
      return;
    }

    this.ejecutarAccion(() => this.adminService.eliminarUsuario(usuario.id, this.accionForm.controls.reason.value));
  }

  protected cambiarRol(usuario: RespuestaAdminUsuario): void {
    const nextRole = usuario.role === 'ADMIN' ? 'USER' : 'ADMIN';
    if (!window.confirm(`¿Cambiar rol de ${usuario.username} a ${this.etiquetaRol(nextRole)}?`)) {
      return;
    }

    this.ejecutarAccion(() => this.adminService.cambiarRol(usuario.id, nextRole, this.accionForm.controls.reason.value));
  }

  protected resetearPassword(usuario: RespuestaAdminUsuario): void {
    if (!window.confirm(`¿Generar una contraseña temporal para ${usuario.username}?`)) {
      return;
    }

    this.error.set('');
    this.mensaje.set('');
    this.passwordTemporal.set('');
    this.accionando.set(true);
    this.adminService
      .resetearPassword(usuario.id, this.accionForm.controls.reason.value)
      .pipe(finalize(() => this.accionando.set(false)))
      .subscribe({
        next: (respuesta) => {
          this.passwordTemporal.set(respuesta.temporaryPassword);
          this.mensaje.set(respuesta.message);
          this.refrescarUsuario(usuario.id);
        },
        error: (error: unknown) => this.error.set(this.obtenerMensajeError(error)),
      });
  }

  protected estadoUsuario(usuario: RespuestaAdminUsuario): string {
    if (usuario.deleted) {
      return 'Eliminada';
    }

    return usuario.enabled ? 'Activa' : 'Desactivada';
  }

  protected etiquetaRol(role: RespuestaAdminUsuario['role']): string {
    const roles: Record<RespuestaAdminUsuario['role'], string> = {
      ADMIN: 'Administrador',
      USER: 'Usuario',
    };

    return roles[role];
  }

  protected etiquetaEventoCuenta(eventType: string): string {
    const events: Record<string, string> = {
      REGISTER: 'Registro',
      LOGIN_SUCCESS: 'Acceso correcto',
      LOGIN_FAILED: 'Acceso fallido',
      PASSWORD_RESET_REQUESTED: 'Restablecimiento solicitado',
      PASSWORD_CHANGED: 'Contraseña cambiada',
      ACCOUNT_DISABLED: 'Cuenta desactivada',
      ACCOUNT_ENABLED: 'Cuenta reactivada',
      ACCOUNT_DELETED: 'Cuenta eliminada',
      ROLE_CHANGED: 'Rol cambiado',
      ADMIN_ACTION: 'Acción administrativa',
    };

    return events[eventType] ?? eventType;
  }

  protected etiquetaAccionAuditoria(action: string): string {
    const actions: Record<string, string> = {
      ACCOUNT_DISABLED: 'Cuenta desactivada',
      ACCOUNT_ENABLED: 'Cuenta reactivada',
      ACCOUNT_DELETED: 'Cuenta eliminada',
      ROLE_CHANGED: 'Rol cambiado',
      PASSWORD_RESET: 'Contraseña restablecida',
    };

    return actions[action] ?? action;
  }

  private ejecutarAccion(accion: () => ReturnType<AdminService['activarUsuario']>): void {
    this.error.set('');
    this.mensaje.set('');
    this.passwordTemporal.set('');
    this.accionando.set(true);
    accion()
      .pipe(finalize(() => this.accionando.set(false)))
      .subscribe({
        next: (usuario) => {
          this.mensaje.set('Acción aplicada correctamente.');
          this.accionForm.reset();
          this.usuarioSeleccionado.set(usuario);
          this.refrescarUsuario(usuario.id);
          this.cargarPanel(this.paginaUsuarios()?.number ?? 0);
        },
        error: (error: unknown) => this.error.set(this.obtenerMensajeError(error)),
      });
  }

  private refrescarUsuario(userId: string): void {
    this.adminService.obtenerUsuario(userId).subscribe({
      next: (usuario) => this.seleccionarUsuario(usuario),
      error: () => undefined,
    });
  }

  private obtenerMensajeError(error: unknown): string {
    if (error instanceof HttpErrorResponse && typeof error.error?.message === 'string') {
      return error.error.message;
    }

    return 'No se pudo completar la acción de administración.';
  }
}
