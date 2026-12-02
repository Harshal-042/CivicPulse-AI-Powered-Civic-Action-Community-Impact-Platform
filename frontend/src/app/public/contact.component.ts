import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService } from '../core/services/api.service';
import { extractApiErrorMessage } from '../core/interceptors/auth.interceptor';

@Component({
  selector: 'cp-contact',
  standalone: true,
  imports: [ReactiveFormsModule],
  template: `
    <div class="mx-auto max-w-2xl px-4 py-12 sm:px-6">
      <div class="rounded-lg border border-[#D9E1E5] bg-white p-6 sm:p-8 shadow-sm">
        <span class="text-xs font-bold uppercase tracking-wider text-[#147D78]">Maharashtra Municipal Desk</span>
        <h1 class="mt-1 font-heading text-2xl font-bold text-[#142B3B]">Contact &amp; Municipal Onboarding</h1>
        <p class="mt-1.5 text-sm text-[#52616E]">
          Questions about Indian NGO verification, ward boundary configuration (Pune, Mumbai, Nashik, Yeola, Nagpur, Chhatrapati Sambhajinagar), or civic drives? Send an inquiry directly to our PostgreSQL ledger.
        </p>

        @if (successMsg()) {
          <div class="mt-4 rounded-md border border-[#147D78]/30 bg-[#147D78]/10 p-3 text-xs text-[#0F6460]">{{ successMsg() }}</div>
        }
        @if (errorMsg()) {
          <div class="mt-4 rounded-md border border-red-300 bg-red-50 p-3 text-xs text-red-800">{{ errorMsg() }}</div>
        }

        <form [formGroup]="form" (ngSubmit)="submit()" class="mt-6 space-y-4">
          <div class="grid gap-4 sm:grid-cols-2">
            <div>
              <label class="block text-xs font-semibold uppercase tracking-wider text-[#52616E]">Your Name</label>
              <input formControlName="name" placeholder="e.g., Rohan Patil" class="mt-1.5 w-full rounded-md border border-[#D9E1E5] px-3 py-2 text-sm" />
            </div>
            <div>
              <label class="block text-xs font-semibold uppercase tracking-wider text-[#52616E]">Email</label>
              <input type="email" formControlName="email" placeholder="rohan.patil@example.in" class="mt-1.5 w-full rounded-md border border-[#D9E1E5] px-3 py-2 text-sm" />
            </div>
          </div>

          <div>
            <label class="block text-xs font-semibold uppercase tracking-wider text-[#52616E]">Topic</label>
            <select formControlName="topic" class="mt-1.5 w-full rounded-md border border-[#D9E1E5] bg-white px-3 py-2 text-sm">
              <option value="Municipal Partnership">Municipal Corporation / Nagar Parishad Onboarding</option>
              <option value="NGO Verification">Indian NGO / AnimalCare Trust Verification</option>
              <option value="Data & Privacy">Data Transparency &amp; Location Masking</option>
              <option value="General Inquiry">General Inquiry</option>
            </select>
          </div>

          <div>
            <label class="block text-xs font-semibold uppercase tracking-wider text-[#52616E]">Message (min 10 characters)</label>
            <textarea rows="4" formControlName="message" placeholder="Share ward name, department, or trust details..." class="mt-1.5 w-full rounded-md border border-[#D9E1E5] px-3 py-2 text-sm"></textarea>
          </div>

          <button
            type="submit"
            [disabled]="form.invalid || loading()"
            class="rounded-md bg-[#142B3B] px-5 py-2.5 text-sm font-semibold text-white hover:bg-[#1E3B4F] disabled:opacity-50 transition-colors"
          >
            {{ loading() ? 'Submitting...' : 'Submit Inquiry' }}
          </button>
        </form>
      </div>
    </div>
  `,
})
export class ContactComponent {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(ApiService);

  readonly loading = signal(false);
  readonly successMsg = signal('');
  readonly errorMsg = signal('');

  readonly form = this.fb.nonNullable.group({
    name: ['', Validators.required],
    email: ['', [Validators.required, Validators.email]],
    topic: ['Municipal Partnership', Validators.required],
    message: ['', [Validators.required, Validators.minLength(10)]],
  });

  submit(): void {
    if (this.form.invalid) return;
    this.loading.set(true);
    this.successMsg.set('');
    this.errorMsg.set('');
    this.api.submitContact(this.form.getRawValue()).subscribe({
      next: (res) => {
        this.successMsg.set(res.message);
        this.form.reset({ name: '', email: '', topic: 'Municipal Partnership', message: '' });
        this.loading.set(false);
      },
      error: (err) => {
        this.errorMsg.set(extractApiErrorMessage(err, 'Could not submit inquiry.'));
        this.loading.set(false);
      },
    });
  }
}
