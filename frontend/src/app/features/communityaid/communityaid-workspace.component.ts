import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService } from '../../core/services/api.service';
import { AuthService } from '../../core/auth/auth.service';
import { extractApiErrorMessage } from '../../core/interceptors/auth.interceptor';
import { FulfillmentItem, ResourceOfferItem, ResourceRequestItem } from '../../core/models/civic.models';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';

@Component({
  selector: 'cp-communityaid-workspace',
  standalone: true,
  imports: [ReactiveFormsModule, FormsModule, StatusBadgeComponent],
  template: `
    <div class="space-y-6">
      <div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3 border-b border-[#D9E1E5] pb-4">
        <div>
          <span class="text-xs font-bold uppercase tracking-wider text-[#147D78]">Non-Cash Mutual Aid &middot; Maharashtra</span>
          <h1 class="mt-1 font-heading text-2xl sm:text-3xl font-bold text-[#142B3B]">CommunityAid Resource Exchange</h1>
          <p class="mt-1 text-sm text-[#52616E]">
            Strictly coordinates physical supplies, safety kits, veterinary transport, and volunteer hours—with zero monetary transactions.
          </p>
        </div>
        <span class="rounded border border-[#245B46]/30 bg-[#245B46]/10 px-3 py-1.5 text-xs font-semibold text-[#245B46] shrink-0">
          Policy: &#8377;0 Cash &middot; Physical Support Only
        </span>
      </div>

      @if (notice()) {
        <div class="rounded-md border border-[#147D78]/30 bg-[#147D78]/10 p-3 text-xs text-[#0F6460]">{{ notice() }}</div>
      }
      @if (errorMsg()) {
        <div class="rounded-md border border-red-300 bg-red-50 p-3 text-xs text-red-800">{{ errorMsg() }}</div>
      }

      <div class="grid gap-6 lg:grid-cols-2">
        @if (canRequest()) {
          <form [formGroup]="reqForm" (ngSubmit)="submitRequest()" class="rounded-lg border border-[#D9E1E5] bg-white p-5 space-y-3">
            <h2 class="font-heading text-base font-bold text-[#142B3B]">Post Non-Cash Resource Need (Verified Org)</h2>
            <div class="grid gap-3 sm:grid-cols-2">
              <input formControlName="title" aria-label="Resource need title" placeholder="Need title" class="rounded border border-[#D9E1E5] px-3 py-1.5 text-sm" />
              <select formControlName="resourceType" aria-label="Resource type" class="rounded border border-[#D9E1E5] bg-white px-3 py-1.5 text-sm">
                <option value="EQUIPMENT">EQUIPMENT</option>
                <option value="SUPPLIES">SUPPLIES</option>
                <option value="TRANSPORT">TRANSPORT</option>
                <option value="VOLUNTEER_HOURS">VOLUNTEER_HOURS</option>
              </select>
              <input formControlName="quantityNeeded" aria-label="Quantity needed" placeholder="e.g., 25 kits (non-cash)" class="rounded border border-[#D9E1E5] px-3 py-1.5 text-sm" />
              <input formControlName="wardLabel" aria-label="Ward label" placeholder="e.g., Pune · Shivajinagar (WARD-1)" class="rounded border border-[#D9E1E5] px-3 py-1.5 text-sm" />
            </div>
            <textarea rows="2" formControlName="description" aria-label="Requirement details" placeholder="Specify physical item requirements..." class="w-full rounded border border-[#D9E1E5] px-3 py-1.5 text-sm"></textarea>
            <button type="submit" [disabled]="reqForm.invalid" class="rounded bg-[#142B3B] px-4 py-2 text-xs font-semibold text-white disabled:opacity-50">
              Publish Resource Request
            </button>
          </form>
        }

        <form [formGroup]="offerForm" (ngSubmit)="submitOffer()" class="rounded-lg border border-[#D9E1E5] bg-white p-5 space-y-3">
          <h2 class="font-heading text-base font-bold text-[#142B3B]">Offer Equipment, Transport, or Time</h2>
          <div class="grid gap-3 sm:grid-cols-2">
            <input formControlName="title" aria-label="Offer title" placeholder="What can you lend/provide?" class="rounded border border-[#D9E1E5] px-3 py-1.5 text-sm" />
            <select formControlName="resourceType" aria-label="Offer resource type" class="rounded border border-[#D9E1E5] bg-white px-3 py-1.5 text-sm">
              <option value="TRANSPORT">TRANSPORT</option>
              <option value="EQUIPMENT">EQUIPMENT</option>
              <option value="SUPPLIES">SUPPLIES</option>
              <option value="VOLUNTEER_HOURS">VOLUNTEER_HOURS</option>
            </select>
            <input formControlName="quantityAvailable" aria-label="Quantity available" placeholder="e.g., 4 hours / 1 utility van" class="rounded border border-[#D9E1E5] px-3 py-1.5 text-sm" />
            <input formControlName="wardLabel" aria-label="Service corridor" placeholder="e.g., Pune & Nashik Highway Corridor" class="rounded border border-[#D9E1E5] px-3 py-1.5 text-sm" />
          </div>
          <textarea rows="2" formControlName="description" aria-label="Offer availability logistics" placeholder="Availability window &amp; handover logistics..." class="w-full rounded border border-[#D9E1E5] px-3 py-1.5 text-sm"></textarea>
          <button type="submit" [disabled]="offerForm.invalid" class="rounded bg-[#147D78] px-4 py-2 text-xs font-semibold text-white disabled:opacity-50">
            Post Non-Cash Offer
          </button>
        </form>
      </div>

      <!-- Requests & Fulfillments -->
      <div class="grid gap-6 lg:grid-cols-12">
        <div class="lg:col-span-7 space-y-3">
          <h2 class="font-heading text-lg font-bold text-[#142B3B]">Open Organization Requests</h2>
          @for (r of requests(); track r.id) {
            <div class="rounded-lg border border-[#D9E1E5] bg-white p-4 space-y-2.5">
              <div class="flex items-center justify-between gap-2">
                <span class="text-xs font-mono font-bold text-[#147D78]">{{ r.resourceType }} &middot; {{ r.wardLabel }}</span>
                <cp-status-badge [value]="r.status" />
              </div>
              <div class="text-base font-heading font-bold text-[#142B3B]">{{ r.title }}</div>
              <div class="text-xs text-[#52616E]">{{ r.organizationName }} &middot; Quantity: <strong>{{ r.quantityNeeded }}</strong></div>
              <p class="text-xs text-[#52616E]">{{ r.description }}</p>
              @if (r.status !== 'FULFILLED' && r.status !== 'CLOSED') {
                <div class="pt-2 border-t border-slate-100 space-y-2">
                  @if (availableOffers().length > 0) {
                    <select
                      [(ngModel)]="selectedOfferIds[r.id]"
                      aria-label="Link an available community offer"
                      class="w-full rounded border border-[#D9E1E5] bg-[#F7F7F3] px-2.5 py-1 text-xs"
                    >
                      <option [ngValue]="null">Direct commitment (no linked offer)</option>
                      @for (offer of availableOffers(); track offer.id) {
                        <option [ngValue]="offer.id">Link Offer: {{ offer.title }} ({{ offer.quantityAvailable }})</option>
                      }
                    </select>
                  }
                  <div class="flex flex-wrap gap-2">
                    <input
                      [(ngModel)]="commitNotes[r.id]"
                      aria-label="Commitment note"
                      placeholder="Your commitment (e.g., bringing 10 kits Saturday)"
                      class="flex-1 min-w-[180px] rounded border border-[#D9E1E5] px-2.5 py-1 text-xs"
                    />
                    <button type="button" (click)="commitToRequest(r.id)" class="rounded bg-[#142B3B] px-3 py-1 text-xs font-semibold text-white">
                      Commit Support
                    </button>
                  </div>
                </div>
              }
            </div>
          } @empty {
            <div class="rounded-lg border border-[#D9E1E5] bg-white p-6 text-center text-xs text-[#52616E]">
              No organization resource requests posted yet.
            </div>
          }
        </div>

        <div class="lg:col-span-5 space-y-4">
          <h2 class="font-heading text-lg font-bold text-[#142B3B]">Handover Tracking</h2>
          @for (f of fulfillments(); track f.id) {
            <div class="rounded-lg border border-[#D9E1E5] bg-white p-4 space-y-2 text-xs">
              <div class="flex items-center justify-between gap-2">
                <span class="font-bold text-[#142B3B]">{{ f.requestTitle }}</span>
                <cp-status-badge [value]="f.handoverStatus" />
              </div>
              <div class="text-[#52616E]">Provider: {{ f.providerName }} — {{ f.commitmentNote }}</div>
              @if (canManageHandover(f) && f.handoverStatus !== 'CONFIRMED_FULFILLED' && f.handoverStatus !== 'CANCELLED') {
                <div class="flex flex-wrap gap-2 pt-1">
                  <button type="button" (click)="markHandover(f.id, 'IN_HANDOVER')" class="rounded border border-[#D9E1E5] px-2.5 py-1 font-semibold">
                    In Handover
                  </button>
                  <button type="button" (click)="markHandover(f.id, 'CONFIRMED_FULFILLED')" class="rounded bg-[#147D78] px-2.5 py-1 font-semibold text-white">
                    Confirm Received
                  </button>
                  <button type="button" (click)="markHandover(f.id, 'CANCELLED')" class="rounded border border-red-300 px-2.5 py-1 font-semibold text-red-700">
                    Cancel
                  </button>
                </div>
              }
            </div>
          } @empty {
            <div class="rounded-lg border border-[#D9E1E5] bg-white p-4 text-xs text-[#52616E]">
              No handovers logged yet.
            </div>
          }

          <h2 class="font-heading text-lg font-bold text-[#142B3B] pt-2">Community Resource Offers</h2>
          @for (o of offers(); track o.id) {
            <div class="rounded-lg border border-[#D9E1E5] bg-white p-4 text-xs space-y-1">
              <div class="flex items-center justify-between gap-2">
                <span class="font-bold text-[#142B3B]">{{ o.title }} ({{ o.quantityAvailable }})</span>
                <cp-status-badge [value]="o.status" />
              </div>
              <div class="text-[#52616E]">{{ o.donorName }} &middot; {{ o.wardLabel }} &middot; {{ o.resourceType }}</div>
            </div>
          }
        </div>
      </div>
    </div>
  `,
})
export class CommunityAidWorkspaceComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);

  readonly requests = signal<ResourceRequestItem[]>([]);
  readonly offers = signal<ResourceOfferItem[]>([]);
  readonly fulfillments = signal<FulfillmentItem[]>([]);
  readonly notice = signal('');
  readonly errorMsg = signal('');
  readonly commitNotes: Record<number, string> = {};
  readonly selectedOfferIds: Record<number, number | null> = {};

  readonly canRequest = computed(() => this.auth.hasAnyRole(['ORGANIZATION_MEMBER', 'ADMIN']));
  readonly availableOffers = computed(() => this.offers().filter((o) => o.status === 'AVAILABLE'));

  readonly reqForm = this.fb.nonNullable.group({
    title: ['', Validators.required],
    resourceType: ['EQUIPMENT', Validators.required],
    quantityNeeded: ['', Validators.required],
    wardLabel: ['Pune · Shivajinagar (WARD-1)', Validators.required],
    description: ['', Validators.required],
  });

  readonly offerForm = this.fb.nonNullable.group({
    title: ['', Validators.required],
    resourceType: ['TRANSPORT', Validators.required],
    quantityAvailable: ['', Validators.required],
    wardLabel: ['Pune & Maharashtra Corridor', Validators.required],
    description: ['', Validators.required],
  });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.api.listCommunityAid().subscribe({
      next: (res) => {
        this.requests.set(res.requests);
        this.offers.set(res.offers);
        this.fulfillments.set(res.fulfillments);
      },
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not load CommunityAid records.')),
    });
  }

  canManageHandover(f: FulfillmentItem & { requestOrganizationId?: number | null }): boolean {
    const role = this.auth.role();
    if (role === 'ADMIN') return true;
    if (role === 'ORGANIZATION_MEMBER') {
      const myOrg = this.auth.user()?.organizationId;
      return myOrg != null && f.requestOrganizationId === myOrg;
    }
    return false;
  }

  submitRequest(): void {
    if (this.reqForm.invalid) return;
    this.errorMsg.set('');
    this.api.createResourceRequest(this.reqForm.getRawValue()).subscribe({
      next: (res) => {
        this.notice.set(res.message);
        this.reqForm.reset({ title: '', resourceType: 'EQUIPMENT', quantityNeeded: '', wardLabel: 'Pune · Shivajinagar (WARD-1)', description: '' });
        this.load();
      },
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not publish request.')),
    });
  }

  submitOffer(): void {
    if (this.offerForm.invalid) return;
    this.errorMsg.set('');
    this.api.createResourceOffer(this.offerForm.getRawValue()).subscribe({
      next: (res) => {
        this.notice.set(res.message);
        this.offerForm.reset({ title: '', resourceType: 'TRANSPORT', quantityAvailable: '', wardLabel: 'Pune & Maharashtra Corridor', description: '' });
        this.load();
      },
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not post offer.')),
    });
  }

  commitToRequest(requestId: number): void {
    const note = (this.commitNotes[requestId] || '').trim() || 'Committed non-cash supply drop-off.';
    const offerId = this.selectedOfferIds[requestId] ?? undefined;
    this.errorMsg.set('');
    this.api.commitFulfillment({ requestId, offerId, commitmentNote: note }).subscribe({
      next: (res) => {
        this.notice.set(res.message);
        delete this.commitNotes[requestId];
        delete this.selectedOfferIds[requestId];
        this.load();
      },
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Commitment failed.')),
    });
  }

  markHandover(id: number, status: string): void {
    this.errorMsg.set('');
    this.api.updateHandover(id, status, `Updated handover to ${status}`).subscribe({
      next: (res) => {
        this.notice.set(res.message);
        this.load();
      },
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not update handover status.')),
    });
  }
}
