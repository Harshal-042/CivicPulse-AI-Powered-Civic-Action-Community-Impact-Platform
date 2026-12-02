import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/services/api.service';
import { OrganizationItem } from '../core/models/civic.models';
import { StatusBadgeComponent } from '../shared/components/status-badge.component';

@Component({
  selector: 'cp-organizations-public',
  standalone: true,
  imports: [RouterLink, StatusBadgeComponent],
  template: `
    <div class="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:px-8 space-y-6">
      <div class="flex flex-col sm:flex-row sm:items-end sm:justify-between gap-4 border-b border-[#D9E1E5] pb-5">
        <div>
          <span class="text-xs font-bold uppercase tracking-wider text-[#147D78]">Sample Partner Directory &middot; Maharashtra</span>
          <h1 class="mt-1 font-heading text-3xl font-bold text-[#142B3B]">Partner Organizations &amp; NGOs</h1>
          <p class="mt-1 text-sm text-[#52616E]">
            Demonstrated Indian animal rescue trusts, river collectives, and mutual-aid organizations clearly marked as sample demonstration records.
          </p>
        </div>
        <a routerLink="/register" class="inline-flex items-center justify-center rounded-md bg-[#142B3B] px-4 py-2.5 text-sm font-semibold text-white hover:bg-[#1E3B4F] transition-colors shrink-0">
          Register Partner Organization
        </a>
      </div>

      @if (backendOffline()) {
        <div class="rounded-md border border-amber-300 bg-amber-50 px-4 py-3 text-xs text-amber-950">
          Spring Boot backend is offline on port <code class="font-mono">8080</code>. Start the backend server locally to view partner NGOs.
        </div>
      }

      @if (loading()) {
        <div class="grid gap-5 md:grid-cols-2">
          @for (item of [1, 2]; track item) {
            <div class="h-48 animate-pulse rounded-lg border border-[#D9E1E5] bg-white p-6"></div>
          }
        </div>
      } @else {
        <div class="grid gap-5 md:grid-cols-2">
          @for (org of organizations(); track org.id) {
            <div class="rounded-lg border border-[#D9E1E5] bg-white p-6 space-y-3">
              <div class="flex items-start justify-between gap-3">
                <div>
                  <h2 class="font-heading text-lg font-bold text-[#142B3B]">{{ org.name }}</h2>
                  <div class="mt-0.5 text-xs font-mono text-[#52616E]">{{ org.orgType.replaceAll('_', ' ') }} &middot; {{ org.registrationNumber }}</div>
                </div>
                <cp-status-badge [value]="org.verificationStatus" />
              </div>
              <p class="text-sm text-[#52616E] leading-relaxed">{{ org.description }}</p>
              <div class="grid gap-2 sm:grid-cols-2 pt-3 border-t border-slate-100 text-xs text-[#52616E]">
                <div><strong class="text-[#142B3B]">Service Zones:</strong> {{ org.serviceZones || 'Maharashtra Region' }}</div>
                <div><strong class="text-[#142B3B]">Hours:</strong> {{ org.operatingHours }}</div>
                <div><strong class="text-[#142B3B]">Helpline:</strong> <span class="font-mono">{{ org.contactPhone || '+91 20 2550 0100' }}</span></div>
                <div><strong class="text-[#142B3B]">Capabilities:</strong> {{ org.supportedServices }}</div>
              </div>
            </div>
          } @empty {
            <div class="md:col-span-2 rounded-lg border border-[#D9E1E5] bg-white p-8 text-center text-sm text-[#52616E]">
              No partner organizations are currently listed.
            </div>
          }
        </div>
      }
    </div>
  `,
})
export class OrganizationsPublicComponent implements OnInit {
  private readonly api = inject(ApiService);
  readonly organizations = signal<OrganizationItem[]>([]);
  readonly loading = signal(true);
  readonly backendOffline = signal(false);

  ngOnInit(): void {
    this.api.getPublicOrganizations().subscribe({
      next: (res) => {
        this.loading.set(false);
        this.backendOffline.set(false);
        this.organizations.set(res.organizations);
      },
      error: () => {
        this.loading.set(false);
        this.backendOffline.set(true);
      },
    });
  }
}
