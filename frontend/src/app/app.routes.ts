import { Routes } from '@angular/router';
import { authGuard, guestGuard } from './core/guards/auth.guards';

export const routes: Routes = [
  {
    path: 'login',
    title: 'Ingresar',
    canActivate: [guestGuard],
    loadComponent: () => import('./features/auth/pages/login.page').then((m) => m.LoginPage),
  },
  {
    path: 'cambiar-clave',
    title: 'Cambiar contraseña',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/auth/pages/change-password.page').then((m) => m.ChangePasswordPage),
  },
  {
    path: '',
    canActivate: [authGuard],
    loadComponent: () => import('./layout/shell/shell').then((m) => m.Shell),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'panel' },
      { path: 'panel', title: 'Panel', loadComponent: () => import('./features/dashboard/pages/dashboard.page').then((m) => m.DashboardPage) },
      { path: 'estacionamiento', title: 'Estacionamiento', loadComponent: () => import('./features/parking/pages/parking.page').then((m) => m.ParkingPage) },
      { path: 'reportes', title: 'Reportes', loadComponent: () => import('./features/reports/pages/reports.page').then((m) => m.ReportsPage) },
      { path: 'tarifas', title: 'Tarifas', loadComponent: () => import('./features/tariffs/pages/tariffs.page').then((m) => m.TariffsPage) },
      { path: 'local', title: 'Mi local', loadComponent: () => import('./features/business/pages/business.page').then((m) => m.BusinessPage) },
      { path: 'perfil', title: 'Perfil', loadComponent: () => import('./features/profile/pages/profile.page').then((m) => m.ProfilePage) },
    ],
  },
  { path: '**', redirectTo: '' },
];
