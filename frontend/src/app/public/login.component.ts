import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { KeyRound, LucideAngularModule, ShieldCheck } from 'lucide-angular';
import { AuthService, DEMO_ACCOUNTS, DemoAccountPreset } from '../core/auth/auth.service';
import { ApiService } from '../core/services/api.service';
import { extractApiErrorMessage } from '../core/interceptors/auth.interceptor';

@Component({
  selector: 'cp-login',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, LucideAngularModule],
  template: `
    <div class="mx-auto max-w-6xl px-4 py-12 sm:px-6 lg:px-8">
      @if (backendOffline()) {
        <div class="mb-6 rounded-md border border-amber-300 bg-amber-50 px-4 py-3 text-xs text-amber-950">
          Spring Boot backend is unreachable on port <code class="font-mono">8080</code>. Start PostgreSQL
          (<code class="font-mono">docker compose -f database/docker-compose.yml up -d</code>) and run
          <code class="font-mono">cd backend &amp;&amp; mvn spring-boot:run</code> locally to authenticate JWT demo accounts.
        </div>
      }

      <div class="grid gap-8 lg:grid-cols-12 items-start">
        <div class="lg:col-span-5 rounded-lg border border-[#D9E1E5] bg-white p-6 sm:p-8 shadow-sm">
          <div class="flex items-center gap-2 text-[#142B3B]">
            <lucide-icon [img]="ShieldIcon" class="h-5 w-5 text-[#147D78]" />
            <h1 class="font-heading text-2xl font-bold">Sign in to CivicPulse</h1>
          </div>
          <p class="mt-1.5 text-sm text-[#52616E]">
            JWT authentication is enforced server-side via Spring Security. Session tokens stay strictly in memory.
          </p>

          @if (expiredNotice()) {
            <div class="mt-4 rounded-md border border-amber-300 bg-amber-50 p-3 text-xs text-amber-900">
              Your session expired or was cleared on reload. Please sign in again.
            </div>
          }

          @if (errorMsg()) {
            <div class="mt-4 rounded-md border border-red-300 bg-red-50 p-3 text-xs text-red-800">
              {{ errorMsg() }}
            </div>
          }

          <form [formGroup]="form" (ngSubmit)="submit()" class="mt-6 space-y-4">
            <div>
              <label for="email" class="block text-xs font-semibold uppercase tracking-wider text-[#52616E]">Email Address</label>
              <input
                id="email"
                type="email"
                formControlName="email"
                class="mt-1.5 w-full rounded-md border border-[#D9E1E5] px-3 py-2 text-sm"
                placeholder="citizen@civicpulse.demo"
              />
            </div>

            <div>
              <div class="flex items-center justify-between">
                <label for="password" class="block text-xs font-semibold uppercase tracking-wider text-[#52616E]">Password</label>
                <a routerLink="/forgot-password" class="text-xs font-medium text-[#147D78] hover:underline">Forgot password?</a>
              </div>
              <input
                id="password"
                type="password"
                formControlName="password"
                class="mt-1.5 w-full rounded-md border border-[#D9E1E5] px-3 py-2 text-sm"
              />
            </div>

            <button
              type="submit"
              [disabled]="loading() || form.invalid"
              class="w-full rounded-md bg-[#142B3B] py-2.5 text-sm font-semibold text-white hover:bg-[#1E3B4F] disabled:opacity-50 transition-colors"
            >
              {{ loading() ? 'Authenticating...' : 'Sign In' }}
            </button>
          </form>

          <p class="mt-5 text-center text-xs text-[#52616E]">
            New resident, volunteer, or Indian NGO?
            <a routerLink="/register" class="font-semibold text-[#147D78] hover:underline">Create an account</a>
          </p>
        </div>

        <div class="lg:col-span-7 rounded-lg border border-[#D9E1E5] bg-white p-6 sm:p-8">
          <div class="flex items-center gap-2 text-[#142B3B]">
            <lucide-icon [img]="KeyIcon" class="h-5 w-5 text-[#147D78]" />
            <h2 class="font-heading text-lg font-bold">Seeded Maharashtra Demo Accounts</h2>
          </div>
          <p class="mt-1 text-xs text-[#52616E]">
            Sample role-based accounts seeded for demonstration (password:
            <code class="font-mono font-semibold text-[#142B3B]">CivicPulse2026!</code>). Click any persona to test its workspace permissions.
          </p>

          <div class="mt-4 grid gap-2.5 sm:grid-cols-2">
            @for (preset of demoAccounts; track preset.email) {
              <button
                type="button"
                (click)="loginWithPreset(preset)"
                [disabled]="loading()"
                class="rounded-md border border-[#D9E1E5] bg-[#F7F7F3] p-3 text-left hover:border-[#147D78] hover:bg-white transition-colors"
              >
                <div class="flex items-center justify-between gap-2">
                  <span class="text-xs font-bold text-[#142B3B]">{{ preset.displayName }}</span>
                  <span class="rounded bg-white px-1.5 py-0.5 text-[10px] font-semibold uppercase tracking-wide text-[#147D78] border border-[#D9E1E5]">
                    {{ preset.label }}
                  </span>
                </div>
                <div class="mt-1 text-[11px] font-mono text-[#52616E] truncate">{{ preset.email }}</div>
                <div class="mt-0.5 text-[11px] text-[#52616E] truncate">{{ preset.departmentOrOrg }}</div>
              </button>
            }
          </div>
        </div>
      </div>
    </div>
  `,
})
export class LoginComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  readonly demoAccounts = DEMO_ACCOUNTS;
  readonly loading = signal(false);
  readonly backendOffline = signal(false);
  readonly errorMsg = signal('');
  readonly expiredNotice = signal(this.route.snapshot.queryParamMap.get('expired') === '1');

  readonly ShieldIcon = ShieldCheck;
  readonly KeyIcon = KeyRound;

  readonly form = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(6)]],
  });

  ngOnInit(): void {
    this.api.checkBackendHealth().subscribe({
      next: () => this.backendOffline.set(false),
      error: (err) => {
        const status = Number(err?.status ?? 0);
        if (status === 0 || status === 502 || status === 503 || status === 504) {
          this.backendOffline.set(true);
        }
      },
    });
  }

  submit(): void {
    if (this.form.invalid) return;
    const { email, password } = this.form.getRawValue();
    this.performLogin(email, password);
  }

  loginWithPreset(preset: DemoAccountPreset): void {
    this.form.setValue({ email: preset.email, password: 'CivicPulse2026!' });
    this.performLogin(preset.email, 'CivicPulse2026!');
  }

  private performLogin(email: string, password: string): void {
    this.loading.set(true);
    this.errorMsg.set('');
    this.auth.login(email, password).subscribe({
      next: () => {
        const redirect = this.route.snapshot.queryParamMap.get('redirect') || '/app/dashboard';
        this.loading.set(false);
        void this.router.navigateByUrl(redirect);
      },
      error: (err) => {
        this.errorMsg.set(
          extractApiErrorMessage(err, 'Unable to sign in. Verify PostgreSQL and Spring Boot are running on port 8080.')
        );
        this.loading.set(false);
      },
    });
  }
}
