import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';

import { OMITIR_REDIRECCION_AUTH } from './auth-context';
import { AutenticacionService } from './autenticacion.service';

export const autenticacionInterceptor: HttpInterceptorFn = (request, next) => {
  const autenticacionService = inject(AutenticacionService);
  const router = inject(Router);
  const token = autenticacionService.obtenerToken();

  const authenticatedRequest = token
    ? request.clone({
        setHeaders: {
          Authorization: `Bearer ${token}`,
        },
      })
    : request;

  return next(authenticatedRequest).pipe(
    catchError((error: unknown) => {
      if (error instanceof HttpErrorResponse && error.status === 401 && debeCerrarSesion(request.url)) {
        autenticacionService.cerrarSesion();
        if (!request.context.get(OMITIR_REDIRECCION_AUTH) && !esRutaInvitada(router.url)) {
          router.navigate(['/acceso']);
        }
      }

      return throwError(() => error);
    }),
  );
};

function debeCerrarSesion(url: string): boolean {
  return !url.includes('/auth/login')
    && !url.includes('/auth/register');
}

function esRutaInvitada(url: string): boolean {
  return url.startsWith('/acceso')
    || url.startsWith('/login')
    || url.startsWith('/registro');
}
