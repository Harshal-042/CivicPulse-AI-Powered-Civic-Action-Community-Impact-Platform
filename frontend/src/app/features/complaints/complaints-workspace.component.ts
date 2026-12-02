import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../core/services/api.service';
import { AuthService } from '../../core/auth/auth.service';
import { ToastService } from '../../core/services/toast.service';
import { extractApiErrorMessage } from '../../core/interceptors/auth.interceptor';
import { openProtectedUpload } from '../../core/utils/download.util';
import {
  AssignmentHistoryEntry,
  AttachmentRecord,
  ComplaintItem,
  ComplaintStatus,
  Department,
  FeedbackRecord,
  Jurisdiction,
  RoutingHistoryEntry,
  StatusHistoryEntry,
  UploadedFileResponse,
} from '../../core/models/civic.models';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';

const ALLOWED_TRANSITIONS: Record<ComplaintStatus, ComplaintStatus[]> = {
  SUBMITTED: ['UNDER_REVIEW', 'ACKNOWLEDGED', 'ASSIGNED', 'REJECTED'],
  UNDER_REVIEW: ['ACKNOWLEDGED', 'ASSIGNED', 'REJECTED'],
  ACKNOWLEDGED: ['ASSIGNED', 'IN_PROGRESS', 'ON_HOLD', 'REJECTED'],
  ASSIGNED: ['IN_PROGRESS', 'ON_HOLD', 'RESOLVED', 'REJECTED'],
  IN_PROGRESS: ['ON_HOLD', 'RESOLVED', 'REJECTED'],
  ON_HOLD: ['IN_PROGRESS', 'ASSIGNED', 'RESOLVED', 'REJECTED'],
  RESOLVED: ['CLOSED', 'IN_PROGRESS', 'REOPENED'],
  CLOSED: ['REOPENED'],
  REJECTED: ['REOPENED'],
  REOPENED: ['UNDER_REVIEW', 'ACKNOWLEDGED', 'ASSIGNED', 'IN_PROGRESS'],
};

