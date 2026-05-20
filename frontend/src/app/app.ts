import { Component, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

import { AutenticacionService } from './core/auth/autenticacion.service';
import { NotificacionesSocialesService } from './core/notificaciones-sociales/notificaciones-sociales.service';

@Component({
  selector: 'app-root',
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  templateUrl: './app.html',
  styleUrl: './app.scss'
})
export class App {
  private readonly router = inject(Router);
  protected readonly autenticacionService = inject(AutenticacionService);
  protected readonly notificacionesSocialesService = inject(NotificacionesSocialesService);
  protected readonly avisosAbiertos = signal(false);

  protected cerrarSesion(): void {
    this.autenticacionService.cerrarSesion();
    this.notificacionesSocialesService.limpiar();
    this.avisosAbiertos.set(false);
    void this.router.navigateByUrl('/acceso');
  }

  protected alternarAvisos(): void {
    this.avisosAbiertos.update((abierto) => !abierto);
  }

  protected abrirAviso(panel: 'amigos' | 'rutinas' | 'logros'): void {
    this.avisosAbiertos.set(false);
    void this.router.navigate(['/inicio'], { queryParams: { panel } });
  }

  protected mostrarFooter(): boolean {
    const ruta = this.router.url.split('?')[0];
    return ruta === '/'
      || ruta === '/acceso'
      || ruta === '/login'
      || ruta === '/registro'
      || ruta === '/privacidad'
      || ruta === '/terminos';
  }
}
