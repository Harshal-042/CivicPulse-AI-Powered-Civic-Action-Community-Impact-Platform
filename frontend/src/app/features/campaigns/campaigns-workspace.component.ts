import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService } from '../../core/services/api.service';
import { AuthService } from '../../core/auth/auth.service';
import { extractApiErrorMessage } from '../../core/interceptors/auth.interceptor';
import { CampaignItem } from '../../core/models/civic.models';
import { CivicMapComponent } from '../../shared/components/civic-map.component';
import { SafeImageComponent } from '../../shared/components/safe-image.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';

function defaultUpcomingDate(daysAhead = 7): string {
  const dt = new Date();
  dt.setDate(dt.getDate() + daysAhead);
  return dt.toISOString().slice(0, 10);
}

@Component({
  selector: 'cp-campaigns-workspace',
  standalone: true,
  imports: [ReactiveFormsModule, FormsModule, CivicMapComponent, SafeImageComponent, StatusBadgeComponent],
  template: `
    <div class="space-y-6">
      <div>
        <h1 class="font-heading text-2xl sm:text-3xl font-bold text-[#142B3B]">Green Campaigns &amp; Volunteer Operations</h1>
        <p class="mt-1 text-sm text-[#52616E]">
          Join capacity-locked drives, log volunteer hours &amp; evidence, record 30/90/180-day follow-ups, and publish verified impact stories.
        </p>
      </div>

      @if (notice()) {
        <div class="rounded-md border border-[#147D78]/30 bg-[#147D78]/10 p-3 text-xs text-[#0F6460]">{{ notice() }}</div>
      }
      @if (errorMsg()) {
        <div class="rounded-md border border-red-300 bg-red-50 p-3 text-xs text-red-800">{{ errorMsg() }}</div>
      }

      @if (canOrganize()) {
        <form [formGroup]="createForm" (ngSubmit)="createCampaign()" class="rounded-lg border border-[#D9E1E5] bg-white p-5 space-y-4">
          <div class="flex items-center justify-between">
            <h2 class="font-heading text-lg font-bold text-[#142B3B]">Launch New Environmental Campaign (Verified Org)</h2>
            <button type="button" (click)="aiDraft()" class="text-xs font-semibold text-[#147D78] hover:underline">AI Draft Description</button>
          </div>
          <div class="grid gap-3 sm:grid-cols-3">
            <input formControlName="title" aria-label="Campaign title" placeholder="e.g., Mula-Mutha Bund Garden River Drive" class="rounded border border-[#D9E1E5] px-3 py-1.5 text-sm" />
            <select formControlName="campaignType" aria-label="Campaign type" class="rounded border border-[#D9E1E5] bg-white px-3 py-1.5 text-sm">
              <option value="RIVER_CLEANUP">RIVER_CLEANUP</option>
              <option value="LAKE_RESTORATION">LAKE_RESTORATION</option>
              <option value="TREE_PLANTATION">TREE_PLANTATION</option>
              <option value="NEIGHBORHOOD_CLEANLINESS">NEIGHBORHOOD_CLEANLINESS</option>
              <option value="BIODIVERSITY">BIODIVERSITY</option>
              <option value="PUBLIC_AWARENESS">PUBLIC_AWARENESS</option>
            </select>
            <input formControlName="locationName" aria-label="Campaign location" placeholder="e.g., Bund Garden Ghat, Pune" class="rounded border border-[#D9E1E5] px-3 py-1.5 text-sm" />
            <input type="date" formControlName="eventDate" aria-label="Event date" class="rounded border border-[#D9E1E5] px-3 py-1.5 text-sm" />
            <input formControlName="scheduleText" aria-label="Schedule" placeholder="07:30 - 11:30 IST" class="rounded border border-[#D9E1E5] px-3 py-1.5 text-sm" />
            <input type="number" formControlName="volunteerLimit" aria-label="Volunteer capacity" placeholder="Volunteer cap" class="rounded border border-[#D9E1E5] px-3 py-1.5 text-sm" />
          </div>
          <textarea rows="2" formControlName="description" aria-label="Campaign description" placeholder="Campaign goals and briefing..." class="w-full rounded border border-[#D9E1E5] px-3 py-1.5 text-sm"></textarea>
          <input formControlName="equipmentRequirements" aria-label="Equipment requirements" placeholder="Required gear..." class="w-full rounded border border-[#D9E1E5] px-3 py-1.5 text-sm" />
          <div class="space-y-1.5">
            <div class="text-xs font-semibold text-[#52616E]">
              Click map to pin drive site ({{ createForm.controls.latitude.value }}, {{ createForm.controls.longitude.value }})
            </div>
            <cp-civic-map
              [centerLat]="createForm.controls.latitude.value"
              [centerLng]="createForm.controls.longitude.value"
              [zoom]="11"
              [interactivePick]="true"
              (coordinateSelected)="onCampaignPin($event)"
              height="180px"
            />
          </div>
          <button type="submit" [disabled]="createForm.invalid" class="rounded-md bg-[#245B46] px-4 py-2 text-sm font-semibold text-white disabled:opacity-50">
            Publish Campaign
          </button>
        </form>
      }

      <!-- Campaigns Grid -->
      <div class="grid gap-6 md:grid-cols-2 lg:grid-cols-3">
        @for (c of campaigns(); track c.id) {
          <div class="rounded-lg border border-[#D9E1E5] bg-white overflow-hidden flex flex-col">
            <div class="aspect-video overflow-hidden">
              <cp-safe-image [src]="c.coverImage" [alt]="c.title" />
            </div>
            <div class="p-5 flex-1 flex flex-col justify-between space-y-4">
              <div class="space-y-2">
                <div class="flex items-center justify-between gap-2">
                  <span class="text-[11px] font-bold uppercase text-[#245B46]">{{ c.campaignType.replaceAll('_', ' ') }}</span>
                  <cp-status-badge [value]="c.status" />
                </div>
                <h3 class="font-heading text-base font-bold text-[#142B3B]">{{ c.title }}</h3>
                <p class="text-xs text-[#52616E]">{{ c.locationName }} &middot; {{ c.eventDate }}</p>
                <div class="text-xs font-semibold tabular-nums text-[#142B3B]">
                  Capacity: {{ c.registeredCount }} / {{ c.volunteerLimit }} volunteers
                </div>
                <div class="h-1.5 w-full rounded-full bg-[#EBF0F2] overflow-hidden">
                  <div class="h-full rounded-full bg-[#245B46]" [style.width.%]="c.volunteerLimit ? Math.min(100, (c.registeredCount / c.volunteerLimit) * 100) : 0"></div>
                </div>
                @if (c.wasteCollectedKg > 0 || c.treesPlanted > 0) {
                  <div class="text-[11px] text-[#245B46] font-semibold tabular-nums">
                    Outcome: {{ c.wasteCollectedKg }} kg waste &middot; {{ c.treesPlanted }} saplings
                  </div>
                }
                @if (c.myRegistrationStatus) {
                  <div class="text-xs text-[#147D78] font-semibold">
                    Your status: {{ c.myRegistrationStatus }} ({{ c.myAssignedTask }})
                  </div>
                }
              </div>

              <div class="pt-3 border-t border-slate-100 space-y-2">
                <div class="flex flex-wrap gap-2">
                  @if (!c.myRegistrationStatus || c.myRegistrationStatus === 'CANCELLED') {
                    <button type="button" (click)="register(c.id)" class="rounded bg-[#147D78] px-3 py-1.5 text-xs font-semibold text-white">
                      Register Slot
                    </button>
                  } @else if (c.myRegistrationStatus === 'REGISTERED') {
                    <button type="button" (click)="cancel(c.id)" class="rounded border border-red-300 px-3 py-1.5 text-xs font-semibold text-red-700">
                      Cancel Slot
                    </button>
                    <button type="button" (click)="logMyHours(c.id)" class="rounded bg-[#245B46] px-3 py-1.5 text-xs font-semibold text-white">
                      Log 3h Attendance
                    </button>
                  }
                  <button type="button" (click)="inspectCampaign(c.id)" class="rounded border border-[#D9E1E5] px-3 py-1.5 text-xs font-semibold text-[#142B3B]">
                    Follow-ups &amp; Roster
                  </button>
                </div>
              </div>
            </div>
          </div>
        }
      </div>

      <!-- Campaign Followup, Metrics, Impact Drafting & Roster Drawer -->
      @if (selectedDetail(); as sd) {
        <div class="rounded-lg border border-[#D9E1E5] bg-white p-6 space-y-6">
          <div class="flex items-center justify-between border-b border-slate-100 pb-3">
            <h2 class="font-heading text-lg font-bold text-[#142B3B]">{{ sd.campaign.title }} — Operations, Roster &amp; Impact</h2>
            <button type="button" (click)="selectedDetail.set(null)" class="text-xs font-semibold text-[#52616E] hover:underline">Close</button>
          </div>

          @if (canManageCampaign(sd.campaign)) {
            <div class="grid gap-6 lg:grid-cols-2">
              <!-- Organizer Campaign Metrics Update -->
              <div class="rounded-md border border-[#D9E1E5] bg-[#F7F7F3] p-4 space-y-3 text-xs">
                <div class="font-heading font-bold uppercase tracking-wider text-[#142B3B]">Campaign Status &amp; Recorded Metrics</div>
                <div class="grid gap-2 sm:grid-cols-3">
                  <div>
                    <label class="block font-semibold text-[#52616E] mb-1">Status</label>
                    <select [(ngModel)]="metricStatus" aria-label="Campaign status" class="w-full rounded border border-[#D9E1E5] bg-white px-2.5 py-1.5">
                      <option value="UPCOMING">UPCOMING</option>
                      <option value="ACTIVE">ACTIVE</option>
                      <option value="COMPLETED">COMPLETED</option>
                      <option value="CANCELLED">CANCELLED</option>
                    </select>
                  </div>
                  <div>
                    <label class="block font-semibold text-[#52616E] mb-1">Waste Cleared (kg)</label>
                    <input type="number" min="0" step="0.5" [(ngModel)]="metricWasteKg" aria-label="Waste collected in kg" class="w-full rounded border border-[#D9E1E5] bg-white px-2.5 py-1.5" />
                  </div>
                  <div>
                    <label class="block font-semibold text-[#52616E] mb-1">Saplings Planted</label>
                    <input type="number" min="0" [(ngModel)]="metricTreesPlanted" aria-label="Trees planted" class="w-full rounded border border-[#D9E1E5] bg-white px-2.5 py-1.5" />
                  </div>
                </div>
                <button type="button" (click)="saveCampaignMetrics(sd.campaign.id)" class="rounded bg-[#142B3B] px-3.5 py-1.5 font-semibold text-white">
                  Save Campaign Metrics
                </button>
              </div>

              <!-- Publish Impact Story (with AI Summary Draft) -->
              <div class="rounded-md border border-[#D9E1E5] bg-[#F7F7F3] p-4 space-y-3 text-xs">
                <div class="flex items-center justify-between">
                  <span class="font-heading font-bold uppercase tracking-wider text-[#142B3B]">Publish to Impact Ledger</span>
                  <button type="button" (click)="aiDraftImpact(sd)" class="font-semibold text-[#147D78] hover:underline">
                    AI Draft Summary
                  </button>
                </div>
                <input [(ngModel)]="impactTitle" aria-label="Impact story title" placeholder="Impact story headline..." class="w-full rounded border border-[#D9E1E5] bg-white px-2.5 py-1.5" />
                <textarea rows="2" [(ngModel)]="impactSummary" aria-label="Impact story summary" placeholder="Grounded summary from measured drive data..." class="w-full rounded border border-[#D9E1E5] bg-white px-2.5 py-1.5"></textarea>
                <textarea rows="2" [(ngModel)]="impactNarrative" aria-label="Impact full narrative" placeholder="Field narrative &amp; methodology..." class="w-full rounded border border-[#D9E1E5] bg-white px-2.5 py-1.5"></textarea>
                <button type="button" (click)="publishImpactStory(sd)" class="rounded bg-[#245B46] px-3.5 py-1.5 font-semibold text-white">
                  Submit Impact Story for Review
                </button>
              </div>
            </div>
          }

          <div class="grid gap-6 lg:grid-cols-2">
            <div class="space-y-3">
              <h3 class="text-xs font-bold uppercase tracking-wider text-[#52616E]">30 / 90 / 180-Day Follow-up Monitoring</h3>
              @for (f of sd.followups; track f.id) {
                <div class="rounded bg-[#F7F7F3] p-3 text-xs space-y-1">
                  <div class="flex items-center justify-between font-bold text-[#142B3B]">
                    <span>Day {{ f.milestoneDays }} Monitoring</span>
                    <cp-status-badge [value]="f.verificationType" />
                  </div>
                  <p class="text-[#52616E]">{{ f.wasteStatusNote }}</p>
                  @if (f.survivalRatePct != null) {
                    <div class="text-[#245B46] font-semibold">Survival Rate: {{ f.survivalRatePct }}%</div>
                  }
                </div>
              } @empty {
                <p class="text-xs text-[#52616E]">No follow-up inspections logged yet.</p>
              }

              @if (canRecordFollowup()) {
                <div class="pt-2 border-t border-slate-100 space-y-2">
                  <div class="grid gap-2 sm:grid-cols-2">
                    <select [(ngModel)]="followupDays" aria-label="Milestone days" class="rounded border border-[#D9E1E5] bg-white px-2.5 py-1.5 text-xs">
                      <option [ngValue]="30">30-Day Check</option>
                      <option [ngValue]="90">90-Day Check</option>
                      <option [ngValue]="180">180-Day Check</option>
                    </select>
                    <input type="number" [(ngModel)]="followupSurvival" aria-label="Survival rate percentage" placeholder="Survival % (optional)" class="rounded border border-[#D9E1E5] px-2.5 py-1.5 text-xs" />
                  </div>
                  <input [(ngModel)]="followupNote" aria-label="Follow-up monitoring note" placeholder="Site cleanliness / sapling health note..." class="w-full rounded border border-[#D9E1E5] px-2.5 py-1.5 text-xs" />
                  <button type="button" (click)="submitFollowup(sd.campaign.id)" class="rounded bg-[#245B46] px-3 py-1.5 text-xs font-semibold text-white">
                    Record Follow-up
                  </button>
                </div>
              }
            </div>

            <div class="space-y-3">
              <h3 class="text-xs font-bold uppercase tracking-wider text-[#52616E]">Registered Volunteers ({{ sd.volunteers.length }})</h3>
              <div class="divide-y divide-slate-100">
                @for (v of sd.volunteers; track v.id) {
                  <div class="py-2.5 flex flex-wrap items-center justify-between gap-2 text-xs">
                    <div>
                      <div class="font-semibold text-[#142B3B]">{{ v.volunteerName }}</div>
                      <div class="text-[#52616E]">{{ v.assignedTask }} &middot; {{ v.hoursLogged }}h</div>
                    </div>
                    <div class="flex items-center gap-1.5">
                      <cp-status-badge [value]="v.status" />
                      @if (canManageCampaign(sd.campaign) && v.status === 'REGISTERED') {
                        <button type="button" (click)="markVolunteerAttendance(sd.campaign.id, v.volunteerId, 'ATTENDED')" class="rounded bg-[#147D78] px-2 py-0.5 text-[11px] font-semibold text-white">
                          Attended
                        </button>
                        <button type="button" (click)="markVolunteerAttendance(sd.campaign.id, v.volunteerId, 'NO_SHOW')" class="rounded border border-[#D9E1E5] px-2 py-0.5 text-[11px] font-semibold text-[#52616E]">
                          No-Show
                        </button>
                      }
                    </div>
                  </div>
                } @empty {
                  <p class="text-xs text-[#52616E]">No volunteers registered yet.</p>
                }
              </div>
            </div>
          </div>
        </div>
      }
    </div>
  `,
})
export class CampaignsWorkspaceComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);

  readonly campaigns = signal<CampaignItem[]>([]);
  readonly selectedDetail = signal<any | null>(null);
  readonly notice = signal('');
  readonly errorMsg = signal('');

  followupDays = 30;
  followupSurvival: number | null = null;
  followupNote = '';

  metricStatus = 'UPCOMING';
  metricWasteKg = 0;
  metricTreesPlanted = 0;

  impactTitle = '';
  impactSummary = '';
  impactNarrative = '';

  readonly canOrganize = computed(() => this.auth.hasAnyRole(['ORGANIZATION_MEMBER', 'ADMIN']));
  readonly canRecordFollowup = computed(() => this.auth.hasAnyRole(['ORGANIZATION_MEMBER', 'VOLUNTEER', 'ADMIN']));
  readonly Math = Math;

  readonly createForm = this.fb.nonNullable.group({
    title: ['', Validators.required],
    campaignType: ['RIVER_CLEANUP', Validators.required],
    locationName: ['', Validators.required],
    eventDate: [defaultUpcomingDate(7), Validators.required],
    scheduleText: ['07:30 - 11:30 IST', Validators.required],
    volunteerLimit: [30, Validators.required],
    description: ['', Validators.required],
    equipmentRequirements: ['Reusable gloves, water bottle, sturdy shoes'],
    latitude: [18.5204],
    longitude: [73.8567],
  });

  ngOnInit(): void {
    this.load();
  }

  onCampaignPin(coords: { lat: number; lng: number }): void {
    this.createForm.patchValue({ latitude: coords.lat, longitude: coords.lng });
  }

  canManageCampaign(campaign: CampaignItem): boolean {
    const role = this.auth.role();
    if (role === 'ADMIN') return true;
    return role === 'ORGANIZATION_MEMBER' && this.auth.user()?.organizationId === campaign.organizationId;
  }

  load(): void {
    this.api.listCampaigns().subscribe({
      next: (res) => this.campaigns.set(res.campaigns),
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not load campaigns.')),
    });
  }

  aiDraft(): void {
    const v = this.createForm.getRawValue();
    if (!v.title.trim() || !v.locationName.trim()) {
      this.errorMsg.set('Enter campaign title and location before drafting with AI.');
      return;
    }
    this.errorMsg.set('');
    this.api
      .draftCampaignAi({
        title: v.title,
        campaignType: v.campaignType,
        locationName: v.locationName,
        goals: v.description || 'Community restoration',
      })
      .subscribe({
        next: (res) => {
          this.createForm.patchValue({
            description: res.description,
            equipmentRequirements: res.equipmentSuggestions,
          });
        },
        error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'AI campaign draft failed.')),
      });
  }

  createCampaign(): void {
    if (this.createForm.invalid) return;
    this.errorMsg.set('');
    this.api.createCampaign(this.createForm.getRawValue()).subscribe({
      next: () => {
        this.notice.set('Campaign created.');
        this.createForm.patchValue({ title: '', locationName: '', description: '' });
        this.load();
      },
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not create campaign.')),
    });
  }

  register(id: number): void {
    this.errorMsg.set('');
    this.api.registerCampaign(id).subscribe({
      next: (res) => {
        this.notice.set(res.message);
        this.load();
      },
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not register.')),
    });
  }

  cancel(id: number): void {
    this.errorMsg.set('');
    this.api.cancelCampaignRegistration(id).subscribe({
      next: (res) => {
        this.notice.set(res.message);
        this.load();
      },
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not cancel.')),
    });
  }

  logMyHours(id: number): void {
    this.errorMsg.set('');
    this.api
      .recordCampaignAttendance(id, {
        status: 'ATTENDED',
        hoursLogged: 3.0,
        evidenceNote: 'Completed assigned crew sector work and checked out.',
      })
      .subscribe({
        next: (res) => {
          this.notice.set(res.message);
          this.load();
        },
        error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not log hours.')),
      });
  }

  markVolunteerAttendance(campaignId: number, volunteerId: number, status: 'ATTENDED' | 'NO_SHOW'): void {
    this.errorMsg.set('');
    this.api
      .recordCampaignAttendance(campaignId, {
        volunteerId,
        status,
        hoursLogged: status === 'ATTENDED' ? 3.5 : 0,
        evidenceNote: status === 'ATTENDED' ? 'Verified by campaign organizer.' : 'Marked absent by organizer.',
      })
      .subscribe({
        next: (res) => {
          this.notice.set(res.message);
          this.inspectCampaign(campaignId);
          this.load();
        },
        error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not update volunteer attendance.')),
      });
  }

  inspectCampaign(id: number): void {
    this.errorMsg.set('');
    this.api.getCampaignDetail(id).subscribe({
      next: (res) => {
        this.selectedDetail.set(res);
        this.metricStatus = res.campaign.status;
        this.metricWasteKg = res.campaign.wasteCollectedKg ?? 0;
        this.metricTreesPlanted = res.campaign.treesPlanted ?? 0;
        this.impactTitle = `${res.campaign.title} — Field Impact Report`;
      },
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not load campaign detail.')),
    });
  }

  saveCampaignMetrics(campaignId: number): void {
    this.errorMsg.set('');
    this.api
      .updateCampaignMetrics(campaignId, {
        status: this.metricStatus,
        wasteCollectedKg: Number(this.metricWasteKg) || 0,
        treesPlanted: Number(this.metricTreesPlanted) || 0,
      })
      .subscribe({
        next: (res) => {
          this.notice.set(res.message);
          this.load();
          this.inspectCampaign(campaignId);
        },
        error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not update campaign metrics.')),
      });
  }

  aiDraftImpact(sd: any): void {
    const latestFollowup = sd.followups?.[sd.followups.length - 1];
    const attendedCount = (sd.volunteers || []).filter((v: any) => v.status === 'ATTENDED').length;
    this.errorMsg.set('');
    this.api
      .draftImpactAi({
        campaignTitle: sd.campaign.title,
        volunteersCount: attendedCount || sd.volunteers?.length || 0,
        wasteCollectedKg: Number(this.metricWasteKg) || 0,
        treesPlanted: Number(this.metricTreesPlanted) || 0,
        survivalPct: latestFollowup?.survivalRatePct ?? null,
        evidenceNotes: latestFollowup?.wasteStatusNote || sd.campaign.description,
      })
      .subscribe({
        next: (res) => {
          this.impactSummary = res.summary;
          if (!this.impactNarrative.trim()) {
            this.impactNarrative = `${res.summary} (${res.verificationNote})`;
          }
          this.notice.set(`AI Impact Draft generated (${res.source}). Review before submitting.`);
        },
        error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not draft impact summary.')),
      });
  }

  publishImpactStory(sd: any): void {
    if (!this.impactTitle.trim() || !this.impactSummary.trim() || !this.impactNarrative.trim()) {
      this.errorMsg.set('Title, summary, and narrative are required to submit an Impact Story.');
      return;
    }
    const latestFollowup = sd.followups?.[sd.followups.length - 1];
    const attendedCount = (sd.volunteers || []).filter((v: any) => v.status === 'ATTENDED').length;
    this.errorMsg.set('');
    this.api
      .createImpactStory({
        title: this.impactTitle.trim(),
        category: sd.campaign.campaignType.replaceAll('_', ' '),
        summary: this.impactSummary.trim(),
        fullNarrative: this.impactNarrative.trim(),
        locationLabel: sd.campaign.locationName,
        latitude: sd.campaign.latitude,
        longitude: sd.campaign.longitude,
        timelineLabel: sd.campaign.eventDate,
        volunteersCount: attendedCount || sd.volunteers?.length || 0,
        wasteCollectedKg: Number(this.metricWasteKg) || 0,
        treesPlanted: Number(this.metricTreesPlanted) || 0,
        treeSurvivalPct: latestFollowup?.survivalRatePct ?? null,
        dataClassification: 'SELF_REPORTED',
        campaignId: sd.campaign.id,
      })
      .subscribe({
        next: (res) => {
          this.notice.set(`Impact story submitted (status: ${res.moderationStatus}).`);
          this.impactSummary = '';
          this.impactNarrative = '';
        },
        error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not submit impact story.')),
      });
  }

  submitFollowup(campaignId: number): void {
    if (!this.followupNote.trim()) {
      this.errorMsg.set('Enter a monitoring status note.');
      return;
    }
    this.errorMsg.set('');
    this.api
      .recordCampaignFollowup(campaignId, {
        milestoneDays: this.followupDays,
        survivalRatePct: this.followupSurvival,
        wasteStatusNote: this.followupNote,
      })
      .subscribe({
        next: (res) => {
          this.notice.set(res.message);
          this.followupNote = '';
          this.inspectCampaign(campaignId);
        },
        error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Follow-up rejected.')),
      });
  }
}
