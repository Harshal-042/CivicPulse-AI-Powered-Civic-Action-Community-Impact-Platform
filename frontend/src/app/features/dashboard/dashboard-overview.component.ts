import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { LucideAngularModule, ArrowRight, ClipboardList, HeartPulse, MapPinPlus, Trees } from 'lucide-angular';
import { AuthService } from '../../core/auth/auth.service';
import { ApiService } from '../../core/services/api.service';
import { AnimalCaseItem, CampaignItem, ComplaintItem } from '../../core/models/civic.models';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';

@Component({
  selector: 'cp-dashboard-overview',
  standalone: true,
  imports: [RouterLink, LucideAngularModule, StatusBadgeComponent],
  template: `
    <div class="space-y-6">
      <div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 border-b border-[#D9E1E5] pb-5">
        <div>
          <span class="text-xs font-bold uppercase tracking-wider text-[#147D78]">Maharashtra Municipal &amp; Community Workspace</span>
          <h1 class="mt-1 font-heading text-2xl sm:text-3xl font-bold text-[#142B3B]">
            Welcome, {{ auth.user()?.fullName }}
          </h1>
          <p class="mt-1 text-sm text-[#52616E]">
            Active role: <strong class="font-mono text-[#142B3B]">{{ auth.role() }}</strong> &middot; Live PostgreSQL &amp; PostGIS ledger
          </p>
        </div>
        <div class="flex flex-wrap gap-2.5">
          <a routerLink="/app/report" class="inline-flex items-center gap-2 rounded-md bg-[#142B3B] px-4 py-2 text-sm font-semibold text-white hover:bg-[#1E3B4F] transition-colors">
            <lucide-icon [img]="ReportIcon" class="h-4 w-4" />
            <span>Report Issue</span>
          </a>
          @if (isStaff()) {
            <a routerLink="/app/admin" class="inline-flex items-center gap-2 rounded-md border border-[#147D78] bg-white px-4 py-2 text-sm font-semibold text-[#147D78] hover:bg-[#F7F7F3] transition-colors">
              <span>Governance &amp; Analytics</span>
            </a>
          }
        </div>
      </div>

      <!-- Role-Relevant Summary Cards -->
      <div class="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <div class="rounded-lg border border-[#D9E1E5] bg-white p-5">
          <div class="text-xs font-semibold uppercase tracking-wider text-[#52616E]">Visible Complaints</div>
          <div class="mt-2 text-3xl font-heading font-bold text-[#142B3B] tabular-nums">{{ complaints().length }}</div>
          <div class="mt-1 text-xs text-[#52616E]">{{ overdueCount() }} overdue &middot; {{ triageCount() }} need triage</div>
        </div>
        <div class="rounded-lg border border-[#D9E1E5] bg-white p-5">
          <div class="text-xs font-semibold uppercase tracking-wider text-[#52616E]">Green Campaigns</div>
          <div class="mt-2 text-3xl font-heading font-bold text-[#245B46] tabular-nums">{{ campaigns().length }}</div>
          <div class="mt-1 text-xs text-[#52616E]">{{ myRegistrationsCount() }} active registrations</div>
        </div>
        <div class="rounded-lg border border-[#D9E1E5] bg-white p-5">
          <div class="text-xs font-semibold uppercase tracking-wider text-[#52616E]">AnimalCare Cases</div>
          <div class="mt-2 text-3xl font-heading font-bold text-[#147D78] tabular-nums">{{ animalCases().length }}</div>
          <div class="mt-1 text-xs text-[#52616E]">Privacy-protected rescue queue</div>
        </div>
        <div class="rounded-lg border border-[#D9E1E5] bg-white p-5">
          <div class="text-xs font-semibold uppercase tracking-wider text-[#52616E]">CommunityAid</div>
          <div class="mt-2 text-3xl font-heading font-bold text-[#142B3B] tabular-nums">{{ aidRequestsCount() }}</div>
          <div class="mt-1 text-xs text-[#52616E]">&#8377;0 cash &middot; Supply &amp; transport needs</div>
        </div>
      </div>

      <!-- Recent Complaints Queue & Data Distribution -->
      <div class="grid gap-6 lg:grid-cols-12">
        <div class="lg:col-span-7 rounded-lg border border-[#D9E1E5] bg-white p-5 space-y-4">
          <div class="flex items-center justify-between">
            <h2 class="font-heading text-lg font-bold text-[#142B3B]">Active Complaints Queue</h2>
            <a routerLink="/app/complaints" class="text-xs font-semibold text-[#147D78] hover:underline">Manage All &rarr;</a>
          </div>
          @if (loading()) {
            <div class="space-y-2.5">
              @for (item of [1, 2, 3]; track item) {
                <div class="h-14 animate-pulse rounded bg-[#F7F7F3]"></div>
              }
            </div>
          } @else {
            <div class="divide-y divide-[#E2E8F0]">
              @for (c of complaints().slice(0, 5); track c.id) {
                <div class="py-3 flex items-start justify-between gap-3">
                  <div class="min-w-0">
                    <div class="flex flex-wrap items-center gap-2">
                      <span class="font-mono text-xs font-bold text-[#142B3B]">{{ c.trackingId }}</span>
                      @if (c.isOverdue) { <cp-status-badge value="OVERDUE" /> }
                      @if (c.needsTriage) { <cp-status-badge value="UNDER_REVIEW" /> }
                    </div>
                    <div class="mt-0.5 text-sm font-semibold text-[#142B3B] truncate">{{ c.title }}</div>
                    <div class="text-xs text-[#52616E]">{{ c.departmentName || 'Manual Triage' }} &middot; {{ c.wardName || 'Outside Wards' }}</div>
                  </div>
                  <cp-status-badge [value]="c.status" />
                </div>
              } @empty {
                <p class="py-6 text-center text-xs text-[#52616E]">No complaints currently queued for your scope.</p>
              }
            </div>
          }
        </div>

        <div class="lg:col-span-5 space-y-6">
          <!-- Proportional Status Distribution -->
          <div class="rounded-lg border border-[#D9E1E5] bg-white p-5 space-y-3">
            <div class="flex items-center justify-between">
              <h2 class="font-heading text-base font-bold text-[#142B3B]">Complaint Status Breakdown</h2>
              <span class="text-[11px] font-mono text-[#52616E] tabular-nums">{{ complaints().length }} total</span>
            </div>
            @for (bucket of statusBreakdown(); track bucket.label) {
              <div class="space-y-1 text-xs">
                <div class="flex items-center justify-between text-[#52616E]">
                  <span class="font-medium text-[#142B3B]">{{ bucket.label }}</span>
                  <span class="font-mono tabular-nums">{{ bucket.count }} ({{ bucket.pct }}%)</span>
                </div>
                <div class="h-1.5 w-full rounded-full bg-[#EBF0F2] overflow-hidden">
                  <div class="h-full rounded-full" [class]="bucket.barClass" [style.width.%]="bucket.pct"></div>
                </div>
              </div>
            }
          </div>

          <div class="rounded-lg border border-[#D9E1E5] bg-white p-5 space-y-3">
            <h2 class="font-heading text-base font-bold text-[#142B3B]">Quick Module Launch</h2>
            <div class="space-y-2.5">
              <a routerLink="/app/complaints" class="flex items-center justify-between rounded-md border border-[#D9E1E5] bg-[#F7F7F3] p-3 hover:border-[#147D78] transition-colors">
                <div class="flex items-center gap-3">
                  <lucide-icon [img]="ClipboardIcon" class="h-4 w-4 text-[#147D78]" />
                  <span class="text-sm font-semibold text-[#142B3B]">Complaints &amp; Supervisor Triage</span>
                </div>
                <lucide-icon [img]="ArrowIcon" class="h-4 w-4 text-[#52616E]" />
              </a>
              @if (!isDepartmentOnly()) {
                <a routerLink="/app/animalcare" class="flex items-center justify-between rounded-md border border-[#D9E1E5] bg-[#F7F7F3] p-3 hover:border-[#147D78] transition-colors">
                  <div class="flex items-center gap-3">
                    <lucide-icon [img]="HeartIcon" class="h-4 w-4 text-[#147D78]" />
                    <span class="text-sm font-semibold text-[#142B3B]">AnimalCare Rescue Dispatch</span>
                  </div>
                  <lucide-icon [img]="ArrowIcon" class="h-4 w-4 text-[#52616E]" />
                </a>
                <a routerLink="/app/campaigns" class="flex items-center justify-between rounded-md border border-[#D9E1E5] bg-[#F7F7F3] p-3 hover:border-[#147D78] transition-colors">
                  <div class="flex items-center gap-3">
                    <lucide-icon [img]="TreesIcon" class="h-4 w-4 text-[#245B46]" />
                    <span class="text-sm font-semibold text-[#142B3B]">Environmental Campaigns</span>
                  </div>
                  <lucide-icon [img]="ArrowIcon" class="h-4 w-4 text-[#52616E]" />
                </a>
              }
            </div>
          </div>
        </div>
      </div>
    </div>
  `,
})
export class DashboardOverviewComponent implements OnInit {
  readonly auth = inject(AuthService);
  private readonly api = inject(ApiService);

