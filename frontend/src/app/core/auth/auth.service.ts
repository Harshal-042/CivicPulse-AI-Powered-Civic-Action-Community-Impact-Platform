import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { AuthResponse, UserProfile, UserRole, UserSummary } from '../models/civic.models';

export interface DemoAccountPreset {
  label: string;
  displayName: string;
  role: UserRole;
  email: string;
  departmentOrOrg: string;
}

export const DEMO_ACCOUNTS: DemoAccountPreset[] = [
  { label: 'Citizen', displayName: 'Aarav Deshmukh', role: 'CITIZEN', email: 'citizen@civicpulse.demo', departmentOrOrg: 'Pune · Shivajinagar Resident (Demo)' },
  { label: 'Volunteer', displayName: 'Riya Kulkarni', role: 'VOLUNTEER', email: 'volunteer@civicpulse.demo', departmentOrOrg: 'Mumbai · Field Volunteer (Demo)' },
  { label: 'AnimalCare NGO', displayName: 'Dr. Sneha Joshi', role: 'ORGANIZATION_MEMBER', email: 'org@civicpulse.demo', departmentOrOrg: 'Sahyadri Pashu Seva Trust (Demo)' },
  { label: 'Environment NGO', displayName: 'Rohan Patil', role: 'ORGANIZATION_MEMBER', email: 'riverorg@civicpulse.demo', departmentOrOrg: 'Mula-Mutha River Collective (Demo)' },
  { label: 'Roads Officer', displayName: 'Vikram Shinde', role: 'DEPARTMENT_OFFICER', email: 'officer@civicpulse.demo', departmentOrOrg: 'Road Maintenance Dept (Demo)' },
  { label: 'Water Officer', displayName: 'Suresh Jadhav', role: 'DEPARTMENT_OFFICER', email: 'officer.water@civicpulse.demo', departmentOrOrg: 'Water Supply Dept · Yeola (Demo)' },
  { label: 'Supervisor', displayName: 'Meera Gokhale', role: 'SUPERVISOR', email: 'supervisor@civicpulse.demo', departmentOrOrg: 'Road Maintenance Supervisor (Demo)' },
  { label: 'Administrator', displayName: 'Arjun Kapoor', role: 'ADMIN', email: 'admin@civicpulse.demo', departmentOrOrg: 'Maharashtra Governance Admin (Demo)' },
];

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  // Security hygiene: JWT is strictly kept in memory via Angular signals, never written to localStorage/sessionStorage.
  private readonly tokenSignal = signal<string | null>(null);
  private readonly userSignal = signal<UserSummary | null>(null);
  private readonly profileSignal = signal<UserProfile | null>(null);

  readonly token = this.tokenSignal.asReadonly();
  readonly user = this.userSignal.asReadonly();
  readonly profile = this.profileSignal.asReadonly();
  readonly isAuthenticated = computed(() => this.tokenSignal() !== null && this.userSignal() !== null);
  readonly role = computed<UserRole | null>(() => this.userSignal()?.role ?? null);

  getToken(): string | null {
    return this.tokenSignal();
  }

  login(email: string, password: string): Observable<AuthResponse> {
    return this.http.post<AuthResponse>('/api/auth/login', { email, password }).pipe(
      tap((res) => {
        this.tokenSignal.set(res.token);
        this.userSignal.set(res.user);
      })
    );
  }

  register(payload: {
    fullName: string;
    email: string;
    password: string;
    phone?: string;
    role: 'CITIZEN' | 'VOLUNTEER' | 'ORGANIZATION_MEMBER';
    wardCode?: string;
    organizationName?: string;
    registrationNumber?: string;
  }): Observable<AuthResponse> {
    return this.http.post<AuthResponse>('/api/auth/register', payload).pipe(
      tap((res) => {
        this.tokenSignal.set(res.token);
        this.userSignal.set(res.user);
      })
    );
  }

  forgotPassword(email: string): Observable<{ message: string }> {
    return this.http.post<{ message: string }>('/api/auth/forgot-password', { email });
  }

  loadProfile(): Observable<{ profile: UserProfile }> {
    return this.http.get<{ profile: UserProfile }>('/api/auth/me').pipe(
      tap((res) => this.profileSignal.set(res.profile))
    );
  }

  updateProfile(payload: {
    fullName: string;
    phone?: string;
    wardCode?: string;
    bio?: string;
    notifyInApp: boolean;
    notifySlaAlerts: boolean;
    notifyCampaignReminders: boolean;
  }): Observable<{ profile: UserProfile }> {
    return this.http.patch<{ profile: UserProfile }>('/api/auth/profile', payload).pipe(
      tap((res) => {
        this.profileSignal.set(res.profile);
        const cur = this.userSignal();
        if (cur) {
          this.userSignal.set({ ...cur, fullName: res.profile.fullName });
        }
      })
    );
  }

  hasAnyRole(roles: UserRole[]): boolean {
    const r = this.role();
    return r !== null && roles.includes(r);
  }

  clearSession(): void {
    this.tokenSignal.set(null);
    this.userSignal.set(null);
    this.profileSignal.set(null);
  }

  logout(): void {
    this.clearSession();
    void this.router.navigate(['/login']);
  }
}
