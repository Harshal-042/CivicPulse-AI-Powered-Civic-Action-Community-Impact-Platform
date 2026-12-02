import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { ApiService } from '../core/services/api.service';
import { ImpactStoryItem } from '../core/models/civic.models';
import { CivicMapComponent, CivicMapMarker } from '../shared/components/civic-map.component';
import { SafeImageComponent } from '../shared/components/safe-image.component';
import { StatusBadgeComponent } from '../shared/components/status-badge.component';

@Component({
  selector: 'cp-impact-stories-public',
  standalone: true,
  imports: [CivicMapComponent, SafeImageComponent, StatusBadgeComponent],
  template: `
    <div class="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:px-8 space-y-8">
      <div class="border-b border-[#D9E1E5] pb-5">
        <span class="text-xs font-bold uppercase tracking-wider text-[#147D78]">Before &amp; After Evidence Archive</span>
        <h1 class="mt-1 font-heading text-3xl font-bold text-[#142B3B]">Verified Civic Impact Ledger</h1>
        <p class="mt-1 text-sm text-[#52616E]">
          Every published Maharashtra story carries an explicit provenance label distinguishing VERIFIED municipal/field outcomes, SELF REPORTED logs, and DEMO seeds.
        </p>
      </div>

      @if (backendOffline()) {
        <div class="rounded-md border border-amber-300 bg-amber-50 px-4 py-3 text-xs text-amber-950">
          Spring Boot backend is offline on port <code class="font-mono">8080</code>. Start the backend server locally to view impact stories.
        </div>
      }

      <cp-civic-map [markers]="mapMarkers()" [zoom]="6" height="320px" />

      @if (loading()) {
        <div class="space-y-6">
          @for (item of [1, 2]; track item) {
            <div class="h-56 animate-pulse rounded-lg border border-[#D9E1E5] bg-white"></div>
          }
        </div>
      } @else {
        <div class="space-y-6">
          @for (s of stories(); track s.id) {
            <article class="rounded-lg border border-[#D9E1E5] bg-white overflow-hidden grid lg:grid-cols-12">
              <div class="lg:col-span-5 grid grid-cols-2 gap-0.5 bg-[#D9E1E5]">
                <div class="relative aspect-[4/3]">
                  <cp-safe-image [src]="s.beforeImage" [alt]="s.title + ' before'" />
                  <span class="absolute bottom-2 left-2 rounded-sm bg-[#142B3B]/90 px-2 py-0.5 text-[10px] font-bold uppercase text-white">Before</span>
                </div>
                <div class="relative aspect-[4/3]">
                  <cp-safe-image [src]="s.afterImage" [alt]="s.title + ' after'" />
                  <span class="absolute bottom-2 left-2 rounded-sm bg-[#147D78]/95 px-2 py-0.5 text-[10px] font-bold uppercase text-white">After</span>
                </div>
              </div>
              <div class="lg:col-span-7 p-6 flex flex-col justify-between space-y-4">
                <div class="space-y-2">
                  <div class="flex flex-wrap items-center justify-between gap-2">
                    <span class="text-xs font-bold uppercase tracking-wider text-[#147D78]">{{ s.category }} &middot; {{ s.locationLabel }} &middot; {{ s.timelineLabel }}</span>
                    <cp-status-badge [value]="s.dataClassification" />
                  </div>
                  <h2 class="font-heading text-xl font-bold text-[#142B3B]">{{ s.title }}</h2>
                  <p class="text-sm font-medium text-[#334155]">{{ s.summary }}</p>
                  <p class="text-xs text-[#52616E] leading-relaxed">{{ s.fullNarrative }}</p>
                </div>
                <div class="grid grid-cols-2 sm:grid-cols-4 gap-3 pt-4 border-t border-slate-100 text-xs">
                  <div><div class="font-bold text-[#142B3B] tabular-nums">{{ s.volunteersCount }}</div><div class="text-[#52616E]">Volunteers</div></div>
                  <div><div class="font-bold text-[#142B3B] tabular-nums">{{ s.wasteCollectedKg }} kg</div><div class="text-[#52616E]">Waste Removed</div></div>
                  <div><div class="font-bold text-[#142B3B] tabular-nums">{{ s.treesPlanted }}</div><div class="text-[#52616E]">Saplings Planted</div></div>
                  <div><div class="font-bold text-[#142B3B] tabular-nums">{{ s.treeSurvivalPct ?? 'N/A' }}%</div><div class="text-[#52616E]">Survival Rate</div></div>
                </div>
              </div>
            </article>
          } @empty {
            <div class="rounded-lg border border-[#D9E1E5] bg-white p-8 text-center text-sm text-[#52616E]">
              No public impact stories have been published yet.
            </div>
          }
        </div>
      }
    </div>
  `,
})
export class ImpactStoriesPublicComponent implements OnInit {
  private readonly api = inject(ApiService);
  readonly stories = signal<ImpactStoryItem[]>([]);
  readonly loading = signal(true);
  readonly backendOffline = signal(false);

  readonly mapMarkers = computed<CivicMapMarker[]>(() =>
    this.stories().map((s) => ({
      id: s.id,
      lat: s.latitude,
      lng: s.longitude,
      title: s.title,
      subtitle: `${s.locationLabel} · ${s.timelineLabel}`,
      badge: s.dataClassification,
      kind: 'story',
    }))
  );

  ngOnInit(): void {
    this.api.getPublicImpactStories().subscribe({
      next: (res) => {
        this.loading.set(false);
        this.backendOffline.set(false);
        this.stories.set(res.stories);
      },
      error: () => {
        this.loading.set(false);
        this.backendOffline.set(true);
      },
    });
  }
}
