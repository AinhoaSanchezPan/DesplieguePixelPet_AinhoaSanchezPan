import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

import { AutenticacionService } from './autenticacion.service';

export const adminGuard: CanActivateFn = () => {
  const autenticacionService = inject(AutenticacionService);
  const router = inject(Router);

  if (!autenticacionService.obtenerToken()) {
    return router.createUrlTree(['/acceso']);
  }

  if (autenticacionService.esAdmin()) {
    return true;
  }

  return router.createUrlTree(['/inicio']);
};