@Component({
  selector: 'cp-complaints-workspace',
  standalone: true,
  imports: [FormsModule, DatePipe, StatusBadgeComponent],
  template: `
    <div class="space-y-6">
      <div class="flex flex-col sm:flex-row sm:items-end sm:justify-between gap-3 border-b border-[#D9E1E5] pb-4">
        <div>
          <span class="text-xs font-bold uppercase tracking-wider text-[#147D78]">Maharashtra Municipal Dispatch</span>
          <h1 class="mt-1 font-heading text-2xl sm:text-3xl font-bold text-[#142B3B]">Complaints &amp; Triage Workspace</h1>
          <p class="mt-1 text-sm text-[#52616E]">
            Role-scoped civic issue management with SLA overdue flagging, routing logs, and verified two-stage closure.
          </p>
        </div>
      </div>

      <!-- Filters -->
      <div class="rounded-lg border border-[#D9E1E5] bg-white p-4 grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
        <input
          [(ngModel)]="search"
          (ngModelChange)="load()"
          aria-label="Search complaints"
          placeholder="Search ID, road, or title..."
          class="rounded-md border border-[#D9E1E5] px-3 py-2 text-sm"
        />
        <select
          [(ngModel)]="statusFilter"
          (ngModelChange)="load()"
          aria-label="Filter by status"
          class="rounded-md border border-[#D9E1E5] bg-white px-3 py-2 text-sm"
        >
          <option value="ALL">All Statuses</option>
          <option value="SUBMITTED">Submitted</option>
          <option value="UNDER_REVIEW">Under Review (Triage)</option>
          <option value="ACKNOWLEDGED">Acknowledged</option>
          <option value="ASSIGNED">Assigned</option>
          <option value="IN_PROGRESS">In Progress</option>
          <option value="ON_HOLD">On Hold</option>
          <option value="RESOLVED">Resolved</option>
          <option value="CLOSED">Closed</option>
          <option value="REOPENED">Reopened</option>
        </select>
        <select
          [(ngModel)]="wardFilter"
          (ngModelChange)="load()"
          aria-label="Filter by city or ward"
          class="rounded-md border border-[#D9E1E5] bg-white px-3 py-2 text-sm"
        >
          <option value="ALL">All Cities &amp; Wards</option>
          @for (j of jurisdictions(); track j.id) {
            <option [value]="j.code">{{ j.code }} &middot; {{ j.name }}</option>
          }
        </select>
        <label class="flex items-center gap-2 text-xs font-semibold text-[#142B3B] px-2">
          <input type="checkbox" [(ngModel)]="overdueOnly" (ngModelChange)="load()" />
          <span>Overdue Only</span>
        </label>
        <label class="flex items-center gap-2 text-xs font-semibold text-[#142B3B] px-2">
          <input type="checkbox" [(ngModel)]="triageOnly" (ngModelChange)="load()" />
          <span>Manual Triage Only</span>
        </label>
      </div>

      @if (feedbackMsg()) {
        <div class="rounded-md border border-[#147D78]/30 bg-[#147D78]/10 p-3 text-xs font-medium text-[#0F6460]">{{ feedbackMsg() }}</div>
      }
      @if (errorMsg()) {
        <div class="rounded-md border border-red-300 bg-red-50 p-3 text-xs text-red-800">{{ errorMsg() }}</div>
      }

      <div class="grid gap-6 lg:grid-cols-12">
        <!-- List -->
        <div class="lg:col-span-5 space-y-2.5">
          @if (loading()) {
            @for (item of [1, 2, 3]; track item) {
              <div class="h-24 animate-pulse rounded-lg border border-[#D9E1E5] bg-white"></div>
            }
          } @else {
            @for (c of complaints(); track c.id) {
              <button
                type="button"
                (click)="selectComplaint(c.id)"
                [class.border-[#147D78]]="detail()?.complaint?.id === c.id"
                [class.bg-[#F7F7F3]]="detail()?.complaint?.id === c.id"
                [class.border-[#D9E1E5]]="detail()?.complaint?.id !== c.id"
                class="w-full text-left rounded-lg border bg-white p-4 hover:border-[#147D78] transition-colors"
              >
                <div class="flex items-center justify-between gap-2">
                  <span class="font-mono text-xs font-bold text-[#142B3B]">{{ c.trackingId }}</span>
                  <div class="flex items-center gap-1.5">
                    @if (c.isOverdue) { <cp-status-badge value="OVERDUE" /> }
                    <cp-status-badge [value]="c.status" />
                  </div>
                </div>
                <div class="mt-1 font-heading text-sm font-bold text-[#142B3B]">{{ c.title }}</div>
                <div class="mt-1 text-xs text-[#52616E]">
                  {{ c.departmentName || 'Triage Queue' }} &middot; {{ c.officerName || 'Unassigned' }}
                </div>
              </button>
            } @empty {
              <div class="rounded-lg border border-[#D9E1E5] bg-white p-8 text-center space-y-3">
                <p class="text-xs text-[#52616E]">No complaints found matching your filters.</p>
                <button type="button" (click)="resetFilters()" class="rounded border border-[#D9E1E5] px-3 py-1.5 text-xs font-semibold text-[#147D78] hover:bg-[#F7F7F3]">
                  Reset Filters
                </button>
              </div>
            }
          }
        </div>

        <!-- Detail & Actions -->
        <div class="lg:col-span-7">
          @if (detail(); as d) {
            <div class="rounded-lg border border-[#D9E1E5] bg-white p-6 space-y-5">
              <div class="flex flex-wrap items-start justify-between gap-3 border-b border-slate-100 pb-4">
                <div>
                  <div class="flex flex-wrap items-center gap-2">
                    <span class="font-mono text-xs font-bold text-[#147D78]">{{ d.complaint.trackingId }}</span>
                    <cp-status-badge [value]="d.complaint.priority" />
                    @if (d.complaint.isOverdue) { <cp-status-badge value="OVERDUE" /> }
                  </div>
                  <h2 class="mt-1 font-heading text-xl font-bold text-[#142B3B]">{{ d.complaint.title }}</h2>
                  <p class="mt-1 text-xs text-[#52616E]">{{ d.complaint.addressText }} &middot; {{ d.complaint.wardName || 'Outside Wards' }}</p>
                  @if (d.complaint.slaDeadline) {
                    <p class="mt-1 text-[11px] font-mono text-[#52616E]">
                      SLA Target: <strong [class.text-red-700]="d.complaint.isOverdue">{{ d.complaint.slaDeadline | date: 'medium' }}</strong>
                    </p>
                  }
                </div>
                <cp-status-badge [value]="d.complaint.status" />
              </div>

              <p class="text-sm text-[#334155] leading-relaxed">{{ d.complaint.description }}</p>

              @if (d.complaint.aiSummary) {
                <div class="rounded-md bg-[#F7F7F3] border border-[#D9E1E5] p-3 text-xs text-[#52616E]">
                  <strong class="text-[#142B3B]">AI Triage Summary:</strong> {{ d.complaint.aiSummary }} ({{ d.complaint.aiSuggestedCategory }} / {{ d.complaint.aiSuggestedPriority }})
                </div>
              }

              @if (d.complaint.resolutionNotes) {
                <div class="rounded-md border border-[#147D78]/30 bg-[#147D78]/5 p-3 text-xs text-[#142B3B]">
                  <strong>Resolution Notes:</strong> {{ d.complaint.resolutionNotes }}
                </div>
              }

              @if (d.attachments.length > 0) {
                <div class="space-y-2">
                  <div class="text-xs font-bold uppercase tracking-wider text-[#52616E]">Uploaded Evidence ({{ d.attachments.length }})</div>
                  <div class="flex flex-wrap gap-2">
                    @for (att of d.attachments; track att.id) {
                      <button
                        type="button"
                        (click)="viewAttachment(att.fileName)"
                        class="inline-flex items-center gap-2 rounded border border-[#D9E1E5] bg-[#F7F7F3] px-3 py-1.5 text-xs font-medium text-[#142B3B] hover:border-[#147D78]"
                      >
                        <span class="font-mono">{{ att.originalName }}</span>
                        <span class="text-[10px] uppercase text-[#147D78]">{{ att.attachmentType.replaceAll('_', ' ') }}</span>
                      </button>
                    }
                  </div>
                </div>
              }

              <!-- Supervisor / Admin: Officer Assignment & Department Reassignment -->
              @if (isSupervisorOrAdmin()) {
                <div class="rounded-md border border-[#D9E1E5] bg-[#F7F7F3] p-4 space-y-4">
                  <div class="font-heading text-xs font-bold uppercase tracking-wider text-[#142B3B]">Supervisor Dispatch &amp; Triage</div>
                  <div class="grid gap-3 sm:grid-cols-2">
                    <div class="space-y-2">
                      <label class="block text-xs font-semibold text-[#52616E]">Assign Field Officer</label>
                      <select [(ngModel)]="assignOfficerId" aria-label="Select field officer" class="w-full rounded border border-[#D9E1E5] bg-white px-2.5 py-1.5 text-xs">
                        @for (o of officers(); track o.id) {
                          <option [ngValue]="o.id">{{ o.fullName }} ({{ o.activeCases }} active)</option>
                        }
                      </select>
                      <button type="button" (click)="assignSelectedOfficer()" class="rounded bg-[#142B3B] px-3 py-1.5 text-xs font-semibold text-white">
                        Assign Officer
                      </button>
                    </div>
                    <div class="space-y-2">
                      <label class="block text-xs font-semibold text-[#52616E]">Route / Reassign Department</label>
                      <select [(ngModel)]="reassignDeptId" aria-label="Select target department" class="w-full rounded border border-[#D9E1E5] bg-white px-2.5 py-1.5 text-xs">
                        @for (dept of departments(); track dept.id) {
                          <option [ngValue]="dept.id">{{ dept.name }}</option>
                        }
                      </select>
                      <button type="button" (click)="reassignSelectedDept()" class="rounded border border-[#142B3B] bg-white px-3 py-1.5 text-xs font-semibold text-[#142B3B]">
                        Route to Department
                      </button>
                    </div>
                  </div>
                </div>
              }

              <!-- Officer / Supervisor / Admin: Status Transitions -->
              @if (isStaff() && availableNextStatuses().length > 0) {
                <div class="rounded-md border border-[#D9E1E5] p-4 space-y-3">
                  <div class="flex flex-wrap items-center justify-between gap-2">
                    <span class="font-heading text-xs font-bold uppercase tracking-wider text-[#142B3B]">Update Status &amp; Resolution Evidence</span>
                    <button type="button" (click)="loadSimilarCases(d.complaint.id)" class="text-xs font-semibold text-[#147D78] hover:underline">
                      Find Similar Resolved Cases
                    </button>
                  </div>
                  <div class="grid gap-3 sm:grid-cols-2">
                    <select [(ngModel)]="nextStatus" aria-label="Next complaint status" class="rounded border border-[#D9E1E5] bg-white px-3 py-1.5 text-xs">
                      @for (st of availableNextStatuses(); track st) {
                        <option [value]="st">{{ st === 'CLOSED' ? 'CLOSED (Supervisor Sign-off)' : st }}</option>
                      }
                    </select>
                    <input type="file" accept=".jpg,.jpeg,.png,.webp,.pdf" (change)="onEvidenceSelected($event)" aria-label="Upload resolution evidence" class="text-xs" />
                  </div>
                  <input [(ngModel)]="statusNote" placeholder="Field inspection or resolution note (e.g., crew repair est. ₹18,500)..." class="w-full rounded border border-[#D9E1E5] px-3 py-1.5 text-xs" />
                  <div class="flex flex-wrap gap-2">
                    <button type="button" (click)="updateStatus()" class="rounded bg-[#147D78] px-4 py-1.5 text-xs font-semibold text-white">
                      Save Status Update
                    </button>
                    <button type="button" (click)="flagRoutingIssue()" class="rounded border border-amber-400 bg-amber-50 px-3 py-1.5 text-xs font-semibold text-amber-900">
                      Flag Wrong Department
                    </button>
                  </div>

                  @if (similarCases().length > 0) {
                    <div class="pt-2 border-t border-slate-100 space-y-1.5 text-xs">
                      <div class="font-bold text-[#142B3B]">Historical Precedents</div>
                      @for (sc of similarCases(); track sc.trackingId) {
                        <div class="rounded bg-[#F7F7F3] p-2">
                          <span class="font-mono font-bold">{{ sc.trackingId }}</span> &middot; {{ sc.title }}
                          <div class="text-[#52616E]">{{ sc.resolutionNotes }}</div>
                        </div>
                      }
                    </div>
                  }
                </div>
              }

              <!-- Citizen Reopen & Feedback -->
              @if (canCitizenFeedbackOrReopen()) {
                <div class="rounded-md border border-[#D9E1E5] bg-[#F7F7F3] p-4 space-y-3">
                  <div class="font-heading text-xs font-bold uppercase tracking-wider text-[#142B3B]">Citizen Verification</div>
                  <div class="flex flex-wrap items-center gap-2">
                    <input [(ngModel)]="reopenReason" placeholder="Reason if issue persists..." class="flex-1 min-w-[180px] rounded border border-[#D9E1E5] bg-white px-3 py-1.5 text-xs" />
                    <button type="button" (click)="reopenTicket()" class="rounded border border-red-300 bg-white px-3 py-1.5 text-xs font-semibold text-red-700">
                      Reopen Issue
                    </button>
                  </div>
                  @if (!d.feedback) {
                    <div class="flex flex-wrap items-center gap-2 pt-2 border-t border-slate-200">
                      <select [(ngModel)]="rating" aria-label="Satisfaction rating" class="rounded border border-[#D9E1E5] bg-white px-2.5 py-1.5 text-xs">
                        <option [ngValue]="5">5 / 5 Stars</option>
                        <option [ngValue]="4">4 / 5 Stars</option>
                        <option [ngValue]="3">3 / 5 Stars</option>
                        <option [ngValue]="2">2 / 5 Stars</option>
                        <option [ngValue]="1">1 / 5 Stars</option>
                      </select>
                      <input [(ngModel)]="ratingComment" placeholder="Feedback on resolution quality..." class="flex-1 min-w-[180px] rounded border border-[#D9E1E5] bg-white px-3 py-1.5 text-xs" />
                      <button type="button" (click)="sendFeedback()" class="rounded bg-[#147D78] px-3 py-1.5 text-xs font-semibold text-white">Submit Rating</button>
                    </div>
                  } @else {
                    <div class="text-xs text-[#0F6460] font-semibold">Submitted Rating: {{ d.feedback.rating }}/5 — {{ d.feedback.comment }}</div>
                  }
                </div>
              }

              <!-- Routing, Assignment & Status History -->
              <div class="grid gap-4 sm:grid-cols-2 pt-2">
                <div>
                  <h3 class="font-heading text-xs font-bold uppercase tracking-wider text-[#52616E] mb-2">Status Timeline</h3>
                  <ol class="space-y-2.5">
                    @for (h of d.statusHistory; track h.id) {
                      <li class="flex gap-2.5 text-xs">
                        <span class="mt-1.5 h-2 w-2 rounded-full bg-[#147D78] shrink-0"></span>
                        <div>
                          <div class="font-bold text-[#142B3B]">{{ h.toStatus.replaceAll('_', ' ') }}</div>
                          <div class="text-[#52616E]">{{ h.note }}</div>
                          <div class="text-[10px] text-slate-400">{{ h.changedByName }} &middot; {{ h.createdAt | date: 'short' }}</div>
                        </div>
                      </li>
                    }
                  </ol>
                </div>
                <div class="space-y-4">
                  <div>
                    <h3 class="font-heading text-xs font-bold uppercase tracking-wider text-[#52616E] mb-2">Routing Log</h3>
                    <div class="space-y-2">
                      @for (rh of d.routingHistory; track rh.id) {
                        <div class="rounded bg-[#F7F7F3] p-2 text-xs">
                          <div class="font-mono font-bold text-[#142B3B]">{{ rh.decisionType }}</div>
                          <div class="text-[#52616E]">{{ rh.rationale }}</div>
                        </div>
                      } @empty {
                        <p class="text-xs text-[#52616E]">No routing entries yet.</p>
                      }
                    </div>
                  </div>
                  @if (d.assignmentHistory.length > 0) {
                    <div>
                      <h3 class="font-heading text-xs font-bold uppercase tracking-wider text-[#52616E] mb-2">Officer Assignment History</h3>
                      <div class="space-y-2">
                        @for (ah of d.assignmentHistory; track ah.id) {
                          <div class="rounded bg-[#F7F7F3] p-2 text-xs">
                            <div class="font-semibold text-[#142B3B]">{{ ah.officerName }} <span class="text-[#52616E] font-normal">by {{ ah.assignedByName }}</span></div>
                            <div class="text-[#52616E]">{{ ah.note }}</div>
                          </div>
                        }
                      </div>
                    </div>
                  }
                </div>
              </div>
            </div>
          } @else {
            <div class="rounded-lg border border-[#D9E1E5] bg-white p-10 text-center text-sm text-[#52616E]">
              Select a complaint from the queue to inspect routing rationale, history, and staff actions.
            </div>
          }
        </div>
      </div>
    </div>
  `,
})
export class ComplaintsWorkspaceComponent implements OnInit {
  private readonly api = inject(ApiService);
  readonly auth = inject(AuthService);
  private readonly toast = inject(ToastService);

