import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { LucideAngularModule, Search } from 'lucide-angular';
import { ApiService } from '../core/services/api.service';
import { toMapZones } from '../core/constants/civic.constants';
import { ComplaintCategory, ComplaintItem, Jurisdiction, StatusHistoryEntry } from '../core/models/civic.models';
import { CivicMapComponent, CivicMapMarker, CivicMapZone } from '../shared/components/civic-map.component';
import { StatusBadgeComponent } from '../shared/components/status-badge.component';

@Component({
  selector: 'cp-issue-explorer',
  standalone: true,
  imports: [FormsModule, DatePipe, RouterLink, LucideAngularModule, CivicMapComponent, StatusBadgeComponent],
  template: `
    <div class="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:px-8 space-y-6">
      <div class="flex flex-col sm:flex-row sm:items-end sm:justify-between gap-4 border-b border-[#D9E1E5] pb-5">
        <div>
          <span class="text-xs font-bold uppercase tracking-wider text-[#147D78]">Maharashtra Municipal Issue Registry</span>
          <h1 class="mt-1 font-heading text-3xl font-bold text-[#142B3B]">Public Civic Issue Explorer</h1>
          <p class="mt-1 text-sm text-[#52616E]">
            Inspect reported municipal grievances, SLA deadlines, and department progress across Pune, Mumbai, Nashik, Yeola, Nagpur, and Chhatrapati Sambhajinagar.
          </p>
        </div>
        <a routerLink="/app/report" class="inline-flex items-center justify-center rounded-md bg-[#147D78] px-4 py-2.5 text-sm font-semibold text-white hover:bg-[#0F6460] transition-colors shrink-0">
          Report New Issue
        </a>
      </div>

      @if (backendOffline()) {
        <div class="rounded-md border border-amber-300 bg-amber-50 px-4 py-3 text-xs text-amber-950">
          Spring Boot backend is offline on port <code class="font-mono">8080</code>. Start the backend server locally to browse live PostGIS issue records.
        </div>
      }

      <!-- Filter Bar -->
      <div class="rounded-lg border border-[#D9E1E5] bg-white p-4 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <div class="relative">
          <lucide-icon [img]="SearchIcon" class="h-4 w-4 text-slate-400 absolute left-3 top-2.5" />
          <input
            [(ngModel)]="search"
            (ngModelChange)="loadIssues()"
            placeholder="Search ID or road (e.g. FC Road, Yeola)..."
            class="w-full rounded-md border border-[#D9E1E5] pl-9 pr-3 py-2 text-sm text-[#142B3B]"
          />
        </div>
        <select [(ngModel)]="selectedCategory" (ngModelChange)="loadIssues()" class="rounded-md border border-[#D9E1E5] bg-white px-3 py-2 text-sm text-[#142B3B]">
          <option value="ALL">All Categories</option>
          @for (c of categories(); track c.id) {
            <option [value]="c.code">{{ c.name }}</option>
          }
        </select>
        <select [(ngModel)]="selectedWard" (ngModelChange)="loadIssues()" class="rounded-md border border-[#D9E1E5] bg-white px-3 py-2 text-sm text-[#142B3B]">
          <option value="ALL">All Cities &amp; Wards</option>
          @for (j of jurisdictions(); track j.id) {
            <option [value]="j.code">{{ j.code }} &middot; {{ j.name }}</option>
          }
        </select>
        <select [(ngModel)]="selectedStatus" (ngModelChange)="loadIssues()" class="rounded-md border border-[#D9E1E5] bg-white px-3 py-2 text-sm text-[#142B3B]">
          <option value="ALL">All Statuses</option>
          <option value="SUBMITTED">Submitted</option>
          <option value="UNDER_REVIEW">Under Review</option>
          <option value="ASSIGNED">Assigned</option>
          <option value="IN_PROGRESS">In Progress</option>
          <option value="RESOLVED">Resolved</option>
          <option value="CLOSED">Closed</option>
        </select>
      </div>

      <cp-civic-map [markers]="mapMarkers()" [zones]="mapZones()" [zoom]="6" height="340px" />

      <div class="grid gap-6 lg:grid-cols-12">
        <div class="lg:col-span-7 space-y-3">
          @if (loading()) {
            @for (item of [1, 2, 3]; track item) {
              <div class="h-32 animate-pulse rounded-lg border border-[#D9E1E5] bg-white p-4"></div>
            }
          } @else {
            @for (issue of issues(); track issue.id) {
              <button
                type="button"
                (click)="inspectIssue(issue.trackingId)"
                class="w-full text-left rounded-lg border bg-white p-4 transition-colors"
                [class.border-[#147D78]]="detail()?.issue?.trackingId === issue.trackingId"
                [class.bg-[#F7F7F3]]="detail()?.issue?.trackingId === issue.trackingId"
                [class.border-[#D9E1E5]]="detail()?.issue?.trackingId !== issue.trackingId"
              >
                <div class="flex flex-wrap items-center justify-between gap-2">
                  <div class="flex items-center gap-2">
                    <span class="font-mono text-xs font-bold text-[#142B3B]">{{ issue.trackingId }}</span>
                    @if (issue.isDemo) {
                      <span class="rounded bg-slate-100 px-1.5 py-0.5 text-[10px] font-semibold uppercase text-[#52616E]">Sample Demo</span>
                    }
                    @if (issue.isOverdue) {
                      <cp-status-badge value="OVERDUE" />
                    }
                  </div>
                  <cp-status-badge [value]="issue.status" />
                </div>
                <h3 class="mt-2 font-heading text-base font-bold text-[#142B3B]">{{ issue.title }}</h3>
                <p class="mt-1 text-xs text-[#52616E] line-clamp-2 leading-relaxed">{{ issue.description }}</p>
                <div class="mt-3 flex flex-wrap gap-x-4 gap-y-1 text-xs text-[#52616E]">
                  <span>{{ issue.categoryName }}</span>
                  <span>{{ issue.departmentName || 'Manual Triage Queue' }}</span>
                  <span>{{ issue.wardName || 'Outside Municipal Wards' }}</span>
                  <span>Priority: <strong class="text-[#142B3B]">{{ issue.priority }}</strong></span>
                </div>
              </button>
            } @empty {
              <div class="rounded-lg border border-[#D9E1E5] bg-white p-8 text-center space-y-3">
                <p class="text-sm font-medium text-[#142B3B]">No municipal issues match your selected filters.</p>
                <button
                  type="button"
                  (click)="resetFilters()"
                  class="rounded-md border border-[#D9E1E5] px-3 py-1.5 text-xs font-semibold text-[#147D78] hover:bg-[#F7F7F3]"
                >
                  Clear All Filters
                </button>
              </div>
            }
          }
        </div>

        <div class="lg:col-span-5">
          <div class="sticky top-20 rounded-lg border border-[#D9E1E5] bg-white p-5 space-y-4">
            <h2 class="font-heading text-lg font-bold text-[#142B3B]">Public Status Timeline</h2>
            @if (detail(); as d) {
              <div class="space-y-2 border-b border-slate-100 pb-4">
                <div class="flex items-center justify-between gap-2">
                  <span class="font-mono text-xs font-bold text-[#147D78]">{{ d.issue.trackingId }}</span>
                  <cp-status-badge [value]="d.issue.status" />
                </div>
                <div class="text-sm font-bold text-[#142B3B]">{{ d.issue.title }}</div>
                <div class="text-xs text-[#52616E]">{{ d.issue.addressText }}</div>
                @if (d.issue.resolutionNotes) {
                  <div class="rounded-md border border-[#D9E1E5] bg-[#F7F7F3] p-3 text-xs text-[#142B3B]">
                    <strong>Resolution:</strong> {{ d.issue.resolutionNotes }}
                  </div>
                }
              </div>
              <ol class="space-y-3">
                @for (step of d.timeline; track step.id) {
                  <li class="flex gap-3">
                    <span class="mt-1.5 h-2 w-2 rounded-full bg-[#147D78] shrink-0"></span>
                    <div class="space-y-0.5">
                      <div class="text-xs font-bold text-[#142B3B]">{{ step.toStatus.replaceAll('_', ' ') }}</div>
                      <div class="text-xs text-[#52616E]">{{ step.note }}</div>
                      <div class="text-[10px] text-slate-400">{{ step.createdAt | date: 'medium' }}</div>
                    </div>
                  </li>
                }
              </ol>
            } @else {
              <p class="text-xs text-[#52616E]">Select any municipal issue card on the left to inspect its chronological status timeline.</p>
            }
          </div>
        </div>
      </div>
    </div>
  `,
})
export class IssueExplorerComponent implements OnInit {
  private readonly api = inject(ApiService);

