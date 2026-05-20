import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { catchError, map, of } from 'rxjs';

import { AutenticacionService } from './autenticacion.service';

export const invitadoGuard: CanActivateFn = () => {
  const autenticacionService = inject(AutenticacionService);
  const router = inject(Router);

  const token = autenticacionService.obtenerToken();
  if (!token) {
    return true;
  }

  return autenticacionService.cargarUsuarioActual({ omitirRedireccionAuth: true }).pipe(
    map(() => router.createUrlTree(['/inicio'])),
    catchError(() => {
      autenticacionService.cerrarSesion();
      return of(true);
    }),
  );
};
