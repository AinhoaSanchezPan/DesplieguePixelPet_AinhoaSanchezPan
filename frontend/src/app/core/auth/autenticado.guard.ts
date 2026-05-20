import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

import { AutenticacionService } from './autenticacion.service';

export const autenticadoGuard: CanActivateFn = () => {
  const autenticacionService = inject(AutenticacionService);
  const router = inject(Router);

  if (autenticacionService.obtenerToken()) {
    return true;
  }

  return router.createUrlTree(['/acceso']);
};
