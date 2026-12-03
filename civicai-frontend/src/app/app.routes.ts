import { Routes } from '@angular/router';
import { LandingComponent } from './pages/landing/landing.component';
import { LoginComponent } from './pages/login/login.component';
import { RegisterComponent } from './pages/register/register.component';
import { CitizenHomeComponent } from './pages/citizen-home/citizen-home.component';
import { ReportIssueComponent } from './pages/report-issue/report-issue.component';
import { MyReportsComponent } from './pages/my-reports/my-reports.component';
import { ComplaintDetailComponent } from './pages/complaint-detail/complaint-detail.component';
import { DepartmentDashboardComponent } from './pages/department-dashboard/department-dashboard.component';
import { AdminAnalyticsComponent } from './pages/admin-analytics/admin-analytics.component';
import { SuperAdminComponent } from './pages/super-admin/super-admin.component';
import { authGuard } from './core/services/auth.guard';

export const routes: Routes = [
  { path: '', component: LandingComponent },
  { path: 'landing', component: LandingComponent },
  { path: 'login', component: LoginComponent },
  { path: 'admin/login', component: LoginComponent },
  { path: 'register', component: RegisterComponent },
  { path: 'citizen-home', component: CitizenHomeComponent, canActivate: [authGuard], data: { roles: ['ROLE_CITIZEN'] } },
  { path: 'report', component: ReportIssueComponent, canActivate: [authGuard], data: { roles: ['ROLE_CITIZEN'] } },
  { path: 'my-reports', component: MyReportsComponent, canActivate: [authGuard], data: { roles: ['ROLE_CITIZEN'] } },
  { path: 'complaint/:id', component: ComplaintDetailComponent, canActivate: [authGuard] },
  { path: 'admin/dashboard', component: DepartmentDashboardComponent, canActivate: [authGuard], data: { roles: ['ROLE_DEPARTMENT_ADMIN', 'ROLE_SUPER_ADMIN'] } },
  { path: 'admin/analytics', component: AdminAnalyticsComponent, canActivate: [authGuard], data: { roles: ['ROLE_DEPARTMENT_ADMIN', 'ROLE_SUPER_ADMIN'] } },
  { path: 'super-admin', component: SuperAdminComponent, canActivate: [authGuard], data: { roles: ['ROLE_SUPER_ADMIN'] } },
  { path: '**', redirectTo: '' }
];
