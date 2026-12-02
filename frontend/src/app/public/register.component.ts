import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { LucideAngularModule, UserPlus } from 'lucide-angular';
import { AuthService } from '../core/auth/auth.service';
import { ApiService } from '../core/services/api.service';
import { extractApiErrorMessage } from '../core/interceptors/auth.interceptor';
import { MAHARASHTRA_FALLBACK_WARDS } from '../core/constants/civic.constants';

@Component({
  selector: 'cp-register',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, LucideAngularModule],
  template: `
    <div class="mx-auto max-w-xl px-4 py-12 sm:px-6">
      <div class="rounded-lg border border-[#D9E1E5] bg-white p-6 sm:p-8 shadow-sm">
        <div class="flex items-center gap-2 text-[#142B3B]">
          <lucide-icon [img]="UserPlusIcon" class="h-5 w-5 text-[#147D78]" />
          <h1 class="font-heading text-2xl font-bold">Create a CivicPulse Account</h1>
        </div>
        <p class="mt-1.5 text-sm text-[#52616E]">
          Self-registration is open to residents, active volunteers, and community trusts across Maharashtra. Municipal staff accounts are provisioned by Administrators.
        </p>

        @if (errorMsg()) {
          <div class="mt-4 rounded-md border border-red-300 bg-red-50 p-3 text-xs text-red-800">{{ errorMsg() }}</div>
        }

        <form [formGroup]="form" (ngSubmit)="submit()" class="mt-6 space-y-4">
          <div class="grid gap-4 sm:grid-cols-2">
            <div>
              <label class="block text-xs font-semibold uppercase tracking-wider text-[#52616E]">Full Name</label>
              <input formControlName="fullName" placeholder="e.g., Aarav Deshmukh" class="mt-1.5 w-full rounded-md border border-[#D9E1E5] px-3 py-2 text-sm" />
            </div>
            <div>
              <label class="block text-xs font-semibold uppercase tracking-wider text-[#52616E]">Account Role</label>
              <select formControlName="role" class="mt-1.5 w-full rounded-md border border-[#D9E1E5] bg-white px-3 py-2 text-sm">
                <option value="CITIZEN">Resident / Citizen</option>
                <option value="VOLUNTEER">Active Volunteer</option>
                <option value="ORGANIZATION_MEMBER">NGO / Rescue Trust</option>
              </select>
            </div>
          </div>

          <div class="grid gap-4 sm:grid-cols-2">
            <div>
              <label class="block text-xs font-semibold uppercase tracking-wider text-[#52616E]">Email</label>
              <input type="email" formControlName="email" placeholder="name@example.in" class="mt-1.5 w-full rounded-md border border-[#D9E1E5] px-3 py-2 text-sm" />
            </div>
            <div>
              <label class="block text-xs font-semibold uppercase tracking-wider text-[#52616E]">Password (min 8 chars)</label>
              <input type="password" formControlName="password" class="mt-1.5 w-full rounded-md border border-[#D9E1E5] px-3 py-2 text-sm" />
            </div>
          </div>

          <div class="grid gap-4 sm:grid-cols-2">
            <div>
              <label class="block text-xs font-semibold uppercase tracking-wider text-[#52616E]">Mobile Number (optional)</label>
              <input formControlName="phone" placeholder="+91 98220 41580" class="mt-1.5 w-full rounded-md border border-[#D9E1E5] px-3 py-2 text-sm" />
            </div>
            <div>
              <label class="block text-xs font-semibold uppercase tracking-wider text-[#52616E]">Primary City / Ward</label>
              <select formControlName="wardCode" class="mt-1.5 w-full rounded-md border border-[#D9E1E5] bg-white px-3 py-2 text-sm">
                @for (w of wardOptions(); track w.code) {
                  <option [value]="w.code">{{ w.code }} &middot; {{ w.name }}</option>
                }
              </select>
            </div>
          </div>

          @if (form.controls.role.value === 'ORGANIZATION_MEMBER') {
            <div class="rounded-md border border-[#D9E1E5] bg-[#F7F7F3] p-4 grid gap-4 sm:grid-cols-2">
              <div>
                <label class="block text-xs font-semibold uppercase tracking-wider text-[#52616E]">Organization / Trust Name</label>
                <input formControlName="organizationName" placeholder="e.g., Sahyadri Seva Trust" class="mt-1.5 w-full rounded-md border border-[#D9E1E5] bg-white px-3 py-2 text-sm" />
              </div>
              <div>
                <label class="block text-xs font-semibold uppercase tracking-wider text-[#52616E]">NGO / Charity Comm. ID</label>
                <input formControlName="registrationNumber" placeholder="e.g., MH/80G/2026/001" class="mt-1.5 w-full rounded-md border border-[#D9E1E5] bg-white px-3 py-2 text-sm" />
              </div>
            </div>
          }

          <button
            type="submit"
            [disabled]="loading() || form.invalid"
            class="w-full rounded-md bg-[#147D78] py-2.5 text-sm font-semibold text-white hover:bg-[#0F6460] disabled:opacity-50 transition-colors"
          >
            {{ loading() ? 'Creating account...' : 'Register & Enter Workspace' }}
          </button>
        </form>

        <p class="mt-5 text-center text-xs text-[#52616E]">
          Already registered? <a routerLink="/login" class="font-semibold text-[#147D78] hover:underline">Sign in</a>
        </p>
      </div>
    </div>
  `,
})
export class RegisterComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);

  readonly loading = signal(false);
  readonly errorMsg = signal('');
  readonly wardOptions = signal<{ code: string; name: string }[]>(MAHARASHTRA_FALLBACK_WARDS);
  readonly UserPlusIcon = UserPlus;

  readonly form = this.fb.nonNullable.group({
    fullName: ['', [Validators.required, Validators.minLength(2)]],
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(8)]],
    phone: [''],
    role: ['CITIZEN' as 'CITIZEN' | 'VOLUNTEER' | 'ORGANIZATION_MEMBER', Validators.required],
    wardCode: ['WARD-1'],
    organizationName: [''],
    registrationNumber: [''],
  });

  ngOnInit(): void {
    this.api.getJurisdictions().subscribe({
      next: (res) => {
        if (res.jurisdictions.length > 0) {
          this.wardOptions.set(res.jurisdictions.map((j) => ({ code: j.code, name: j.name })));
        }
      },
      error: () => {},
    });
  }

  submit(): void {
    if (this.form.invalid) return;
    this.loading.set(true);
    this.errorMsg.set('');
    this.auth.register(this.form.getRawValue()).subscribe({
      next: () => {
        this.loading.set(false);
        void this.router.navigate(['/app/dashboard']);
      },
      error: (err) => {
        this.errorMsg.set(
          extractApiErrorMessage(err, 'Registration failed. Verify Spring Boot backend is running on port 8080.')
        );
        this.loading.set(false);
      },
    });
  }
}
