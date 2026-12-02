import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../core/services/api.service';
import { extractApiErrorMessage } from '../../core/interceptors/auth.interceptor';
import { openProtectedUpload } from '../../core/utils/download.util';
import { OrganizationItem, OrganizationMemberItem } from '../../core/models/civic.models';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';

@Component({
  selector: 'cp-organization-portal',
  standalone: true,
  imports: [ReactiveFormsModule, FormsModule, RouterLink, StatusBadgeComponent],
  template: `
    <div class="space-y-6">
      <div class="flex flex-col sm:flex-row sm:items-end sm:justify-between gap-3 border-b border-[#D9E1E5] pb-4">
        <div>
          <span class="text-xs font-bold uppercase tracking-wider text-[#147D78]">NGO &amp; Trust Operations</span>
          <h1 class="mt-1 font-heading text-2xl sm:text-3xl font-bold text-[#142B3B]">Organization Partner Portal</h1>
          <p class="mt-1 text-sm text-[#52616E]">
            Manage your partner profile, service zones, team roster, AnimalCare availability, and verification documents.
          </p>
        </div>
        <div class="flex flex-wrap gap-2 text-xs">
          <a routerLink="/app/campaigns" class="rounded border border-[#D9E1E5] bg-white px-3 py-1.5 font-semibold text-[#142B3B] hover:border-[#147D78]">
            Manage Campaigns
          </a>
          <a routerLink="/app/communityaid" class="rounded border border-[#D9E1E5] bg-white px-3 py-1.5 font-semibold text-[#142B3B] hover:border-[#147D78]">
            CommunityAid Needs
          </a>
        </div>
      </div>

      @if (notice()) {
        <div class="rounded-md border border-[#147D78]/30 bg-[#147D78]/10 p-3 text-xs text-[#0F6460]">{{ notice() }}</div>
      }
      @if (errorMsg()) {
        <div class="rounded-md border border-red-300 bg-red-50 p-3 text-xs text-red-800">{{ errorMsg() }}</div>
      }

      @if (org(); as o) {
        @if (o.verificationStatus !== 'VERIFIED') {
          <div class="rounded-md border border-amber-300 bg-amber-50 p-4 text-xs text-amber-950 space-y-1">
            <div class="font-bold">Verification Required for Privileged Workflows ({{ o.verificationStatus }})</div>
            <p>
              Upload your registration/trust documents below. Once a Platform Administrator verifies your organization,
              you can accept AnimalCare dispatches, launch campaigns, and publish CommunityAid resource needs.
            </p>
            @if (o.verificationNotes) {
              <p class="font-medium">Admin Notes: {{ o.verificationNotes }}</p>
            }
          </div>
        }

        <div class="grid gap-6 lg:grid-cols-12">
          <form [formGroup]="form" (ngSubmit)="saveProfile()" class="lg:col-span-7 rounded-lg border border-[#D9E1E5] bg-white p-6 space-y-4">
            <div class="flex items-center justify-between border-b border-slate-100 pb-3">
              <div>
                <div class="font-mono text-xs text-[#52616E]">{{ o.orgType.replaceAll('_', ' ') }} &middot; {{ o.registrationNumber }}</div>
                <h2 class="font-heading text-lg font-bold text-[#142B3B]">{{ o.name }}</h2>
              </div>
              <cp-status-badge [value]="o.verificationStatus" />
            </div>

            <div class="grid gap-4 sm:grid-cols-2">
              <div>
                <label class="block text-xs font-semibold text-[#52616E]">Organization Name</label>
                <input formControlName="name" class="mt-1 w-full rounded border border-[#D9E1E5] px-3 py-1.5 text-sm" />
              </div>
              <div>
                <label class="block text-xs font-semibold text-[#52616E]">Operating Hours</label>
                <input formControlName="operatingHours" class="mt-1 w-full rounded border border-[#D9E1E5] px-3 py-1.5 text-sm" />
              </div>
              <div>
                <label class="block text-xs font-semibold text-[#52616E]">Contact Email</label>
                <input formControlName="contactEmail" class="mt-1 w-full rounded border border-[#D9E1E5] px-3 py-1.5 text-sm" />
              </div>
              <div>
                <label class="block text-xs font-semibold text-[#52616E]">Contact Phone / Helpline</label>
                <input formControlName="contactPhone" placeholder="+91 20 2553 4120" class="mt-1 w-full rounded border border-[#D9E1E5] px-3 py-1.5 text-sm" />
              </div>
              <div class="sm:col-span-2">
                <label class="block text-xs font-semibold text-[#52616E]">Service Zones (Ward Codes)</label>
                <input formControlName="serviceZones" placeholder="WARD-1,WARD-2,WARD-3" class="mt-1 w-full rounded border border-[#D9E1E5] px-3 py-1.5 text-sm" />
              </div>
            </div>

            <div>
              <label class="block text-xs font-semibold text-[#52616E]">Description</label>
              <textarea rows="3" formControlName="description" class="mt-1 w-full rounded border border-[#D9E1E5] px-3 py-1.5 text-sm"></textarea>
            </div>

            <div class="grid gap-4 sm:grid-cols-2">
              <div>
                <label class="block text-xs font-semibold text-[#52616E]">Supported Services</label>
                <input formControlName="supportedServices" class="mt-1 w-full rounded border border-[#D9E1E5] px-3 py-1.5 text-sm" />
              </div>
              <div>
                <label class="block text-xs font-semibold text-[#52616E]">Supported AnimalCare Types</label>
                <input formControlName="supportedAnimalCases" placeholder="INJURED,SICK,TRAPPED" class="mt-1 w-full rounded border border-[#D9E1E5] px-3 py-1.5 text-sm" />
              </div>
            </div>

            <label class="flex items-center gap-2 text-xs font-semibold text-[#142B3B]">
              <input type="checkbox" formControlName="isAcceptingCases" />
              <span>Actively accepting incoming AnimalCare rescue dispatches</span>
            </label>

            <button type="submit" [disabled]="form.invalid" class="rounded bg-[#142B3B] px-5 py-2 text-sm font-semibold text-white disabled:opacity-50">
              Save Organization Profile
            </button>
          </form>

          <div class="lg:col-span-5 space-y-6">
            <div class="rounded-lg border border-[#D9E1E5] bg-white p-6 space-y-4">
              <h2 class="font-heading text-lg font-bold text-[#142B3B]">Verification Documents</h2>
              <p class="text-xs text-[#52616E]">
                Upload NGO registration, shelter license, or municipal permit PDF/images for Administrator verification.
              </p>
              <div class="space-y-2">
                <input [(ngModel)]="docTitle" aria-label="Document title" placeholder="Document title (e.g., 80G / Charity Comm. Reg.)" class="w-full rounded border border-[#D9E1E5] px-3 py-1.5 text-sm" />
                <input type="file" accept=".jpg,.jpeg,.png,.webp,.pdf" (change)="uploadDocument($event)" aria-label="Upload verification document" class="w-full text-xs" />
              </div>
              <div class="divide-y divide-slate-100 pt-2">
                @for (doc of documents(); track doc.id) {
                  <div class="py-2.5 flex items-center justify-between gap-2 text-xs">
                    <div class="min-w-0">
                      <div class="font-semibold text-[#142B3B] truncate">{{ doc.documentTitle }}</div>
                      <div class="text-[#52616E] truncate">{{ doc.originalName }}</div>
                    </div>
                    <button type="button" (click)="viewDocument(doc.fileName)" class="font-semibold text-[#147D78] hover:underline shrink-0">
                      View
                    </button>
                  </div>
                } @empty {
                  <p class="py-3 text-xs text-[#52616E]">No verification documents uploaded yet.</p>
                }
              </div>
            </div>

            <div class="rounded-lg border border-[#D9E1E5] bg-white p-6 space-y-3">
              <h2 class="font-heading text-lg font-bold text-[#142B3B]">Organization Members ({{ members().length }})</h2>
              <div class="divide-y divide-slate-100">
                @for (m of members(); track m.id) {
                  <div class="py-2.5 flex items-center justify-between gap-2 text-xs">
                    <div class="min-w-0">
                      <div class="font-semibold text-[#142B3B] truncate">{{ m.fullName }}</div>
                      <div class="font-mono text-[11px] text-[#52616E] truncate">{{ m.email }}</div>
                    </div>
                    <span class="rounded bg-[#F7F7F3] border border-[#D9E1E5] px-2 py-0.5 text-[10px] font-semibold uppercase text-[#147D78]">
                      {{ m.wardCode || 'ALL' }}
                    </span>
                  </div>
                } @empty {
                  <p class="py-2 text-xs text-[#52616E]">No member accounts linked yet.</p>
                }
              </div>
            </div>
          </div>
        </div>
      } @else {
        <div class="rounded-lg border border-[#D9E1E5] bg-white p-8 text-sm text-[#52616E]">
          No organization linked to your account. Register or ask an Administrator to associate your organization.
        </div>
      }
    </div>
  `,
})
export class OrganizationPortalComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(ApiService);

  readonly org = signal<OrganizationItem | null>(null);
  readonly documents = signal<any[]>([]);
  readonly members = signal<OrganizationMemberItem[]>([]);
  readonly notice = signal('');
  readonly errorMsg = signal('');
  docTitle = '';

  readonly form = this.fb.nonNullable.group({
    name: ['', Validators.required],
    operatingHours: ['', Validators.required],
    contactEmail: ['', [Validators.required, Validators.email]],
    contactPhone: [''],
    serviceZones: [''],
    description: ['', Validators.required],
    supportedServices: [''],
    supportedAnimalCases: [''],
    isAcceptingCases: [true],
  });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.api.getMyOrganization().subscribe({
      next: (res) => {
        if (res.organization && 'id' in res.organization) {
          const o = res.organization as OrganizationItem;
          this.org.set(o);
          this.form.patchValue({
            name: o.name,
            operatingHours: o.operatingHours,
            contactEmail: o.contactEmail,
            contactPhone: o.contactPhone || '',
            serviceZones: o.serviceZones,
            description: o.description,
            supportedServices: o.supportedServices,
            supportedAnimalCases: o.supportedAnimalCases || '',
            isAcceptingCases: o.acceptingCases,
          });
        }
        this.documents.set(res.documents || []);
        this.members.set(res.members || []);
      },
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not load organization portal.')),
    });
  }

  viewDocument(fileName: string): void {
    openProtectedUpload(this.api, fileName, (msg) => this.errorMsg.set(msg));
  }

  saveProfile(): void {
    const o = this.org();
    if (!o || this.form.invalid) return;
    this.errorMsg.set('');
    this.api.updateOrganizationProfile(o.id, this.form.getRawValue()).subscribe({
      next: () => {
        this.notice.set('Organization profile updated.');
        this.load();
      },
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not update profile.')),
    });
  }

  uploadDocument(event: Event): void {
    const o = this.org();
    const file = (event.target as HTMLInputElement).files?.[0];
    if (!o || !file) return;
    const title = this.docTitle.trim() || file.name;
    this.errorMsg.set('');
    this.api.uploadFile(file).subscribe({
      next: (uploaded) => {
        this.api
          .attachOrganizationDocument(o.id, {
            documentTitle: title,
            fileName: uploaded.fileName,
            originalName: uploaded.originalName,
          })
          .subscribe({
            next: (res) => {
              this.notice.set(res.message);
              this.docTitle = '';
              this.load();
            },
            error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not attach document.')),
          });
      },
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Document upload failed.')),
    });
  }
}
