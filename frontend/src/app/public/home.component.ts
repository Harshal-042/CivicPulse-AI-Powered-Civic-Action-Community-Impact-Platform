import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import {
  ArrowRight,
  ChevronDown,
  Leaf,
  LucideAngularModule,
  Search,
  ShieldAlert,
} from 'lucide-angular';
import { ApiService } from '../core/services/api.service';
import { AuthService } from '../core/auth/auth.service';
import { toMapZones } from '../core/constants/civic.constants';
import { extractApiErrorMessage } from '../core/interceptors/auth.interceptor';
import {
  AnimalCaseItem,
  CampaignItem,
  ComplaintCategory,
  ComplaintItem,
  ImpactStoryItem,
  Jurisdiction,
  OrganizationItem,
  PublicStats,
  StatusHistoryEntry,
} from '../core/models/civic.models';
import { CivicMapComponent, CivicMapMarker, CivicMapZone } from '../shared/components/civic-map.component';
import { SafeImageComponent } from '../shared/components/safe-image.component';
import { StatusBadgeComponent } from '../shared/components/status-badge.component';

@Component({
  selector: 'cp-home',
  standalone: true,
  imports: [
    RouterLink,
    FormsModule,
    LucideAngularModule,
    CivicMapComponent,
    SafeImageComponent,
    StatusBadgeComponent,
  ],
  template: `
    <!-- Hero Section -->
    <section class="border-b border-[#D9E1E5] bg-white">
      <div class="mx-auto max-w-7xl px-4 py-12 sm:px-6 lg:px-8 lg:py-16">
        @if (backendOffline()) {
          <div class="mb-6 rounded-md border border-amber-300 bg-amber-50 px-4 py-3 text-xs text-amber-950">
            <strong>Local Backend Notice:</strong> Spring Boot is not reachable on port <code class="font-mono">8080</code>.
            Run <code class="font-mono">docker compose -f database/docker-compose.yml up -d</code> and
            <code class="font-mono">cd backend && mvn spring-boot:run</code> to load live Maharashtra municipal records.
          </div>
        }

        <div class="grid gap-10 lg:grid-cols-12 lg:items-center">
          <div class="lg:col-span-6 space-y-6">
            <div class="flex flex-wrap items-center gap-3 text-xs font-semibold uppercase tracking-wider text-[#147D78]">
              <span class="border-b-2 border-[#147D78] pb-0.5">Maharashtra Civic Corridor</span>
              <span class="text-[#52616E] font-mono normal-case font-medium">
                Pune &middot; Mumbai &middot; Nashik &middot; Yeola &middot; Nagpur &middot; Chhatrapati Sambhajinagar
              </span>
            </div>

            <h1 class="font-heading text-[clamp(2.15rem,4vw,3.25rem)] font-extrabold text-[#142B3B] text-balance leading-[1.08]">
              Report problems. Coordinate action. Prove impact.
            </h1>

            <p class="text-base sm:text-lg text-[#52616E] leading-relaxed max-w-xl">
              An Indian civic-tech coordination ledger linking residents, Municipal Corporation departments,
              privacy-protected AnimalCare NGOs, and community volunteers with PostGIS ward routing.
            </p>

            <div class="flex flex-wrap gap-3 pt-1">
              <a
                [routerLink]="auth.isAuthenticated() ? '/app/report' : '/login'"
                class="inline-flex items-center gap-2 rounded-md bg-[#142B3B] px-5 py-3 text-sm font-semibold text-white hover:bg-[#1E3B4F] transition-colors duration-150"
              >
                <span>Report Civic Issue</span>
                <lucide-icon [img]="ArrowRightIcon" class="h-4 w-4" />
              </a>
              <a
                routerLink="/campaigns"
                class="inline-flex items-center gap-2 rounded-md border border-[#147D78] px-5 py-3 text-sm font-semibold text-[#147D78] hover:bg-[#147D78]/5 transition-colors duration-150"
              >
                <span>Explore Campaigns</span>
              </a>
            </div>

            <!-- Public Tracking ID Lookup -->
            <div class="mt-4 rounded-lg border border-[#D9E1E5] bg-[#F7F7F3] p-4 space-y-2.5">
              <div class="flex flex-wrap items-center justify-between gap-2">
                <label for="trackingInput" class="text-xs font-semibold uppercase tracking-wider text-[#52616E]">
                  Track Complaint by ID
                </label>
                <div class="flex items-center gap-2 text-[11px] font-mono">
                  <button type="button" (click)="tryTrackingSample('CP-2026-00142')" class="text-[#147D78] hover:underline">
                    CP-2026-00142 (Pune)
                  </button>
                  <span class="text-slate-300">&middot;</span>
                  <button type="button" (click)="tryTrackingSample('CP-2026-00147')" class="text-[#147D78] hover:underline">
                    CP-2026-00147 (Yeola)
                  </button>
                </div>
              </div>
              <form (ngSubmit)="lookupTracking()" class="flex flex-col sm:flex-row gap-2">
                <div class="relative flex-1">
                  <lucide-icon [img]="SearchIcon" class="h-4 w-4 text-slate-400 absolute left-3 top-3" />
                  <input
                    id="trackingInput"
                    name="trackingCode"
                    [(ngModel)]="trackingCode"
                    placeholder="Enter ID e.g. CP-2026-00142"
                    class="w-full rounded-md border border-[#D9E1E5] bg-white pl-9 pr-3 py-2 text-sm font-mono text-[#142B3B] focus:border-[#147D78]"
                  />
                </div>
                <button
                  type="submit"
                  [disabled]="trackingLoading()"
                  class="rounded-md bg-[#147D78] px-4 py-2 text-sm font-semibold text-white hover:bg-[#0F6460] disabled:opacity-50 transition-colors duration-150"
                >
                  {{ trackingLoading() ? 'Checking...' : 'Track Status' }}
                </button>
              </form>

              @if (trackingError()) {
                <p class="text-xs text-red-700">{{ trackingError() }}</p>
              }

              @if (trackedResult(); as res) {
                <div class="rounded-md border border-[#D9E1E5] bg-white p-3.5 space-y-2">
                  <div class="flex flex-wrap items-center justify-between gap-2">
                    <span class="font-mono text-xs font-bold text-[#142B3B]">{{ res.issue.trackingId }}</span>
                    <cp-status-badge [value]="res.issue.status" />
                  </div>
                  <div class="text-sm font-semibold text-[#142B3B]">{{ res.issue.title }}</div>
                  <div class="text-xs text-[#52616E]">
                    {{ res.issue.departmentName || 'Pending Triage' }} &middot; {{ res.issue.wardName || 'Unassigned Ward' }}
                  </div>
                  @if (res.timeline.length > 0) {
                    <div class="border-t border-slate-100 pt-2 space-y-1">
                      @for (t of res.timeline.slice(-2); track t.id) {
                        <div class="text-[11px] text-[#52616E]">
                          <span class="font-semibold text-[#142B3B]">{{ t.toStatus }}</span>: {{ t.note }}
                        </div>
                      }
                    </div>
                  }
                </div>
              }
            </div>
          </div>

          <div class="lg:col-span-6">
            <figure class="overflow-hidden rounded-lg border border-[#D9E1E5] bg-[#E8EEF1]">
              <div class="aspect-video overflow-hidden">
                <cp-safe-image
                  src="/assets/images/india_hero_pune_riverfront.jpg"
                  alt="Indian urban civic riverfront promenade and green tree-lined avenue in Pune, Maharashtra"
                />
              </div>
              <figcaption class="border-t border-[#D9E1E5] bg-[#F7F7F3] px-4 py-2.5 flex flex-wrap items-center justify-between gap-2 text-xs text-[#52616E]">
                <span>Maharashtra Municipal &amp; Citizen Coordination Reference</span>
                <span class="font-mono text-[11px] text-[#142B3B]">Sample Evaluation Environment (Demo)</span>
              </figcaption>
            </figure>
          </div>
        </div>
      </div>
    </section>

    <!-- Live DB KPIs Strip -->
    <section class="border-b border-[#D9E1E5] bg-[#142B3B] text-white">
      <div class="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
        <div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-2 mb-6">
          <h2 class="font-heading text-xs font-semibold uppercase tracking-wider text-[#5EEAD4]">
            Live Database Public Ledger
          </h2>
          <span class="text-xs text-slate-300">{{ stats()?.dataLabel || 'PostgreSQL + PostGIS Live Metrics (Labeled Demo Data)' }}</span>
        </div>

        @if (loading()) {
          <div class="grid grid-cols-2 sm:grid-cols-4 gap-6">
            @for (i of [1, 2, 3, 4]; track i) {
              <div class="space-y-2 animate-pulse">
                <div class="h-8 w-24 rounded bg-white/15"></div>
                <div class="h-3 w-36 rounded bg-white/10"></div>
              </div>
            }
          </div>
        } @else {
          <div class="grid grid-cols-2 sm:grid-cols-4 gap-6">
            <div>
              <div class="text-2xl sm:text-3xl font-heading font-bold tabular-nums">{{ stats()?.resolvedComplaints ?? 0 }}/{{ stats()?.totalComplaints ?? 0 }}</div>
              <div class="mt-1 text-xs text-slate-300">Civic Issues Resolved</div>
            </div>
            <div>
              <div class="text-2xl sm:text-3xl font-heading font-bold tabular-nums">{{ stats()?.treesPlanted ?? 0 }}</div>
              <div class="mt-1 text-xs text-slate-300">Native Saplings Planted</div>
            </div>
            <div>
              <div class="text-2xl sm:text-3xl font-heading font-bold tabular-nums">{{ stats()?.wasteKg ?? 0 }} kg</div>
              <div class="mt-1 text-xs text-slate-300">Weighed Riverfront Waste Cleared</div>
            </div>
            <div>
              <div class="text-2xl sm:text-3xl font-heading font-bold tabular-nums">{{ stats()?.rescuesCompleted ?? 0 }}</div>
              <div class="mt-1 text-xs text-slate-300">AnimalCare Rescues Completed</div>
            </div>
          </div>
        }
      </div>
    </section>

    <!-- Hybrid Routing & Interactive Maharashtra Map -->
    <section class="mx-auto max-w-7xl px-4 py-14 sm:px-6 lg:px-8">
      <div class="grid gap-10 lg:grid-cols-12 items-start">
        <div class="lg:col-span-5 space-y-4">
          <h2 class="font-heading text-2xl font-bold text-[#142B3B]">How Hybrid Municipal Routing Works</h2>
          <p class="text-sm text-[#52616E] leading-relaxed">
            Every citizen submission receives advisory Gemini triage, then passes through deterministic PostGIS ward
            boundaries and department routing rules. Unmapped issues safely enter a Supervisor triage queue.
          </p>
          <div class="space-y-3 pt-2">
            <div class="rounded-md border border-[#D9E1E5] bg-white p-4">
              <div class="text-xs font-mono font-bold text-[#147D78]">01 &middot; GEO-COORDINATE PIN</div>
              <div class="mt-1 text-sm font-semibold text-[#142B3B]">Ward Containment &amp; Duplicate Check</div>
              <p class="mt-1 text-xs text-[#52616E]">PostGIS resolves Pune, Mumbai, Nashik, Yeola, Nagpur, or Chhatrapati Sambhajinagar ward zones and surfaces nearby reports.</p>
            </div>
            <div class="rounded-md border border-[#D9E1E5] bg-white p-4">
              <div class="text-xs font-mono font-bold text-[#147D78]">02 &middot; DETERMINISTIC DISPATCH</div>
              <div class="mt-1 text-sm font-semibold text-[#142B3B]">Department SLA &amp; Officer Queue</div>
              <p class="mt-1 text-xs text-[#52616E]">Active rules dispatch to Road Maintenance, Water Supply, Sanitation, Drainage, or Electrical teams with strict SLA windows.</p>
            </div>
            <div class="rounded-md border border-[#D9E1E5] bg-white p-4">
              <div class="text-xs font-mono font-bold text-[#147D78]">03 &middot; VERIFIED CLOSURE</div>
              <div class="mt-1 text-sm font-semibold text-[#142B3B]">Supervisor Sign-Off &amp; Citizen Reopen</div>
              <p class="mt-1 text-xs text-[#52616E]">Field engineers attach resolution logs and ₹ repair estimates; only Supervisors/Admins approve closure, while citizens retain reopen rights.</p>
            </div>
          </div>
          <a routerLink="/how-it-works" class="inline-flex items-center gap-1.5 text-sm font-semibold text-[#147D78] hover:underline pt-1">
            <span>Read architecture &amp; SLA rules</span>
            <lucide-icon [img]="ArrowRightIcon" class="h-4 w-4" />
          </a>
        </div>

        <div class="lg:col-span-7">
          <div class="flex flex-wrap items-center justify-between gap-2 mb-4">
            <div>
              <h2 class="font-heading text-2xl font-bold text-[#142B3B]">Maharashtra Civic &amp; Impact Map</h2>
              <p class="text-xs text-[#52616E]">Click any marker to inspect municipal tracking IDs, active campaigns, or impact audits.</p>
            </div>
            <a routerLink="/issues" class="text-sm font-semibold text-[#147D78] hover:underline">Open Full Explorer &rarr;</a>
          </div>
          <cp-civic-map
            [centerLat]="19.65"
            [centerLng]="75.35"
            [zoom]="6"
            [markers]="mapMarkers()"
            [zones]="mapZones()"
            height="420px"
          />
          <div class="mt-3 flex flex-wrap gap-5 text-xs text-[#52616E]">
            <span class="inline-flex items-center gap-1.5"><span class="h-2.5 w-2.5 rounded-full bg-amber-600 inline-block"></span> Civic Issues</span>
            <span class="inline-flex items-center gap-1.5"><span class="h-2.5 w-2.5 rounded-full bg-[#245B46] inline-block"></span> Green Campaigns</span>
            <span class="inline-flex items-center gap-1.5"><span class="h-2.5 w-2.5 rounded-full bg-[#147D78] inline-block"></span> Impact Audits</span>
            <span class="inline-flex items-center gap-1.5"><span class="h-2.5 w-2.5 rounded-full border border-sky-700 bg-sky-500/30 inline-block"></span> Municipal Wards</span>
          </div>
        </div>
      </div>
    </section>

    <!-- Civic Categories Strip -->
    <section class="border-y border-[#D9E1E5] bg-white">
      <div class="mx-auto max-w-7xl px-4 py-12 sm:px-6 lg:px-8">
        <div class="flex flex-wrap items-center justify-between gap-2 mb-6">
          <div>
            <h2 class="font-heading text-xl font-bold text-[#142B3B]">Municipal Issue Categories</h2>
            <p class="text-sm text-[#52616E]">Mapped directly to Municipal Corporation SLA resolution targets</p>
          </div>
          <a routerLink="/issues" class="text-sm font-semibold text-[#147D78] hover:underline">Browse All Issues</a>
        </div>
        <div class="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          @for (cat of categories().slice(0, 6); track cat.id) {
            <div class="rounded-md border border-[#D9E1E5] bg-[#F7F7F3] p-4">
              <div class="flex items-center justify-between gap-2">
                <span class="font-heading text-sm font-bold text-[#142B3B]">{{ cat.name }}</span>
                <span class="font-mono text-[11px] font-semibold text-[#52616E]">{{ cat.defaultPriority }}</span>
              </div>
              <p class="mt-1.5 text-xs text-[#52616E] leading-relaxed">{{ cat.description }}</p>
            </div>
          }
        </div>
      </div>
    </section>

    <!-- Featured Green Campaigns & AnimalCare Privacy Summary -->
    <section class="mx-auto max-w-7xl px-4 py-14 sm:px-6 lg:px-8 space-y-14">
      <div>
        <div class="flex items-center justify-between mb-6">
          <div>
            <h2 class="font-heading text-2xl font-bold text-[#142B3B]">Featured Environmental Drives</h2>
            <p class="text-sm text-[#52616E]">Capacity-locked volunteer campaigns with 30, 90, and 180-day follow-up audits</p>
          </div>
          <a routerLink="/campaigns" class="text-sm font-semibold text-[#147D78] hover:underline">All Campaigns &rarr;</a>
        </div>
        <div class="grid gap-6 md:grid-cols-3">
          @for (c of campaigns().slice(0, 3); track c.id) {
            <div class="rounded-lg border border-[#D9E1E5] bg-white overflow-hidden flex flex-col">
              <div class="aspect-video overflow-hidden">
                <cp-safe-image [src]="c.coverImage" [alt]="c.title" />
              </div>
              <div class="p-5 flex-1 flex flex-col justify-between space-y-3">
                <div>
                  <div class="flex items-center justify-between gap-2">
                    <span class="text-[11px] font-bold uppercase tracking-wider text-[#245B46]">{{ c.campaignType.replaceAll('_', ' ') }}</span>
                    <cp-status-badge [value]="c.status" />
                  </div>
                  <h3 class="mt-2 font-heading text-base font-bold text-[#142B3B]">{{ c.title }}</h3>
                  <p class="mt-1 text-xs font-medium text-[#147D78]">{{ c.locationName }}</p>
                  <p class="mt-1.5 text-xs text-[#52616E] line-clamp-2">{{ c.description }}</p>
                </div>
                <div class="pt-3 border-t border-slate-100 flex items-center justify-between text-xs text-[#52616E]">
                  <span>{{ c.eventDate }}</span>
                  <span class="font-semibold tabular-nums text-[#142B3B]">{{ c.registeredCount }}/{{ c.volunteerLimit }} volunteers</span>
                </div>
              </div>
            </div>
          }
        </div>
      </div>

      <!-- AnimalCare & Verified Impact Grid -->
      <div class="grid gap-8 lg:grid-cols-2">
        <div class="rounded-lg border border-[#D9E1E5] bg-white p-6 space-y-4">
          <div class="flex items-center justify-between">
            <div class="flex items-center gap-2 text-[#142B3B]">
              <lucide-icon [img]="ShieldAlertIcon" class="h-5 w-5 text-[#147D78]" />
              <h2 class="font-heading text-xl font-bold">AnimalCare Privacy-Safe Dispatch</h2>
            </div>
            <a routerLink="/animalcare" class="text-xs font-semibold text-[#147D78] hover:underline">View Zones</a>
          </div>
          <p class="text-xs text-[#52616E] leading-relaxed">
            Public views show approximate city zones only. Exact street coordinates are disclosed exclusively to verified
            Indian animal welfare partners (Demo) after explicit case acceptance.
          </p>
          <div class="divide-y divide-[#E2E8F0]">
            @for (ac of animalZones().slice(0, 3); track ac.id) {
              <div class="py-3 flex items-center justify-between gap-3">
                <div class="min-w-0">
                  <div class="text-sm font-semibold text-[#142B3B] truncate">{{ ac.species }} &middot; {{ ac.caseCode }}</div>
                  <div class="text-xs text-[#52616E] truncate">{{ ac.publicZoneLabel }}</div>
                </div>
                <cp-status-badge [value]="ac.status" />
              </div>
            }
          </div>
        </div>

        <div class="rounded-lg border border-[#D9E1E5] bg-white p-6 space-y-4">
          <div class="flex items-center justify-between">
            <div class="flex items-center gap-2 text-[#142B3B]">
              <lucide-icon [img]="LeafIcon" class="h-5 w-5 text-[#245B46]" />
              <h2 class="font-heading text-xl font-bold">Verified Impact Ledger</h2>
            </div>
            <a routerLink="/impact" class="text-xs font-semibold text-[#147D78] hover:underline">All Stories</a>
          </div>
          <div class="divide-y divide-[#E2E8F0]">
            @for (s of stories().slice(0, 3); track s.id) {
              <div class="py-3 space-y-1">
                <div class="flex items-center justify-between gap-2">
                  <span class="text-sm font-semibold text-[#142B3B]">{{ s.title }}</span>
                  <cp-status-badge [value]="s.dataClassification" />
                </div>
                <p class="text-xs text-[#52616E] line-clamp-2">{{ s.summary }}</p>
              </div>
            }
          </div>
        </div>
      </div>
    </section>

    <!-- Partner Organizations (Demo) & FAQ -->
    <section class="border-t border-[#D9E1E5] bg-white">
      <div class="mx-auto max-w-7xl px-4 py-14 sm:px-6 lg:px-8 grid gap-12 lg:grid-cols-2">
        <div>
          <h2 class="font-heading text-xl font-bold text-[#142B3B]">Sample Partner Organizations (Demo)</h2>
          <p class="mt-1 text-sm text-[#52616E]">Fictional demonstration NGOs seeded to showcase verification and dispatch workflows</p>
          <div class="mt-4 space-y-3">
            @for (org of orgs().slice(0, 4); track org.id) {
              <div class="rounded-md border border-[#D9E1E5] bg-[#F7F7F3] p-4 flex items-start justify-between gap-3">
                <div class="min-w-0">
                  <div class="text-sm font-bold text-[#142B3B]">{{ org.name }}</div>
                  <div class="text-xs text-[#52616E] mt-0.5">{{ org.serviceZones }} &middot; {{ org.operatingHours }}</div>
                </div>
                <cp-status-badge [value]="org.verificationStatus" />
              </div>
            }
          </div>
        </div>

        <div>
          <h2 class="font-heading text-xl font-bold text-[#142B3B]">Frequently Asked Questions</h2>
          <div class="mt-4 divide-y divide-[#D9E1E5] border-y border-[#D9E1E5]">
            @for (faq of faqs; track faq.q; let idx = $index) {
              <div class="py-3.5">
                <button
                  type="button"
                  (click)="openFaq.set(openFaq() === idx ? null : idx)"
                  class="w-full flex items-center justify-between text-left text-sm font-semibold text-[#142B3B]"
                >
                  <span>{{ faq.q }}</span>
                  <lucide-icon [img]="ChevronDownIcon" class="h-4 w-4 shrink-0 text-[#52616E]" />
                </button>
                @if (openFaq() === idx) {
                  <p class="mt-2 text-xs text-[#52616E] leading-relaxed">{{ faq.a }}</p>
                }
              </div>
            }
          </div>
        </div>
      </div>
    </section>
  `,
})
export class HomeComponent implements OnInit {
  private readonly api = inject(ApiService);
  readonly auth = inject(AuthService);

