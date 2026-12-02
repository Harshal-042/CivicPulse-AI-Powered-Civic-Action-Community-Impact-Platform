import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService } from '../core/auth/auth.service';

@Component({
  selector: 'cp-forgot-password',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  template: `
    <div class="mx-auto max-w-md px-4 py-16">
      <div class="rounded-lg border border-[#D9E1E5] bg-white p-6 sm:p-8 shadow-sm">
        <h1 class="font-heading text-xl font-bold text-[#142B3B]">Password Reset Request</h1>
        <p class="mt-1 text-sm text-[#52616E]">
          Enter your CivicPulse account email to queue a demonstration reset event in the audit log.
        </p>

        @if (confirmation()) {
          <div class="mt-4 rounded-md border border-[#147D78]/30 bg-[#147D78]/10 p-3 text-xs text-[#0F6460]">
            {{ confirmation() }}
          </div>
        }

        <form [formGroup]="form" (ngSubmit)="submit()" class="mt-5 space-y-4">
          <div>
            <label class="block text-xs font-semibold uppercase tracking-wider text-[#52616E]">Email</label>
            <input type="email" formControlName="email" class="mt-1.5 w-full rounded-md border border-[#D9E1E5] px-3 py-2 text-sm" />
          </div>
          <button
            type="submit"
            [disabled]="form.invalid || loading()"
            class="w-full rounded-md bg-[#142B3B] py-2.5 text-sm font-semibold text-white hover:bg-[#1E3B4F] disabled:opacity-50"
          >
            {{ loading() ? 'Submitting...' : 'Send Reset Request' }}
          </button>
        </form>

        <div class="mt-4 text-center text-xs">
          <a routerLink="/login" class="font-semibold text-[#147D78] hover:underline">&larr; Back to Sign In</a>
        </div>
      </div>
    </div>
  `,
})
export class ForgotPasswordComponent {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);

  readonly loading = signal(false);
  readonly confirmation = signal('');
  readonly form = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
  });

  submit(): void {
    if (this.form.invalid) return;
    this.loading.set(true);
    this.auth.forgotPassword(this.form.getRawValue().email).subscribe({
      next: (res) => {
        this.confirmation.set(res.message);
        this.loading.set(false);
      },
      error: () => {
        this.confirmation.set('Reset request processed.');
        this.loading.set(false);
      },
    });
  }
}