  readonly complaints = signal<ComplaintItem[]>([]);
  readonly jurisdictions = signal<Jurisdiction[]>([]);
  readonly departments = signal<Department[]>([]);
  readonly officers = signal<any[]>([]);
  readonly similarCases = signal<any[]>([]);
  readonly detail = signal<{
    complaint: ComplaintItem;
    statusHistory: StatusHistoryEntry[];
    assignmentHistory: AssignmentHistoryEntry[];
    routingHistory: RoutingHistoryEntry[];
    attachments: AttachmentRecord[];
    feedback: FeedbackRecord | null;
  } | null>(null);

  search = '';
  statusFilter = 'ALL';
  wardFilter = 'ALL';
  overdueOnly = false;
  triageOnly = false;

  assignOfficerId = 0;
  reassignDeptId = 1;
  nextStatus: ComplaintStatus = 'IN_PROGRESS';
  statusNote = '';
  evidenceFile: UploadedFileResponse | null = null;
  reopenReason = '';
  rating = 5;
  ratingComment = '';

  readonly loading = signal(true);
  readonly feedbackMsg = signal('');
  readonly errorMsg = signal('');

  readonly isStaff = computed(() => this.auth.hasAnyRole(['DEPARTMENT_OFFICER', 'SUPERVISOR', 'ADMIN']));
  readonly isSupervisorOrAdmin = computed(() => this.auth.hasAnyRole(['SUPERVISOR', 'ADMIN']));
  readonly availableNextStatuses = computed<ComplaintStatus[]>(() => {
    const current = this.detail()?.complaint.status;
    if (!current) return [];
    const candidates = ALLOWED_TRANSITIONS[current] ?? [];
    return this.isSupervisorOrAdmin()
      ? candidates
      : candidates.filter((s) => s !== 'CLOSED');
  });
  readonly canCitizenFeedbackOrReopen = computed(() => {
    const c = this.detail()?.complaint;
    if (!c) return false;
    return (
      c.citizenId === this.auth.user()?.id &&
      ['RESOLVED', 'CLOSED', 'REJECTED'].includes(c.status)
    );
  });

