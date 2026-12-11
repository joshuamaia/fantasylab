import { Routes } from '@angular/router';
import { adminGuard, authGuard, guestGuard } from './core/guards';

export const routes: Routes = [
  {
    path: 'login',
    canActivate: [guestGuard],
    loadComponent: () => import('./features/auth/login.component').then(m => m.LoginComponent),
    title: 'FantasyLab · Login'
  },
  {
    path: '',
    canActivate: [authGuard],
    loadComponent: () => import('./layout/shell.component').then(m => m.ShellComponent),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      {
        path: 'dashboard',
        loadComponent: () => import('./features/dashboard/dashboard.component').then(m => m.DashboardComponent),
        title: 'FantasyLab · Dashboard'
      },
      {
        path: 'market',
        loadComponent: () => import('./features/market/market.component').then(m => m.MarketComponent),
        title: 'FantasyLab · Market'
      },
      {
        path: 'lineup',
        loadComponent: () => import('./features/lineup/lineup.component').then(m => m.LineupComponent),
        title: 'FantasyLab · Lineup'
      },
      {
        path: 'live',
        loadComponent: () => import('./features/simulation/live.component').then(m => m.LiveComponent),
        title: 'FantasyLab · Live'
      },
      {
        path: 'championship',
        loadComponent: () => import('./features/championship/championship.component')
          .then(m => m.ChampionshipComponent),
        title: 'FantasyLab · Championship'
      },
      {
        path: 'ranking',
        loadComponent: () => import('./features/ranking/ranking.component').then(m => m.RankingComponent),
        title: 'FantasyLab · Rankings'
      },
      {
        path: 'history',
        loadComponent: () => import('./features/history/history.component').then(m => m.HistoryComponent),
        title: 'FantasyLab · History'
      },
      {
        path: 'players/:id',
        loadComponent: () => import('./features/market/player-detail.component').then(m => m.PlayerDetailComponent),
        title: 'FantasyLab · Player'
      },
      {
        path: 'rules',
        loadComponent: () => import('./features/rules/rules.component').then(m => m.RulesComponent),
        title: 'FantasyLab · Rules'
      },
      {
        path: 'admin',
        canActivate: [adminGuard],
        loadComponent: () => import('./features/administration/admin.component').then(m => m.AdminComponent),
        title: 'FantasyLab · Admin'
      }
    ]
  },
  { path: '**', redirectTo: 'dashboard' }
];
