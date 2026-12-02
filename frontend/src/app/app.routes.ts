import { Routes } from '@angular/router';
import { authGuard, roleGuard } from './core/guards/auth.guard';
import { PublicLayoutComponent } from './layout/public-layout.component';
import { DashboardLayoutComponent } from './layout/dashboard-layout.component';

export const routes: Routes = [
  {
    path: '',
    component: PublicLayoutComponent,
    children: [
      {
        path: '',
        loadComponent: () => import('./public/home.component').then((m) => m.HomeComponent),
      },
      {
        path: 'about',
        loadComponent: () => import('./public/about.component').then((m) => m.AboutComponent),
      },
      {
        path: 'how-it-works',
        loadComponent: () => import('./public/how-it-works.component').then((m) => m.HowItWorksComponent),
      },
      {
        path: 'issues',
        loadComponent: () => import('./public/issue-explorer.component').then((m) => m.IssueExplorerComponent),
      },
      {
        path: 'campaigns',
        loadComponent: () => import('./public/campaign-explorer.component').then((m) => m.CampaignExplorerComponent),
      },
      {
        path: 'animalcare',
        loadComponent: () => import('./public/animalcare-public.component').then((m) => m.AnimalCarePublicComponent),
      },
      {
        path: 'organizations',
        loadComponent: () => import('./public/organizations-public.component').then((m) => m.OrganizationsPublicComponent),
      },
      {
        path: 'impact',
        loadComponent: () => import('./public/impact-stories-public.component').then((m) => m.ImpactStoriesPublicComponent),
      },
      {
        path: 'contact',
        loadComponent: () => import('./public/contact.component').then((m) => m.ContactComponent),
      },
      {
        path: 'privacy',
        loadComponent: () => import('./public/privacy.component').then((m) => m.PrivacyComponent),
      },
      {
        path: 'terms',
        loadComponent: () => import('./public/terms.component').then((m) => m.TermsComponent),
      },
      {
        path: 'login',
        loadComponent: () => import('./public/login.component').then((m) => m.LoginComponent),
      },
      {
        path: 'register',
        loadComponent: () => import('./public/register.component').then((m) => m.RegisterComponent),
      },
      {
        path: 'forgot-password',
        loadComponent: () => import('./public/forgot-password.component').then((m) => m.ForgotPasswordComponent),
      },
    ],
  },
  {
    path: 'app',
    component: DashboardLayoutComponent,
    canActivate: [authGuard],
    children: [
      { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
      {
        path: 'dashboard',
        loadComponent: () =>
          import('./features/dashboard/dashboard-overview.component').then((m) => m.DashboardOverviewComponent),
      },
      {
        path: 'report',
        loadComponent: () =>
          import('./features/report/report-issue.component').then((m) => m.ReportIssueComponent),
      },
      {
        path: 'complaints',
        loadComponent: () =>
          import('./features/complaints/complaints-workspace.component').then((m) => m.ComplaintsWorkspaceComponent),
      },
      {
        path: 'animalcare',
        canActivate: [roleGuard(['CITIZEN', 'VOLUNTEER', 'ORGANIZATION_MEMBER', 'ADMIN'])],
        loadComponent: () =>
          import('./features/animalcare/animalcare-workspace.component').then((m) => m.AnimalCareWorkspaceComponent),
      },
      {
        path: 'campaigns',
        canActivate: [roleGuard(['CITIZEN', 'VOLUNTEER', 'ORGANIZATION_MEMBER', 'ADMIN'])],
        loadComponent: () =>
          import('./features/campaigns/campaigns-workspace.component').then((m) => m.CampaignsWorkspaceComponent),
      },
      {
        path: 'communityaid',
        canActivate: [roleGuard(['CITIZEN', 'VOLUNTEER', 'ORGANIZATION_MEMBER', 'ADMIN'])],
        loadComponent: () =>
          import('./features/communityaid/communityaid-workspace.component').then((m) => m.CommunityAidWorkspaceComponent),
      },
      {
        path: 'organization',
        canActivate: [roleGuard(['ORGANIZATION_MEMBER', 'ADMIN'])],
        loadComponent: () =>
          import('./features/organization/organization-portal.component').then((m) => m.OrganizationPortalComponent),
      },
      {
        path: 'admin',
        canActivate: [roleGuard(['DEPARTMENT_OFFICER', 'SUPERVISOR', 'ADMIN'])],
        loadComponent: () =>
          import('./features/admin/admin-governance.component').then((m) => m.AdminGovernanceComponent),
      },
      {
        path: 'profile',
        loadComponent: () =>
          import('./features/profile/profile.component').then((m) => m.ProfileComponent),
      },
    ],
  },
  { path: '**', redirectTo: '' },
];
