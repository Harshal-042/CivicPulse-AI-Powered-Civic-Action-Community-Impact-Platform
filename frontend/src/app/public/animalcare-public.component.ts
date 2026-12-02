import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { LucideAngularModule, ShieldAlert } from 'lucide-angular';
import { ApiService } from '../core/services/api.service';
import { AuthService } from '../core/auth/auth.service';
import { AnimalCaseItem } from '../core/models/civic.models';
import { SafeImageComponent } from '../shared/components/safe-image.component';
import { StatusBadgeComponent } from '../shared/components/status-badge.component';

@Component({
  selector: 'cp-animalcare-public',
  standalone: true,
  imports: [RouterLink, DatePipe, LucideAngularModule, SafeImageComponent, StatusBadgeComponent],
  template: `
    <div class="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:px-8 space-y-8">
      <div class="grid gap-8 lg:grid-cols-12 items-center rounded-lg border border-[#D9E1E5] bg-white p-6 sm:p-8">
        <div class="lg:col-span-7 space-y-4">
          <div class="inline-flex items-center gap-2 text-xs font-bold uppercase tracking-wider text-[#147D78]">
            <lucide-icon [img]="ShieldIcon" class="h-4 w-4" />
            <span>Privacy-Protected Rescue Dispatch &middot; Maharashtra</span>
          </div>
          <h1 class="font-heading text-3xl font-bold text-[#142B3B]">AnimalCare Coordination Zones</h1>
          <p class="text-sm text-[#52616E] leading-relaxed">
            Exact street addresses and GPS pins for injured, sick, or trapped community animals are never exposed publicly.
            Public listings show approximate city wards only; verified Indian rescue trusts receive exact coordinates solely upon explicit dispatch acceptance.
          </p>
          <a
            [routerLink]="auth.isAuthenticated() ? '/app/animalcare' : '/login'"
            class="inline-flex items-center rounded-md bg-[#142B3B] px-5 py-2.5 text-sm font-semibold text-white hover:bg-[#1E3B4F] transition-colors"
          >
            {{ auth.isAuthenticated() ? 'Open AnimalCare Queue' : 'Sign In to Report an Animal Case' }}
          </a>
        </div>
        <div class="lg:col-span-5 aspect-video overflow-hidden rounded-md border border-[#D9E1E5]">
          <cp-safe-image
            src="/assets/images/india_animalcare_rescue_team.jpg"
            alt="Sample AnimalCare rescue coordinator team in Maharashtra"
          />
        </div>
      </div>

      @if (backendOffline()) {
        <div class="rounded-md border border-amber-300 bg-amber-50 px-4 py-3 text-xs text-amber-950">
          Spring Boot backend is offline on port <code class="font-mono">8080</code>. Start the backend server locally to view live AnimalCare zone reports.
        </div>
      }

      @if (loading()) {
        <div class="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
          @for (item of [1, 2, 3]; track item) {
            <div class="h-44 animate-pulse rounded-lg border border-[#D9E1E5] bg-white p-5"></div>
          }
        </div>
      } @else {
        <div class="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
          @for (c of cases(); track c.id) {
            <div class="rounded-lg border border-[#D9E1E5] bg-white p-5 space-y-3">
              <div class="flex items-center justify-between gap-2">
                <div class="flex items-center gap-2">
                  <span class="font-mono text-xs font-bold text-[#142B3B]">{{ c.caseCode }}</span>
                  @if (c.isDemo) {
                    <span class="rounded bg-slate-100 px-1.5 py-0.5 text-[10px] font-semibold uppercase text-[#52616E]">Sample Demo</span>
                  }
                </div>
                <cp-status-badge [value]="c.status" />
              </div>
              <div>
                <h2 class="font-heading text-base font-bold text-[#142B3B]">{{ c.species }} &middot; {{ c.caseType.replaceAll('_', ' ') }}</h2>
                <p class="mt-1 text-xs text-[#52616E]">{{ c.publicZoneLabel }}</p>
              </div>
              <div class="flex items-center justify-between text-xs text-[#52616E] pt-2 border-t border-slate-100">
                <span>Urgency: <strong class="text-[#142B3B]">{{ c.urgency }}</strong></span>
                <span class="truncate max-w-[180px]">{{ c.organizationName || 'Awaiting Org Acceptance' }}</span>
              </div>
              @if (c.outcomeSummary) {
                <p class="rounded bg-[#F7F7F3] p-2.5 text-xs text-[#142B3B]">{{ c.outcomeSummary }}</p>
              }
              <div class="text-[11px] text-slate-400">Logged {{ c.createdAt | date: 'mediumDate' }}</div>
            </div>
          } @empty {
            <div class="md:col-span-2 lg:col-span-3 rounded-lg border border-[#D9E1E5] bg-white p-8 text-center text-sm text-[#52616E]">
              No active public AnimalCare zone summaries are currently listed.
            </div>
          }
        </div>
      }
    </div>
  `,
})
export class AnimalCarePublicComponent implements OnInit {
  private readonly api = inject(ApiService);
  readonly auth = inject(AuthService);

  readonly cases = signal<AnimalCaseItem[]>([]);
  readonly loading = signal(true);
  readonly backendOffline = signal(false);
  readonly ShieldIcon = ShieldAlert;

  ngOnInit(): void {
    this.api.getPublicAnimalZones().subscribe({
      next: (res) => {
        this.loading.set(false);
        this.backendOffline.set(false);
        this.cases.set(res.cases);
      },
      error: () => {
        this.loading.set(false);
        this.backendOffline.set(true);
      },
    });
  }
}
