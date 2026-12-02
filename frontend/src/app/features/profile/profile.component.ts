import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../../core/auth/auth.service';
import { ApiService } from '../../core/services/api.service';
import { extractApiErrorMessage } from '../../core/interceptors/auth.interceptor';
import { MAHARASHTRA_FALLBACK_WARDS } from '../../core/constants/civic.constants';

@Component({
  selector: 'cp-profile',
  standalone: true,
  imports: [ReactiveFormsModule],
  template: `
    <div class="max-w-2xl space-y-6">
      <div class="border-b border-[#D9E1E5] pb-4">
        <span class="text-xs font-bold uppercase tracking-wider text-[#147D78]">Account Settings</span>
        <h1 class="mt-1 font-heading text-2xl sm:text-3xl font-bold text-[#142B3B]">Account Profile &amp; Alert Preferences</h1>
        <p class="mt-1 text-sm text-[#52616E]">Update your contact info, primary Maharashtra ward, and in-app notification triggers.</p>
      </div>

      @if (notice()) {
        <div class="rounded-md border border-[#147D78]/30 bg-[#147D78]/10 p-3 text-xs text-[#0F6460]">{{ notice() }}</div>
      }
      @if (errorMsg()) {
        <div class="rounded-md border border-red-300 bg-red-50 p-3 text-xs text-red-800">{{ errorMsg() }}</div>
      }

      <form [formGroup]="form" (ngSubmit)="save()" class="rounded-lg border border-[#D9E1E5] bg-white p-6 space-y-4">
        <div class="grid gap-4 sm:grid-cols-2">
          <div>
            <label class="block text-xs font-semibold text-[#52616E]">Full Name</label>
            <input formControlName="fullName" class="mt-1 w-full rounded border border-[#D9E1E5] px-3 py-2 text-sm" />
          </div>
          <div>
            <label class="block text-xs font-semibold text-[#52616E]">Mobile Number</label>
            <input formControlName="phone" placeholder="+91 98220 41580" class="mt-1 w-full rounded border border-[#D9E1E5] px-3 py-2 text-sm" />
          </div>
        </div>

        <div>
          <label class="block text-xs font-semibold text-[#52616E]">Primary City / Ward</label>
          <select formControlName="wardCode" class="mt-1 w-full rounded border border-[#D9E1E5] bg-white px-3 py-2 text-sm">
            @for (w of wardOptions(); track w.code) {
              <option [value]="w.code">{{ w.code }} &middot; {{ w.name }}</option>
            }
          </select>
        </div>

        <div>
          <label class="block text-xs font-semibold text-[#52616E]">Bio / Civic Focus</label>
          <textarea rows="3" formControlName="bio" placeholder="Share your ward or community interest..." class="mt-1 w-full rounded border border-[#D9E1E5] px-3 py-2 text-sm"></textarea>
        </div>

        <div class="space-y-2 pt-2 border-t border-slate-100 text-xs font-semibold text-[#142B3B]">
          <label class="flex items-center gap-2"><input type="checkbox" formControlName="notifyInApp" /> In-app status updates</label>
          <label class="flex items-center gap-2"><input type="checkbox" formControlName="notifySlaAlerts" /> SLA &amp; triage alerts</label>
          <label class="flex items-center gap-2"><input type="checkbox" formControlName="notifyCampaignReminders" /> Campaign &amp; follow-up reminders</label>
        </div>

        <button type="submit" [disabled]="form.invalid" class="rounded-md bg-[#142B3B] px-5 py-2.5 text-sm font-semibold text-white hover:bg-[#1E3B4F] transition-colors">
          Save Preferences
        </button>
      </form>
    </div>
  `,
})
export class ProfileComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly api = inject(ApiService);

  readonly notice = signal('');
  readonly errorMsg = signal('');
  readonly wardOptions = signal<{ code: string; name: string }[]>(MAHARASHTRA_FALLBACK_WARDS);

  readonly form = this.fb.nonNullable.group({
    fullName: ['', [Validators.required, Validators.minLength(2)]],
    phone: [''],
    wardCode: ['WARD-1'],
    bio: [''],
    notifyInApp: [true],
    notifySlaAlerts: [true],
    notifyCampaignReminders: [true],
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

    this.auth.loadProfile().subscribe({
      next: (res) => {
        const p = res.profile;
        this.form.patchValue({
          fullName: p.fullName,
          phone: p.phone || '',
          wardCode: p.wardCode || 'WARD-1',
          bio: p.bio || '',
          notifyInApp: p.notifyInApp,
          notifySlaAlerts: p.notifySlaAlerts,
          notifyCampaignReminders: p.notifyCampaignReminders,
        });
      },
      error: () => {},
    });
  }

  save(): void {
    if (this.form.invalid) return;
    this.notice.set('');
    this.errorMsg.set('');
    this.auth.updateProfile(this.form.getRawValue()).subscribe({
      next: () => this.notice.set('Profile & notification preferences saved.'),
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not update profile preferences.')),
    });
  }
}