  ngOnInit(): void {
    this.api.getJurisdictions().subscribe({ next: (res) => this.jurisdictions.set(res.jurisdictions), error: () => {} });
    this.api.getDepartments().subscribe({ next: (res) => this.departments.set(res.departments), error: () => {} });
    if (this.isStaff()) {
      this.api.getOfficers().subscribe({
        next: (res) => {
          this.officers.set(res.officers);
          if (res.officers.length > 0) this.assignOfficerId = res.officers[0].id;
        },
        error: () => {},
      });
    }
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api
      .listComplaints({
        status: this.statusFilter,
        ward: this.wardFilter,
        search: this.search,
        overdue: this.overdueOnly,
        triageOnly: this.triageOnly,
      })
      .subscribe({
        next: (res) => {
          this.loading.set(false);
          this.complaints.set(res.complaints);
          if (!this.detail() && res.complaints.length > 0) {
            this.selectComplaint(res.complaints[0].id);
          }
        },
        error: (err) => {
          this.loading.set(false);
          this.errorMsg.set(extractApiErrorMessage(err, 'Could not load complaints.'));
        },
      });
  }

  resetFilters(): void {
    this.search = '';
    this.statusFilter = 'ALL';
    this.wardFilter = 'ALL';
    this.overdueOnly = false;
    this.triageOnly = false;
    this.load();
  }

