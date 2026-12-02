import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/services/api.service';
import { AuthService } from '../core/auth/auth.service';
import { CampaignItem } from '../core/models/civic.models';
import { SafeImageComponent } from '../shared/components/safe-image.component';
import { StatusBadgeComponent } from '../shared/components/status-badge.component';

@Component({
  selector: 'cp-campaign-explorer',
  standalone: true,
  imports: [FormsModule, RouterLink, SafeImageComponent, StatusBadgeComponent],
  template: `
    <div class="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:px-8 space-y-6">
      <div class="flex flex-col sm:flex-row sm:items-end sm:justify-between gap-4 border-b border-[#D9E1E5] pb-5">
        <div>
          <span class="text-xs font-bold uppercase tracking-wider text-[#245B46]">Maharashtra Ecological Drives</span>
          <h1 class="mt-1 font-heading text-3xl font-bold text-[#142B3B]">Green &amp; Environmental Campaigns</h1>
          <p class="mt-1 text-sm text-[#52616E]">
            Volunteer drives across riverfronts, urban lakes, and hills coordinated by sample partner trusts with capacity caps and 30/90/180-day follow-ups.
          </p>
        </div>
        <a
          [routerLink]="auth.isAuthenticated() ? '/app/campaigns' : '/login'"
          class="inline-flex items-center justify-center rounded-md bg-[#245B46] px-4 py-2.5 text-sm font-semibold text-white hover:bg-[#1B4635] transition-colors shrink-0"
        >
          {{ auth.isAuthenticated() ? 'Manage Registrations' : 'Sign In to Join' }}
        </a>
      </div>

      @if (backendOffline()) {
        <div class="rounded-md border border-amber-300 bg-amber-50 px-4 py-3 text-xs text-amber-950">
          Spring Boot backend is offline on port <code class="font-mono">8080</code>. Start the backend server locally to browse live environmental campaigns.
        </div>
      }

      <div class="flex flex-wrap items-center gap-3 rounded-lg border border-[#D9E1E5] bg-white p-4">
        <select [(ngModel)]="typeFilter" (ngModelChange)="load()" class="rounded-md border border-[#D9E1E5] bg-white px-3 py-2 text-sm text-[#142B3B]">
          <option value="ALL">All Campaign Types</option>
          <option value="RIVER_CLEANUP">River Cleanup</option>
          <option value="LAKE_RESTORATION">Lake Restoration</option>
          <option value="TREE_PLANTATION">Tree Plantation</option>
          <option value="NEIGHBORHOOD_CLEANLINESS">Neighborhood Cleanliness</option>
          <option value="BIODIVERSITY">Biodiversity</option>
          <option value="PUBLIC_AWARENESS">Public Awareness</option>
        </select>
        <select [(ngModel)]="statusFilter" (ngModelChange)="load()" class="rounded-md border border-[#D9E1E5] bg-white px-3 py-2 text-sm text-[#142B3B]">
          <option value="ALL">All Statuses</option>
          <option value="UPCOMING">Upcoming</option>
          <option value="ACTIVE">Active</option>
          <option value="COMPLETED">Completed</option>
        </select>
      </div>

      @if (loading()) {
        <div class="grid gap-6 md:grid-cols-3">
          @for (item of [1, 2, 3]; track item) {
            <div class="h-80 animate-pulse rounded-lg border border-[#D9E1E5] bg-white"></div>
          }
        </div>
      } @else {
        <div class="grid gap-6 md:grid-cols-2 lg:grid-cols-3">
          @for (c of campaigns(); track c.id) {
            <div class="rounded-lg border border-[#D9E1E5] bg-white overflow-hidden flex flex-col">
              <div class="aspect-video overflow-hidden">
                <cp-safe-image [src]="c.coverImage" [alt]="c.title" />
              </div>
              <div class="p-5 flex-1 flex flex-col justify-between space-y-4">
                <div>
                  <div class="flex items-center justify-between gap-2">
                    <span class="text-[11px] font-bold uppercase tracking-wider text-[#245B46]">{{ c.campaignType.replaceAll('_', ' ') }}</span>
                    <cp-status-badge [value]="c.status" />
                  </div>
                  <h2 class="mt-2 font-heading text-lg font-bold text-[#142B3B]">{{ c.title }}</h2>
                  <p class="mt-1 text-xs font-medium text-[#52616E]">{{ c.organizationName || 'Partner Organizer (Demo)' }} &middot; {{ c.locationName }}</p>
                  <p class="mt-2 text-xs text-[#52616E] leading-relaxed">{{ c.description }}</p>
                </div>
                <div class="pt-3 border-t border-slate-100 space-y-2 text-xs text-[#52616E]">
                  <div class="flex justify-between gap-2">
                    <span>{{ c.eventDate }} &middot; {{ c.scheduleText }}</span>
                    <span class="font-bold text-[#142B3B] tabular-nums shrink-0">{{ c.registeredCount }}/{{ c.volunteerLimit }}</span>
                  </div>
                  <div class="h-1.5 w-full rounded-full bg-[#EBF0F2] overflow-hidden">
                    <div
                      class="h-full rounded-full bg-[#245B46]"
                      [style.width.%]="capacityPercent(c)"
                    ></div>
                  </div>
                  @if (c.wasteCollectedKg > 0 || c.treesPlanted > 0) {
                    <div class="text-[#245B46] font-semibold tabular-nums">
                      Recorded Outcome: {{ c.wasteCollectedKg }} kg waste &middot; {{ c.treesPlanted }} saplings
                    </div>
                  }
                </div>
              </div>
            </div>
          } @empty {
            <div class="md:col-span-2 lg:col-span-3 rounded-lg border border-[#D9E1E5] bg-white p-8 text-center space-y-3">
              <p class="text-sm font-medium text-[#142B3B]">No campaigns match the selected type or status.</p>
              <button
                type="button"
                (click)="resetFilters()"
                class="rounded-md border border-[#D9E1E5] px-3 py-1.5 text-xs font-semibold text-[#245B46] hover:bg-[#F7F7F3]"
              >
                Show All Campaigns
              </button>
            </div>
          }
        </div>
      }
    </div>
  `,
})
export class CampaignExplorerComponent implements OnInit {
  private readonly api = inject(ApiService);
  readonly auth = inject(AuthService);

  readonly campaigns = signal<CampaignItem[]>([]);
  readonly loading = signal(true);
  readonly backendOffline = signal(false);
  typeFilter = 'ALL';
  statusFilter = 'ALL';

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api.getPublicCampaigns(this.typeFilter, this.statusFilter).subscribe({
      next: (res) => {
        this.loading.set(false);
        this.backendOffline.set(false);
        this.campaigns.set(res.campaigns);
      },
      error: () => {
        this.loading.set(false);
        this.backendOffline.set(true);
      },
    });
  }

  resetFilters(): void {
    this.typeFilter = 'ALL';
    this.statusFilter = 'ALL';
    this.load();
  }

  capacityPercent(c: CampaignItem): number {
    if (!c.volunteerLimit || c.volunteerLimit <= 0) return 0;
    return Math.min(100, Math.round((c.registeredCount / c.volunteerLimit) * 100));
  }
}
