import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () =>
      import('./pages/campaign-dashboard/campaign-dashboard.page').then(
        (m) => m.CampaignDashboardPage,
      ),
  },
  { path: '**', redirectTo: '' },
];