  readonly stats = signal<PublicStats | null>(null);
  readonly categories = signal<ComplaintCategory[]>([]);
  readonly jurisdictions = signal<Jurisdiction[]>([]);
  readonly issues = signal<ComplaintItem[]>([]);
  readonly campaigns = signal<CampaignItem[]>([]);
  readonly animalZones = signal<AnimalCaseItem[]>([]);
  readonly stories = signal<ImpactStoryItem[]>([]);
  readonly orgs = signal<OrganizationItem[]>([]);
  readonly loading = signal(true);
  readonly backendOffline = signal(false);

  trackingCode = '';
  readonly trackingLoading = signal(false);
  readonly trackingError = signal('');
  readonly trackedResult = signal<{ issue: ComplaintItem; timeline: StatusHistoryEntry[] } | null>(null);
  readonly openFaq = signal<number | null>(0);

  readonly ArrowRightIcon = ArrowRight;
  readonly SearchIcon = Search;
  readonly ShieldAlertIcon = ShieldAlert;
  readonly LeafIcon = Leaf;
  readonly ChevronDownIcon = ChevronDown;

  readonly faqs = [
    {
      q: 'How does CivicPulse route complaints across Maharashtra wards?',
      a: 'Coordinates are matched against PostGIS boundaries for Pune, Mumbai, Nashik, Yeola, Nagpur, and Chhatrapati Sambhajinagar along with active routing rules. Unmapped categories or out-of-zone pins enter Supervisor manual triage.',
    },
    {
      q: 'Why are exact AnimalCare addresses masked on public pages?',
      a: 'To protect injured or trapped street animals from interference, public views display approximate city zones only. Exact addresses are released solely to verified partner NGOs after explicit acceptance.',
    },
    {
      q: 'Does CommunityAid accept UPI or cash donations?',
      a: 'No. CommunityAid strictly coordinates physical equipment, animal transport crates, tree-guards, and volunteer hours (₹0 financial transfers). Optional INR (₹) values indicate physical replacement cost only.',
    },
    {
      q: 'Are the listed organizations real municipal bodies or NGOs?',
      a: 'No. All seeded departments, wards, accounts, and NGOs are clearly labeled demonstration records created to evaluate CivicPulse workflows transparently.',
    },
  ];