  selectComplaint(id: number): void {
    this.similarCases.set([]);
    this.errorMsg.set('');
    this.api.getComplaintDetail(id).subscribe({
      next: (res) => {
        this.detail.set(res);
        const valid = this.availableNextStatuses();
        if (valid.length > 0) {
          this.nextStatus = valid[0];
        }
      },
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not load complaint detail.')),
    });
  }

  viewAttachment(fileName: string): void {
    openProtectedUpload(this.api, fileName, (msg) => this.errorMsg.set(msg));
  }

  assignSelectedOfficer(): void {
    const id = this.detail()?.complaint.id;
    if (!id || !this.assignOfficerId) return;
    this.api.assignOfficer(id, this.assignOfficerId, 'Assigned via Supervisor Workspace').subscribe({
      next: (res) => {
        this.feedbackMsg.set(res.message);
        this.load();
        this.selectComplaint(id);
      },
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Assignment failed.')),
    });
  }

  reassignSelectedDept(): void {
    const id = this.detail()?.complaint.id;
    if (!id || !this.reassignDeptId) return;
    this.api.reassignDepartment(id, this.reassignDeptId, 'Supervisor triage dispatch').subscribe({
      next: (res) => {
        this.feedbackMsg.set(res.message);
        this.load();
        this.selectComplaint(id);
      },
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Reassignment failed.')),
    });
  }