  readonly issues = signal<ComplaintItem[]>([]);
  readonly categories = signal<ComplaintCategory[]>([]);
  readonly jurisdictions = signal<Jurisdiction[]>([]);
  readonly detail = signal<{ issue: ComplaintItem; timeline: StatusHistoryEntry[] } | null>(null);
  readonly loading = signal(true);

  search = '';
  selectedCategory = 'ALL';
  selectedWard = 'ALL';
  selectedStatus = 'ALL';
  readonly backendOffline = signal(false);
  readonly SearchIcon = Search;

  readonly mapZones = computed<CivicMapZone[]>(() => toMapZones(this.jurisdictions()));

  readonly mapMarkers = computed<CivicMapMarker[]>(() =>
    this.issues().map((i) => ({
      id: i.id,
      lat: i.latitude,
      lng: i.longitude,
      title: i.title,
      subtitle: `${i.trackingId} · ${i.departmentName || 'Triage'}`,
      badge: i.status,
      kind: 'issue',
    }))
  );

  ngOnInit(): void {
    this.api.getCategories().subscribe({
      next: (res) => {
        this.categories.set(res.categories);
        this.api.getJurisdictions().subscribe({ next: (jRes) => this.jurisdictions.set(jRes.jurisdictions), error: () => {} });
        this.loadIssues();
      },
      error: () => {
        this.loading.set(false);
        this.backendOffline.set(true);
      },
    });
  }

  loadIssues(): void {
    this.loading.set(true);
    this.api
      .getPublicIssues({
        category: this.selectedCategory,
        ward: this.selectedWard,
        status: this.selectedStatus,
        search: this.search,
      })
      .subscribe({
        next: (res) => {
          this.loading.set(false);
          this.backendOffline.set(false);
          this.issues.set(res.issues);
          if (!this.detail() && res.issues.length > 0) {
            this.inspectIssue(res.issues[0].trackingId);
          }
        },
        error: () => {
          this.loading.set(false);
          this.backendOffline.set(true);
        },
      });
  }

  resetFilters(): void {
    this.search = '';
    this.selectedCategory = 'ALL';
    this.selectedWard = 'ALL';
    this.selectedStatus = 'ALL';
    this.loadIssues();
  }

  inspectIssue(trackingId: string): void {
    this.api.trackIssue(trackingId).subscribe({
      next: (res) => this.detail.set(res),
      error: () => {},
    });
  }
}