  readonly mapZones = computed<CivicMapZone[]>(() => toMapZones(this.jurisdictions()));

  readonly mapMarkers = computed<CivicMapMarker[]>(() => {
    const issueMarkers: CivicMapMarker[] = this.issues().slice(0, 20).map((i) => ({
      id: `issue-${i.id}`,
      lat: i.latitude,
      lng: i.longitude,
      title: i.title,
      subtitle: `${i.trackingId} · ${i.status}`,
      badge: i.categoryName || 'Civic Issue',
      kind: 'issue',
    }));
    const campMarkers: CivicMapMarker[] = this.campaigns().slice(0, 10).map((c) => ({
      id: `camp-${c.id}`,
      lat: c.latitude,
      lng: c.longitude,
      title: c.title,
      subtitle: `${c.eventDate} · ${c.registeredCount}/${c.volunteerLimit} volunteers`,
      badge: 'Green Campaign',
      kind: 'campaign',
    }));
    const storyMarkers: CivicMapMarker[] = this.stories().slice(0, 10).map((s) => ({
      id: `story-${s.id}`,
      lat: s.latitude,
      lng: s.longitude,
      title: s.title,
      subtitle: s.locationLabel,
      badge: `${s.dataClassification} Impact`,
      kind: 'story',
    }));
    return [...issueMarkers, ...campMarkers, ...storyMarkers];
  });