  readonly complaints = signal<ComplaintItem[]>([]);
  readonly campaigns = signal<CampaignItem[]>([]);
  readonly animalCases = signal<AnimalCaseItem[]>([]);
  readonly myRegistrationsCount = signal(0);
  readonly aidRequestsCount = signal(0);
  readonly loading = signal(true);

  readonly ReportIcon = MapPinPlus;
  readonly ClipboardIcon = ClipboardList;
  readonly HeartIcon = HeartPulse;
  readonly TreesIcon = Trees;
  readonly ArrowIcon = ArrowRight;

  readonly overdueCount = computed(() => this.complaints().filter((c) => c.isOverdue).length);
  readonly triageCount = computed(() => this.complaints().filter((c) => c.needsTriage).length);
  readonly isStaff = computed(() => this.auth.hasAnyRole(['DEPARTMENT_OFFICER', 'SUPERVISOR', 'ADMIN']));
  readonly isDepartmentOnly = computed(() => this.auth.hasAnyRole(['DEPARTMENT_OFFICER', 'SUPERVISOR']));

  readonly statusBreakdown = computed(() => {
    const items = this.complaints();
    const total = items.length || 1;
    const active = items.filter((c) => ['SUBMITTED', 'ACKNOWLEDGED', 'ASSIGNED', 'IN_PROGRESS', 'REOPENED'].includes(c.status)).length;
    const triage = items.filter((c) => c.status === 'UNDER_REVIEW' || c.status === 'ON_HOLD').length;
    const resolved = items.filter((c) => c.status === 'RESOLVED' || c.status === 'CLOSED').length;
    return [
      { label: 'Active Dispatch & Field Work', count: active, pct: items.length ? Math.round((active / total) * 100) : 0, barClass: 'bg-[#147D78]' },
      { label: 'Triage & Review Queue', count: triage, pct: items.length ? Math.round((triage / total) * 100) : 0, barClass: 'bg-amber-600' },
      { label: 'Resolved & Verified Closed', count: resolved, pct: items.length ? Math.round((resolved / total) * 100) : 0, barClass: 'bg-[#245B46]' },
    ];
  });

  ngOnInit(): void {
    this.api.listComplaints().subscribe({
      next: (res) => {
        this.complaints.set(res.complaints);
        this.loading.set(false);
      },
      error: () => {
        this.loading.set(false);
      },
    });
    this.api.listCampaigns().subscribe({ next: (res) => this.campaigns.set(res.campaigns), error: () => {} });
    if (!this.isDepartmentOnly()) {
      this.api.listAnimalCases().subscribe({ next: (res) => this.animalCases.set(res.cases), error: () => {} });
      this.api.myCampaignRegistrations().subscribe({
        next: (res) => this.myRegistrationsCount.set(res.registrations.filter((r) => r.status !== 'CANCELLED').length),
        error: () => {},
      });
      this.api.listCommunityAid().subscribe({ next: (res) => this.aidRequestsCount.set(res.requests.length), error: () => {} });
    }
  }
}