  onEvidenceSelected(event: Event): void {
    const file = (event.target as HTMLInputElement).files?.[0];
    if (!file) return;
    this.api.uploadFile(file).subscribe({
      next: (res) => (this.evidenceFile = res),
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Evidence upload failed.')),
    });
  }

  updateStatus(): void {
    const id = this.detail()?.complaint.id;
    if (!id) return;
    this.errorMsg.set('');
    this.api
      .updateComplaintStatus(id, {
        status: this.nextStatus,
        note: this.statusNote || `Updated to ${this.nextStatus}`,
        resolutionNotes: this.nextStatus === 'RESOLVED' || this.nextStatus === 'CLOSED' ? this.statusNote : undefined,
        evidenceFile: this.evidenceFile
          ? {
              fileName: this.evidenceFile.fileName,
              originalName: this.evidenceFile.originalName,
              mimeType: this.evidenceFile.mimeType,
              sizeBytes: this.evidenceFile.sizeBytes,
            }
          : null,
      })
      .subscribe({
        next: () => {
          const msg = `Complaint transitioned to ${this.nextStatus}.`;
          this.feedbackMsg.set(msg);
          this.toast.showSuccess(msg);
          this.statusNote = '';
          this.evidenceFile = null;
          this.load();
          this.selectComplaint(id);
        },
        error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Status transition blocked.')),
      });
  }

  flagRoutingIssue(): void {
    const id = this.detail()?.complaint.id;
    if (!id) return;
    this.api.flagRouting(id, 'Flagged by officer for supervisor triage review.').subscribe({
      next: (res) => {
        this.feedbackMsg.set(res.message);
        this.load();
        this.selectComplaint(id);
      },
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not flag routing.')),
    });
  }

  loadSimilarCases(id: number): void {
    this.api.getSimilarCases(id).subscribe({
      next: (res) => this.similarCases.set(res.similarCases),
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not load similar cases.')),
    });
  }

  reopenTicket(): void {
    const id = this.detail()?.complaint.id;
    if (!id) return;
    this.api.reopenComplaint(id, this.reopenReason || 'Issue remains unresolved.').subscribe({
      next: (res) => {
        this.feedbackMsg.set(res.message);
        this.load();
        this.selectComplaint(id);
      },
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not reopen ticket.')),
    });
  }

  sendFeedback(): void {
    const id = this.detail()?.complaint.id;
    if (!id) return;
    this.api.submitFeedback(id, this.rating, this.ratingComment).subscribe({
      next: (res) => {
        this.feedbackMsg.set(res.message);
        this.selectComplaint(id);
      },
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not submit rating.')),
    });
  }
}