  ngOnInit(): void {
    this.api.getPublicOverview().subscribe({
      next: (res) => {
        this.loading.set(false);
        this.backendOffline.set(false);
        this.stats.set(res.stats);
        this.loadPublicCollections();
      },
      error: () => {
        this.loading.set(false);
        this.backendOffline.set(true);
      },
    });
  }

  private loadPublicCollections(): void {
    this.api.getCategories().subscribe({ next: (res) => this.categories.set(res.categories), error: () => {} });
    this.api.getJurisdictions().subscribe({ next: (res) => this.jurisdictions.set(res.jurisdictions), error: () => {} });
    this.api.getPublicIssues().subscribe({ next: (res) => this.issues.set(res.issues), error: () => {} });
    this.api.getPublicCampaigns().subscribe({ next: (res) => this.campaigns.set(res.campaigns), error: () => {} });
    this.api.getPublicAnimalZones().subscribe({ next: (res) => this.animalZones.set(res.cases), error: () => {} });
    this.api.getPublicImpactStories().subscribe({ next: (res) => this.stories.set(res.stories), error: () => {} });
    this.api.getPublicOrganizations().subscribe({ next: (res) => this.orgs.set(res.organizations), error: () => {} });
  }

  tryTrackingSample(code: string): void {
    this.trackingCode = code;
    this.lookupTracking();
  }

  lookupTracking(): void {
    const code = this.trackingCode.trim();
    if (!code) return;
    this.trackingLoading.set(true);
    this.trackingError.set('');
    this.trackedResult.set(null);
    this.api.trackIssue(code).subscribe({
      next: (res) => {
        this.trackedResult.set(res);
        this.trackingLoading.set(false);
      },
      error: (err) => {
        this.trackingError.set(extractApiErrorMessage(err, 'Tracking ID not found.'));
        this.trackingLoading.set(false);
      },
    });
  }
}
