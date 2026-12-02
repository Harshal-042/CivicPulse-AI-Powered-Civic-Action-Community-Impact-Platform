import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../core/services/api.service';
import { AuthService } from '../../core/auth/auth.service';
import { ToastService } from '../../core/services/toast.service';
import { extractApiErrorMessage } from '../../core/interceptors/auth.interceptor';
import { openProtectedUpload } from '../../core/utils/download.util';
import {
  AiStatus,
  ComplaintCategory,
  ContactInquiryItem,
  Department,
  ImpactStoryItem,
  Jurisdiction,
  OrganizationItem,
} from '../../core/models/civic.models';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';

type AdminTab = 'orgs' | 'routing' | 'sla' | 'departments' | 'users' | 'impact' | 'inquiries' | 'audit';

@Component({
  selector: 'cp-admin-governance',
  standalone: true,
  imports: [FormsModule, DatePipe, StatusBadgeComponent],
  template: `
    <div class="space-y-6">
      <div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
        <div>
          <h1 class="font-heading text-2xl sm:text-3xl font-bold text-[#142B3B]">Governance, Analytics &amp; SLA Administration</h1>
          <p class="mt-1 text-sm text-[#52616E]">
            Live PostgreSQL department metrics, hybrid routing rule editor, SLA policy controls, organization verification, and audit logs.
          </p>
        </div>
        @if (isAdmin()) {
          <div class="flex flex-wrap gap-2">
            <button type="button" (click)="runSlaSweep()" class="rounded-md bg-[#142B3B] px-3.5 py-2 text-xs font-semibold text-white">
              Run Manual SLA Sweep
            </button>
            <button type="button" (click)="toggleAi()" class="rounded-md border border-[#147D78] px-3.5 py-2 text-xs font-semibold text-[#147D78]">
              AI Triage: {{ aiStatus()?.enabled ? 'ENABLED' : 'DISABLED' }}
            </button>
          </div>
        }
      </div>

      @if (notice()) {
        <div class="rounded-md border border-[#147D78]/30 bg-[#147D78]/10 p-3 text-xs text-[#0F6460]">{{ notice() }}</div>
      }
      @if (errorMsg()) {
        <div class="rounded-md border border-red-300 bg-red-50 p-3 text-xs text-red-800">{{ errorMsg() }}</div>
      }

      <!-- Analytics Totals -->
      @if (analytics(); as an) {
        <div class="grid gap-4 grid-cols-2 lg:grid-cols-5">
          <div class="rounded-lg border border-[#D9E1E5] bg-white p-4">
            <div class="text-xs font-semibold text-[#52616E]">Complaints</div>
            <div class="mt-1 text-2xl font-heading font-bold text-[#142B3B] tabular-nums">{{ an.totals.complaints }}</div>
          </div>
          <div class="rounded-lg border border-[#D9E1E5] bg-white p-4">
            <div class="text-xs font-semibold text-[#52616E]">Overdue SLA</div>
            <div class="mt-1 text-2xl font-heading font-bold text-red-700 tabular-nums">{{ an.totals.overdue }}</div>
          </div>
          <div class="rounded-lg border border-[#D9E1E5] bg-white p-4">
            <div class="text-xs font-semibold text-[#52616E]">Triage Queue</div>
            <div class="mt-1 text-2xl font-heading font-bold text-amber-700 tabular-nums">{{ an.totals.triageQueue }}</div>
          </div>
          @if (isAdmin()) {
            <div class="rounded-lg border border-[#D9E1E5] bg-white p-4">
              <div class="text-xs font-semibold text-[#52616E]">Pending Orgs</div>
              <div class="mt-1 text-2xl font-heading font-bold text-[#147D78] tabular-nums">{{ an.totals.pendingOrgs }}</div>
            </div>
            <div class="rounded-lg border border-[#D9E1E5] bg-white p-4">
              <div class="text-xs font-semibold text-[#52616E]">Users</div>
              <div class="mt-1 text-2xl font-heading font-bold text-[#142B3B] tabular-nums">{{ an.totals.users }}</div>
            </div>
          } @else {
            <div class="rounded-lg border border-[#D9E1E5] bg-white p-4">
              <div class="text-xs font-semibold text-[#52616E]">Resolved / Closed</div>
              <div class="mt-1 text-2xl font-heading font-bold text-[#147D78] tabular-nums">{{ an.totals.resolved ?? 0 }}</div>
            </div>
          }
        </div>

        <div class="rounded-lg border border-[#D9E1E5] bg-white p-5">
          <div class="flex items-center justify-between mb-3">
            <h2 class="font-heading text-base font-bold text-[#142B3B]">Department Performance Breakdown</h2>
            <span class="text-xs text-[#52616E]">Live SLA &amp; resolution rate</span>
          </div>
          <div class="overflow-x-auto">
            <table class="w-full text-left text-xs">
              <thead class="border-b border-[#D9E1E5] text-[#52616E] uppercase">
                <tr>
                  <th class="py-2 pr-4">Department</th>
                  <th class="py-2 px-4 text-right">Total</th>
                  <th class="py-2 px-4 text-right">Resolved / Closed</th>
                  <th class="py-2 px-4 text-right">Overdue</th>
                  <th class="py-2 pl-4 w-44">Completion</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-slate-100">
                @for (d of an.byDepartment; track d.id) {
                  <tr>
                    <td class="py-2.5 pr-4 font-semibold text-[#142B3B]">{{ d.name }}</td>
                    <td class="py-2.5 px-4 text-right font-mono tabular-nums">{{ d.total }}</td>
                    <td class="py-2.5 px-4 text-right font-mono tabular-nums text-[#147D78] font-semibold">{{ d.resolved }}</td>
                    <td class="py-2.5 px-4 text-right font-mono tabular-nums text-red-700 font-semibold">{{ d.overdue }}</td>
                    <td class="py-2.5 pl-4">
                      <div class="flex items-center gap-2">
                        <div class="h-1.5 flex-1 rounded-full bg-[#EBF0F2] overflow-hidden">
                          <div class="h-full rounded-full bg-[#147D78]" [style.width.%]="deptRate(d.resolved, d.total)"></div>
                        </div>
                        <span class="font-mono text-[11px] tabular-nums text-[#52616E] w-9 text-right">{{ deptRate(d.resolved, d.total) }}%</span>
                      </div>
                    </td>
                  </tr>
                } @empty {
                  <tr>
                    <td colspan="5" class="py-6 text-center text-[#52616E]">No department performance metrics available yet.</td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        </div>
      }

      @if (isAdmin()) {
        <!-- Section Tabs -->
        <div class="flex flex-wrap gap-2 border-b border-[#D9E1E5] pb-2">
          @for (t of tabs; track t.id) {
            <button
              type="button"
              (click)="activeTab.set(t.id)"
              [class.bg-[#142B3B]]="activeTab() === t.id"
              [class.text-white]="activeTab() === t.id"
              class="rounded-md px-3.5 py-1.5 text-xs font-semibold border border-[#D9E1E5] bg-white text-[#142B3B]"
            >
              {{ t.label }}
            </button>
          }
        </div>

        @if (activeTab() === 'orgs') {
          <div class="rounded-lg border border-[#D9E1E5] bg-white p-5 space-y-3">
            <h2 class="font-heading text-base font-bold text-[#142B3B]">Organization Verification Queue</h2>
            @for (o of organizations(); track o.id) {
              <div class="rounded border border-[#D9E1E5] p-4 space-y-3 text-xs">
                <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                  <div>
                    <div class="font-bold text-[#142B3B]">{{ o.name }} <span class="font-mono text-[#52616E]">({{ o.registrationNumber }})</span></div>
                    <div class="text-[#52616E]">{{ o.orgType }} &middot; {{ o.contactEmail }} &middot; Zones: {{ o.serviceZones || 'Unspecified' }}</div>
                  </div>
                  <div class="flex flex-wrap items-center gap-2">
                    <cp-status-badge [value]="o.verificationStatus" />
                    <button type="button" (click)="inspectOrgDocs(o.id)" class="rounded border border-[#D9E1E5] px-2.5 py-1 font-semibold text-[#142B3B]">
                      Documents
                    </button>
                    <button type="button" (click)="verifyOrg(o.id, 'VERIFIED')" class="rounded bg-[#147D78] px-2.5 py-1 font-semibold text-white">Verify</button>
                    <button type="button" (click)="verifyOrg(o.id, 'REJECTED')" class="rounded border border-red-300 px-2.5 py-1 font-semibold text-red-700">Reject</button>
                    <button type="button" (click)="verifyOrg(o.id, 'SUSPENDED')" class="rounded border border-amber-300 px-2.5 py-1 font-semibold text-amber-900">Suspend</button>
                  </div>
                </div>
                <input
                  [(ngModel)]="orgNotes[o.id]"
                  aria-label="Verification decision notes"
                  placeholder="Optional verification review notes..."
                  class="w-full rounded border border-[#D9E1E5] px-2.5 py-1 text-xs"
                />
                @if (orgDocuments()[o.id]; as docs) {
                  <div class="rounded bg-[#F7F7F3] p-2.5 space-y-1">
                    @for (doc of docs; track doc.id) {
                      <div class="flex items-center justify-between gap-2">
                        <span>{{ doc.documentTitle }} ({{ doc.originalName }})</span>
                        <button type="button" (click)="viewOrgDoc(doc.fileName)" class="font-semibold text-[#147D78] hover:underline">Open File</button>
                      </div>
                    } @empty {
                      <span class="text-[#52616E]">No verification documents uploaded for this organization.</span>
                    }
                  </div>
                }
              </div>
            }
          </div>
        }

        @if (activeTab() === 'routing') {
          <div class="rounded-lg border border-[#D9E1E5] bg-white p-5 space-y-4">
            <h2 class="font-heading text-base font-bold text-[#142B3B]">Hybrid Routing Rules</h2>
            <div class="grid gap-2 sm:grid-cols-4 bg-[#F7F7F3] p-3 rounded border border-[#D9E1E5]">
              <select [(ngModel)]="newRuleCategoryId" aria-label="Rule category" class="rounded border border-[#D9E1E5] bg-white px-2.5 py-1.5 text-xs">
                @for (c of categories(); track c.id) {
                  <option [ngValue]="c.id">{{ c.name }}</option>
                }
              </select>
              <select [(ngModel)]="newRuleJurisdictionId" aria-label="Rule jurisdiction" class="rounded border border-[#D9E1E5] bg-white px-2.5 py-1.5 text-xs">
                <option [ngValue]="null">Citywide Fallback</option>
                @for (j of jurisdictions(); track j.id) {
                  <option [ngValue]="j.id">{{ j.code }} ({{ j.name }})</option>
                }
              </select>
              <select [(ngModel)]="newRuleDeptId" aria-label="Rule department" class="rounded border border-[#D9E1E5] bg-white px-2.5 py-1.5 text-xs">
                @for (d of departments(); track d.id) {
                  <option [ngValue]="d.id">{{ d.name }}</option>
                }
              </select>
              <button type="button" (click)="addRule()" class="rounded bg-[#142B3B] px-3 py-1.5 text-xs font-semibold text-white">Add Rule</button>
            </div>
            <div class="divide-y divide-slate-100 text-xs">
              @for (r of routingRules(); track r.id) {
                <div class="py-2.5 flex items-center justify-between gap-2">
                  <div>
                    <strong>{{ r.categoryName }}</strong> &middot; {{ r.jurisdictionName || 'Citywide Fallback' }} &rarr;
                    <span class="text-[#147D78] font-semibold">{{ r.departmentName }}</span>
                  </div>
                  <button type="button" (click)="deleteRule(r.id)" class="text-red-700 hover:underline">Delete</button>
                </div>
              }
            </div>
          </div>
        }

        @if (activeTab() === 'sla') {
          <div class="rounded-lg border border-[#D9E1E5] bg-white p-5 space-y-3">
            <h2 class="font-heading text-base font-bold text-[#142B3B]">SLA Policy Thresholds (Hours)</h2>
            <div class="grid gap-3 sm:grid-cols-2 lg:grid-cols-3 text-xs">
              @for (p of slaPolicies(); track p.id) {
                <div class="rounded border border-[#D9E1E5] p-3 space-y-2">
                  <div class="font-bold text-[#142B3B]">{{ p.categoryName }} &middot; {{ p.priority }}</div>
                  <div class="flex flex-wrap items-center gap-2">
                    <label>Ack (h):
                      <input type="number" min="1" [(ngModel)]="p.acknowledgeHours" class="ml-1 w-16 rounded border border-[#D9E1E5] px-2 py-1" />
                    </label>
                    <label>Resolve (h):
                      <input type="number" min="2" [(ngModel)]="p.resolveHours" class="ml-1 w-16 rounded border border-[#D9E1E5] px-2 py-1" />
                    </label>
                    <button type="button" (click)="saveSla(p)" class="rounded bg-[#147D78] px-2.5 py-1 font-semibold text-white">Save</button>
                  </div>
                </div>
              }
            </div>
          </div>
        }

        @if (activeTab() === 'departments') {
          <div class="rounded-lg border border-[#D9E1E5] bg-white p-5 space-y-4">
            <h2 class="font-heading text-base font-bold text-[#142B3B]">Municipal Departments</h2>
            <div class="grid gap-2 sm:grid-cols-4 bg-[#F7F7F3] p-3 rounded border border-[#D9E1E5] text-xs">
              <input [(ngModel)]="newDeptCode" aria-label="Department code" placeholder="Code (e.g., PARKS)" class="rounded border border-[#D9E1E5] bg-white px-2.5 py-1.5" />
              <input [(ngModel)]="newDeptName" aria-label="Department name" placeholder="Department name" class="rounded border border-[#D9E1E5] bg-white px-2.5 py-1.5" />
              <input [(ngModel)]="newDeptEmail" aria-label="Department contact email" placeholder="parks.demo@civicpulse.in" class="rounded border border-[#D9E1E5] bg-white px-2.5 py-1.5" />
              <button type="button" (click)="addDepartment()" class="rounded bg-[#142B3B] px-3 py-1.5 font-semibold text-white">Add Department</button>
              <input [(ngModel)]="newDeptDesc" aria-label="Department description" placeholder="Department scope description..." class="sm:col-span-4 rounded border border-[#D9E1E5] bg-white px-2.5 py-1.5" />
            </div>
            <div class="divide-y divide-slate-100 text-xs">
              @for (d of departments(); track d.id) {
                <div class="py-2.5 flex flex-wrap justify-between gap-2">
                  <div>
                    <span class="font-mono font-bold text-[#147D78]">{{ d.code }}</span> &middot;
                    <strong class="text-[#142B3B]">{{ d.name }}</strong>
                    <div class="text-[#52616E]">{{ d.description }}</div>
                  </div>
                  <span class="font-mono text-[#52616E]">{{ d.contactEmail }}</span>
                </div>
              }
            </div>
          </div>
        }

        @if (activeTab() === 'users') {
          <div class="rounded-lg border border-[#D9E1E5] bg-white p-5 space-y-3">
            <h2 class="font-heading text-base font-bold text-[#142B3B]">Platform User Accounts</h2>
            <div class="overflow-x-auto">
              <table class="w-full text-left text-xs">
                <thead class="border-b border-[#D9E1E5] text-[#52616E]">
                  <tr>
                    <th class="py-2 pr-3">Name</th>
                    <th class="py-2 pr-3">Email</th>
                    <th class="py-2 pr-3">Role</th>
                    <th class="py-2 pr-3">Department</th>
                    <th class="py-2 pr-3">Organization</th>
                    <th class="py-2">Status</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-slate-100">
                  @for (u of users(); track u.id) {
                    <tr>
                      <td class="py-2 pr-3 font-semibold text-[#142B3B]">{{ u.fullName }}</td>
                      <td class="py-2 pr-3 font-mono text-[#52616E]">{{ u.email }}</td>
                      <td class="py-2 pr-3">
                        <select [ngModel]="u.role" (ngModelChange)="changeUserRole(u.id, $event)" aria-label="User role" class="rounded border border-[#D9E1E5] bg-white px-2 py-1">
                          <option value="CITIZEN">CITIZEN</option>
                          <option value="VOLUNTEER">VOLUNTEER</option>
                          <option value="ORGANIZATION_MEMBER">ORGANIZATION_MEMBER</option>
                          <option value="DEPARTMENT_OFFICER">DEPARTMENT_OFFICER</option>
                          <option value="SUPERVISOR">SUPERVISOR</option>
                          <option value="ADMIN">ADMIN</option>
                        </select>
                      </td>
                      <td class="py-2 pr-3">
                        <select [ngModel]="u.departmentId ?? null" (ngModelChange)="changeUserDepartment(u.id, $event)" aria-label="User department" class="rounded border border-[#D9E1E5] bg-white px-2 py-1 max-w-[160px]">
                          <option [ngValue]="null">None</option>
                          @for (d of departments(); track d.id) {
                            <option [ngValue]="d.id">{{ d.code }}</option>
                          }
                        </select>
                      </td>
                      <td class="py-2 pr-3">
                        <select [ngModel]="u.organizationId ?? null" (ngModelChange)="changeUserOrganization(u.id, $event)" aria-label="User organization" class="rounded border border-[#D9E1E5] bg-white px-2 py-1 max-w-[180px]">
                          <option [ngValue]="null">None</option>
                          @for (o of organizations(); track o.id) {
                            <option [ngValue]="o.id">{{ o.name }}</option>
                          }
                        </select>
                      </td>
                      <td class="py-2">
                        <button type="button" (click)="toggleUserActive(u)" class="rounded border border-[#D9E1E5] px-2 py-0.5 font-semibold">
                          {{ u.isActive ? 'Active (Disable)' : 'Suspended (Enable)' }}
                        </button>
                      </td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
          </div>
        }

        @if (activeTab() === 'impact') {
          <div class="rounded-lg border border-[#D9E1E5] bg-white p-5 space-y-3">
            <h2 class="font-heading text-base font-bold text-[#142B3B]">Impact Story Moderation</h2>
            @for (s of stories(); track s.id) {
              <div class="rounded border border-[#D9E1E5] p-3 flex flex-wrap items-center justify-between gap-2 text-xs">
                <div>
                  <div class="font-bold text-[#142B3B]">{{ s.title }}</div>
                  <div class="text-[#52616E]">{{ s.locationLabel }} &middot; {{ s.dataClassification }}</div>
                </div>
                <div class="flex flex-wrap items-center gap-2">
                  <cp-status-badge [value]="s.moderationStatus" />
                  <button type="button" (click)="moderateStory(s.id, 'PUBLISHED', 'VERIFIED')" class="rounded bg-[#147D78] px-2.5 py-1 font-semibold text-white">
                    Verify &amp; Publish
                  </button>
                  <button type="button" (click)="moderateStory(s.id, 'PUBLISHED', 'SELF_REPORTED')" class="rounded border border-[#D9E1E5] px-2.5 py-1 font-semibold text-[#142B3B]">
                    Publish Self-Reported
                  </button>
                  <button type="button" (click)="moderateStory(s.id, 'ARCHIVED', s.dataClassification)" class="rounded border border-red-300 px-2.5 py-1 font-semibold text-red-700">
                    Archive
                  </button>
                </div>
              </div>
            }
          </div>
        }

        @if (activeTab() === 'inquiries') {
          <div class="rounded-lg border border-[#D9E1E5] bg-white p-5 space-y-3">
            <h2 class="font-heading text-base font-bold text-[#142B3B]">Public Contact &amp; Onboarding Inquiries</h2>
            <div class="divide-y divide-slate-100 text-xs">
              @for (inq of inquiries(); track inq.id) {
                <div class="py-3 space-y-1">
                  <div class="flex flex-wrap justify-between gap-2">
                    <span class="font-bold text-[#142B3B]">{{ inq.name }} ({{ inq.email }}) &middot; {{ inq.topic }}</span>
                    <span class="text-[11px] text-slate-400">{{ inq.createdAt | date: 'short' }}</span>
                  </div>
                  <p class="text-[#52616E]">{{ inq.message }}</p>
                </div>
              } @empty {
                <p class="py-4 text-[#52616E]">No public inquiries submitted yet.</p>
              }
            </div>
          </div>
        }

        @if (activeTab() === 'audit') {
          <div class="rounded-lg border border-[#D9E1E5] bg-white p-5 space-y-2">
            <h2 class="font-heading text-base font-bold text-[#142B3B]">Immutable Audit Log (Recent 120 Events)</h2>
            <div class="max-h-96 overflow-y-auto divide-y divide-slate-100 text-xs">
              @for (log of auditLogs(); track log.id) {
                <div class="py-2 flex flex-wrap justify-between gap-2">
                  <div>
                    <span class="font-mono font-bold text-[#142B3B]">{{ log.action }}</span>
                    <span class="text-[#52616E]"> &middot; {{ log.details }}</span>
                  </div>
                  <span class="text-[11px] text-slate-400">{{ log.actorEmail || 'system' }} &middot; {{ log.createdAt | date: 'short' }}</span>
                </div>
              }
            </div>
          </div>
        }
      }
    </div>
  `,
})
export class AdminGovernanceComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);
  private readonly toast = inject(ToastService);

  readonly analytics = signal<any | null>(null);
  readonly aiStatus = signal<AiStatus | null>(null);
  readonly organizations = signal<OrganizationItem[]>([]);
  readonly orgDocuments = signal<Record<number, any[]>>({});
  readonly routingRules = signal<any[]>([]);
  readonly slaPolicies = signal<any[]>([]);
  readonly users = signal<any[]>([]);
  readonly stories = signal<ImpactStoryItem[]>([]);
  readonly inquiries = signal<ContactInquiryItem[]>([]);
  readonly auditLogs = signal<any[]>([]);
  readonly categories = signal<ComplaintCategory[]>([]);
  readonly jurisdictions = signal<Jurisdiction[]>([]);
  readonly departments = signal<Department[]>([]);
  readonly notice = signal('');
  readonly errorMsg = signal('');

  readonly isAdmin = computed(() => this.auth.role() === 'ADMIN');
  readonly activeTab = signal<AdminTab>('orgs');
  readonly tabs: Array<{ id: AdminTab; label: string }> = [
    { id: 'orgs', label: 'Org Verification' },
    { id: 'routing', label: 'Routing Rules' },
    { id: 'sla', label: 'SLA Policies' },
    { id: 'departments', label: 'Departments' },
    { id: 'users', label: 'Users & Roles' },
    { id: 'impact', label: 'Impact Stories' },
    { id: 'inquiries', label: 'Inquiries' },
    { id: 'audit', label: 'Audit Log' },
  ];

  readonly orgNotes: Record<number, string> = {};
  newRuleCategoryId = 1;
  newRuleJurisdictionId: number | null = null;
  newRuleDeptId = 1;

  newDeptCode = '';
  newDeptName = '';
  newDeptDesc = '';
  newDeptEmail = '';

  ngOnInit(): void {
    this.api.getAdminAnalytics().subscribe({
      next: (res) => {
        this.analytics.set(res);
        this.aiStatus.set(res.aiStatus);
      },
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not load analytics.')),
    });
    if (this.isAdmin()) {
      this.api.getCategories().subscribe({ next: (res) => this.categories.set(res.categories), error: () => {} });
      this.api.getJurisdictions().subscribe({ next: (res) => this.jurisdictions.set(res.jurisdictions), error: () => {} });
      this.api.getDepartments().subscribe({ next: (res) => this.departments.set(res.departments), error: () => {} });
      this.loadAdminCollections();
    }
  }

  loadAdminCollections(): void {
    this.api.listOrganizations().subscribe({
      next: (res) => this.organizations.set(res.organizations),
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not load organizations.')),
    });
    this.api.getRoutingRules().subscribe({
      next: (res) => this.routingRules.set(res.rules),
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not load routing rules.')),
    });
    this.api.getSlaPolicies().subscribe({
      next: (res) => this.slaPolicies.set(res.policies),
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not load SLA policies.')),
    });
    this.api.getUsers().subscribe({
      next: (res) => this.users.set(res.users),
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not load users.')),
    });
    this.api.listImpactStories().subscribe({
      next: (res) => this.stories.set(res.stories),
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not load impact stories.')),
    });
    this.api.getContactInquiries().subscribe({
      next: (res) => this.inquiries.set(res.inquiries),
      error: () => {},
    });
    this.api.getAuditLogs().subscribe({
      next: (res) => this.auditLogs.set(res.logs),
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not load audit logs.')),
    });
  }

  runSlaSweep(): void {
    this.errorMsg.set('');
    this.api.triggerSlaCheck().subscribe({
      next: (res) => {
        this.notice.set(`SLA sweep complete: ${res.flaggedCount} overdue complaint(s) flagged.`);
        this.ngOnInit();
      },
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'SLA sweep failed.')),
    });
  }

  toggleAi(): void {
    this.errorMsg.set('');
    const next = !(this.aiStatus()?.enabled ?? true);
    this.api.toggleAi(next).subscribe({
      next: (res) => {
        this.aiStatus.set(res.aiStatus);
        this.notice.set(`Advisory AI triage set to ${res.aiStatus.enabled ? 'ENABLED' : 'DISABLED'}.`);
      },
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not update AI setting.')),
    });
  }

  inspectOrgDocs(orgId: number): void {
    this.errorMsg.set('');
    this.api.getOrganizationDocuments(orgId).subscribe({
      next: (res) => this.orgDocuments.update((prev) => ({ ...prev, [orgId]: res.documents })),
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not load organization documents.')),
    });
  }

  viewOrgDoc(fileName: string): void {
    openProtectedUpload(this.api, fileName, (msg) => this.errorMsg.set(msg));
  }

  verifyOrg(id: number, status: string): void {
    this.errorMsg.set('');
    const note = (this.orgNotes[id] || '').trim() || `Marked ${status} by administrator`;
    this.api.verifyOrganization(id, status, note).subscribe({
      next: (res) => {
        this.notice.set(res.message);
        this.toast.showSuccess(res.message);
        this.loadAdminCollections();
      },
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not update organization verification.')),
    });
  }

  addRule(): void {
    this.errorMsg.set('');
    this.api
      .createRoutingRule({
        categoryId: this.newRuleCategoryId,
        jurisdictionId: this.newRuleJurisdictionId,
        departmentId: this.newRuleDeptId,
        priorityOrder: 10,
      })
      .subscribe({
        next: () => {
          this.notice.set('Routing rule added.');
          this.loadAdminCollections();
        },
        error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not create routing rule.')),
      });
  }

  deleteRule(id: number): void {
    this.errorMsg.set('');
    this.api.deleteRoutingRule(id).subscribe({
      next: (res) => {
        this.notice.set(res.message);
        this.loadAdminCollections();
      },
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not delete routing rule.')),
    });
  }

  saveSla(p: any): void {
    this.errorMsg.set('');
    this.api.updateSlaPolicy(p.id, p.acknowledgeHours, p.resolveHours).subscribe({
      next: (res) => this.notice.set(res.message),
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not save SLA policy.')),
    });
  }

  addDepartment(): void {
    if (!this.newDeptCode.trim() || !this.newDeptName.trim()) {
      this.errorMsg.set('Department code and name are required.');
      return;
    }
    this.errorMsg.set('');
    this.api
      .createDepartment({
        code: this.newDeptCode.trim().toUpperCase(),
        name: this.newDeptName.trim(),
        description: this.newDeptDesc.trim() || 'Municipal service department',
        contactEmail: this.newDeptEmail.trim() || 'dept@civicpulse.demo',
      })
      .subscribe({
        next: () => {
          this.notice.set('Department created.');
          this.newDeptCode = '';
          this.newDeptName = '';
          this.newDeptDesc = '';
          this.newDeptEmail = '';
          this.api.getDepartments().subscribe({ next: (res) => this.departments.set(res.departments), error: () => {} });
        },
        error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not create department.')),
      });
  }

  changeUserRole(userId: number, role: string): void {
    this.errorMsg.set('');
    this.api.updateUser(userId, { role }).subscribe({
      next: (res) => {
        this.notice.set(res.message);
        this.loadAdminCollections();
      },
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not update user role.')),
    });
  }

  changeUserDepartment(userId: number, departmentId: number | null): void {
    this.errorMsg.set('');
    this.api.updateUser(userId, { departmentId }).subscribe({
      next: (res) => {
        this.notice.set(res.message);
        this.loadAdminCollections();
      },
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not update user department.')),
    });
  }

  changeUserOrganization(userId: number, organizationId: number | null): void {
    this.errorMsg.set('');
    this.api.updateUser(userId, { organizationId }).subscribe({
      next: (res) => {
        this.notice.set(res.message);
        this.loadAdminCollections();
      },
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not update user organization.')),
    });
  }

  toggleUserActive(u: any): void {
    this.errorMsg.set('');
    this.api.updateUser(u.id, { isActive: !u.isActive }).subscribe({
      next: (res) => {
        this.notice.set(res.message);
        this.loadAdminCollections();
      },
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not update user status.')),
    });
  }

  moderateStory(id: number, modStatus: string, cls: string): void {
    this.errorMsg.set('');
    this.api.moderateImpactStory(id, modStatus, cls).subscribe({
      next: (res) => {
        this.notice.set(res.message);
        this.loadAdminCollections();
      },
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not moderate impact story.')),
    });
  }

  deptRate(resolved: number, total: number): number {
    if (!total || total <= 0) return 0;
    return Math.min(100, Math.round((resolved / total) * 100));
  }
}
