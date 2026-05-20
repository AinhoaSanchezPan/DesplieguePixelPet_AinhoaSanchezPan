import { Routes } from '@angular/router';

import { adminGuard } from './core/auth/admin.guard';
import { autenticadoGuard } from './core/auth/autenticado.guard';
import { invitadoGuard } from './core/auth/invitado.guard';

export const routes: Routes = [
  {
    path: '',
    pathMatch: 'full',
    redirectTo: 'acceso',
  },
  {
    path: 'acceso',
    canActivate: [invitadoGuard],
    loadComponent: () => import('./features/acceso/acceso').then((module) => module.AccesoPage),
  },
  {
    path: 'inicio',
    canActivate: [autenticadoGuard],
    loadComponent: () => import('./features/inicio/inicio').then((module) => module.InicioPage),
  },
  {
    path: 'admin',
    canActivate: [adminGuard],
    loadComponent: () => import('./features/admin/admin').then((module) => module.AdminPage),
  },
  {
    path: 'login',
    canActivate: [invitadoGuard],
    loadComponent: () =>
      import('./features/inicio-sesion/inicio-sesion').then((module) => module.InicioSesionPage),
  },
  {
    path: 'registro',
    canActivate: [invitadoGuard],
    loadComponent: () => import('./features/registro/registro').then((module) => module.RegistroPage),
  },
  {
    path: 'privacidad',
    loadComponent: () => import('./features/privacidad/privacidad').then((module) => module.PrivacidadPage),
  },
  {
    path: 'terminos',
    loadComponent: () => import('./features/terminos/terminos').then((module) => module.TerminosPage),
  },
  {
    path: '**',
    redirectTo: 'acceso',
  },
];
