import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService } from '../../core/services/api.service';
import { AuthService } from '../../core/auth/auth.service';
import { extractApiErrorMessage } from '../../core/interceptors/auth.interceptor';
import { openProtectedUpload } from '../../core/utils/download.util';
import { AnimalCaseItem, AnimalClassification } from '../../core/models/civic.models';
import { CivicMapComponent } from '../../shared/components/civic-map.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';

@Component({
  selector: 'cp-animalcare-workspace',
  standalone: true,
  imports: [ReactiveFormsModule, FormsModule, CivicMapComponent, StatusBadgeComponent],
  template: `
    <div class="space-y-6">
      <div class="border-b border-[#D9E1E5] pb-4">
        <span class="text-xs font-bold uppercase tracking-wider text-[#147D78]">Maharashtra Rescue Dispatch</span>
        <h1 class="mt-1 font-heading text-2xl sm:text-3xl font-bold text-[#142B3B]">AnimalCare Rescue Coordination</h1>
        <p class="mt-1 text-sm text-[#52616E]">
          Verified Indian rescue trusts explicitly accept or decline dispatches. Exact addresses stay masked until verified acceptance.
        </p>
      </div>

      @if (notice()) {
        <div class="rounded-md border border-[#147D78]/30 bg-[#147D78]/10 p-3 text-xs text-[#0F6460]">{{ notice() }}</div>
      }
      @if (errorMsg()) {
        <div class="rounded-md border border-red-300 bg-red-50 p-3 text-xs text-red-800">{{ errorMsg() }}</div>
      }

      <div class="grid gap-6 lg:grid-cols-12">
        <!-- Report Form -->
        <form [formGroup]="form" (ngSubmit)="submitCase()" class="lg:col-span-5 rounded-lg border border-[#D9E1E5] bg-white p-5 space-y-4">
          <div class="flex items-center justify-between">
            <h2 class="font-heading text-lg font-bold text-[#142B3B]">Report Animal Needing Help</h2>
            <button type="button" (click)="runAi()" class="text-xs font-semibold text-[#147D78] hover:underline">
              AI Intake Triage
            </button>
          </div>

          <div class="grid gap-3 sm:grid-cols-2">
            <div>
              <label class="block text-xs font-semibold text-[#52616E]">Species</label>
              <input formControlName="species" placeholder="e.g., Community Dog, Calf, Bird" class="mt-1 w-full rounded border border-[#D9E1E5] px-3 py-1.5 text-sm" />
            </div>
            <div>
              <label class="block text-xs font-semibold text-[#52616E]">Case Type</label>
              <select formControlName="caseType" aria-label="Animal case type" class="mt-1 w-full rounded border border-[#D9E1E5] bg-white px-3 py-1.5 text-sm">
                <option value="INJURED">INJURED</option>
                <option value="SICK">SICK</option>
                <option value="TRAPPED">TRAPPED</option>
                <option value="ABANDONED">ABANDONED</option>
                <option value="SHELTER_NEEDED">SHELTER_NEEDED</option>
                <option value="OTHER">OTHER</option>
              </select>
            </div>
          </div>

          <div>
            <label class="block text-xs font-semibold text-[#52616E]">Short Title</label>
            <input formControlName="title" placeholder="e.g., Injured stray dog near Karve Road flyover" class="mt-1 w-full rounded border border-[#D9E1E5] px-3 py-1.5 text-sm" />
          </div>

          <div>
            <label class="block text-xs font-semibold text-[#52616E]">Situation Details</label>
            <textarea rows="3" formControlName="description" placeholder="Describe visible injury, temperament, and safe access..." class="mt-1 w-full rounded border border-[#D9E1E5] px-3 py-1.5 text-sm"></textarea>
          </div>

          @if (aiGuidance(); as ai) {
            <div class="rounded bg-[#F7F7F3] border border-[#D9E1E5] p-3 text-xs text-[#52616E]">
              <div class="font-bold text-[#142B3B]">Advisory Intake Note ({{ ai.source }}) &middot; {{ ai.suggestedCaseType }} / {{ ai.suggestedUrgency }}</div>
              <p class="mt-1">{{ ai.guidanceNote }}</p>
            </div>
          }

          <div>
            <label class="block text-xs font-semibold text-[#52616E]">Pin Rescue Location (Map or Quick-Pin)</label>
            <div class="mt-1 mb-2 flex flex-wrap gap-1.5">
              @for (city of cityPresets; track city.label) {
                <button
                  type="button"
                  (click)="pickCity(city.lat, city.lng)"
                  class="rounded border border-[#D9E1E5] bg-[#F7F7F3] px-2 py-0.5 text-[11px] font-medium text-[#142B3B] hover:border-[#147D78]"
                >
                  {{ city.label }}
                </button>
              }
            </div>
            <cp-civic-map
              [centerLat]="form.controls.latitude.value"
              [centerLng]="form.controls.longitude.value"
              [zoom]="12"
              [interactivePick]="true"
              (coordinateSelected)="pickCity($event.lat, $event.lng)"
              height="200px"
            />
          </div>

          <div>
            <label class="block text-xs font-semibold text-[#52616E]">Exact Location (Masked Until Accepted)</label>
            <input formControlName="exactAddress" placeholder="e.g., Lane 4, Prabhat Road, Deccan Gymkhana, Pune 411004" class="mt-1 w-full rounded border border-[#D9E1E5] px-3 py-1.5 text-sm" />
          </div>

          <div>
            <label class="block text-xs font-semibold text-[#52616E]">Optional Photo (JPG/PNG/WEBP)</label>
            <input type="file" accept=".jpg,.jpeg,.png,.webp" (change)="onPhotoSelected($event)" class="mt-1 w-full text-xs" />
            @if (uploadedPhotoName()) {
              <div class="mt-1 text-[11px] font-mono text-[#147D78]">Attached: {{ uploadedPhotoName() }}</div>
            }
          </div>

          <button type="submit" [disabled]="form.invalid" class="w-full rounded-md bg-[#142B3B] py-2 text-sm font-semibold text-white hover:bg-[#1E3B4F] disabled:opacity-50 transition-colors">
            Notify Verified Rescue Partners
          </button>
        </form>

        <!-- Rescue Cases Queue -->
        <div class="lg:col-span-7 space-y-4">
          @for (ac of cases(); track ac.id) {
            <div class="rounded-lg border border-[#D9E1E5] bg-white p-5 space-y-3">
              <div class="flex flex-wrap items-center justify-between gap-2">
                <div>
                  <span class="font-mono text-xs font-bold text-[#147D78]">{{ ac.caseCode }}</span>
                  <span class="ml-2 text-xs font-semibold text-[#52616E]">{{ ac.species }} &middot; {{ ac.urgency }}</span>
                </div>
                <cp-status-badge [value]="ac.status" />
              </div>

              <h3 class="font-heading text-base font-bold text-[#142B3B]">{{ ac.title }}</h3>
              <p class="text-xs text-[#52616E]">{{ ac.description }}</p>

              <div class="rounded bg-[#F7F7F3] p-2.5 text-xs text-[#142B3B] space-y-1">
                <div>
                  <strong>{{ ac.locationMasked ? 'Approximate Zone (Masked):' : 'Protected Location:' }}</strong>
                  {{ ac.exactAddress || ac.publicZoneLabel }}
                </div>
                @if (ac.locationMasked) {
                  <div class="text-[11px] text-[#52616E]">Exact coordinates &amp; street address unlock automatically after your verified trust accepts dispatch.</div>
                }
                @if (ac.organizationName) {
                  <div>Assigned Org: <strong>{{ ac.organizationName }}</strong> ({{ ac.assignedResponder }})</div>
                }
                @if (ac.photoFile) {
                  <button type="button" (click)="viewPhoto(ac.photoFile)" class="text-[#147D78] font-semibold hover:underline">
                    View Attached Rescue Photo
                  </button>
                }
              </div>

              @if (canRespond()) {
                <div class="pt-2 border-t border-slate-100 flex flex-wrap items-center gap-2">
                  @if (ac.status === 'ORG_NOTIFIED' || ac.status === 'REPORTED' || ac.status === 'DECLINED') {
                    <input
                      [(ngModel)]="responderNames[ac.id]"
                      aria-label="Responder name"
                      placeholder="Responder name..."
                      class="rounded border border-[#D9E1E5] px-2.5 py-1 text-xs"
                    />
                    <button type="button" (click)="accept(ac.id)" class="rounded bg-[#147D78] px-3 py-1 text-xs font-semibold text-white">Accept Dispatch</button>
                    <input
                      [(ngModel)]="declineReasons[ac.id]"
                      aria-label="Decline reason"
                      placeholder="Decline reason..."
                      class="rounded border border-[#D9E1E5] px-2.5 py-1 text-xs"
                    />
                    <button type="button" (click)="decline(ac.id)" class="rounded border border-red-300 px-3 py-1 text-xs font-semibold text-red-700">Decline</button>
                  } @else if (ac.status !== 'CLOSED') {
                    <select
                      [ngModel]="progressStatuses[ac.id] || 'RESPONDER_DISPATCHED'"
                      (ngModelChange)="progressStatuses[ac.id] = $event"
                      aria-label="Rescue progress status"
                      class="rounded border border-[#D9E1E5] bg-white px-2.5 py-1 text-xs"
                    >
                      <option value="RESPONDER_DISPATCHED">RESPONDER_DISPATCHED</option>
                      <option value="RESCUED">RESCUED</option>
                      <option value="TRANSFERRED_TO_CLINIC">TRANSFERRED_TO_CLINIC</option>
                      <option value="CLOSED">CLOSED</option>
                    </select>
                    <input
                      [(ngModel)]="outcomeNotes[ac.id]"
                      aria-label="Clinic or outcome summary"
                      placeholder="Clinic or outcome summary..."
                      class="flex-1 min-w-[160px] rounded border border-[#D9E1E5] px-2.5 py-1 text-xs"
                    />
                    <button type="button" (click)="updateProgress(ac.id)" class="rounded bg-[#142B3B] px-3 py-1 text-xs font-semibold text-white">Update Rescue</button>
                  }
                </div>
              }
            </div>
          } @empty {
            <div class="rounded-lg border border-[#D9E1E5] bg-white p-8 text-center text-xs text-[#52616E]">
              No AnimalCare cases recorded for your scope yet.
            </div>
          }
        </div>
      </div>
    </div>
  `,
})
export class AnimalCareWorkspaceComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);

  readonly cases = signal<AnimalCaseItem[]>([]);
  readonly aiGuidance = signal<AnimalClassification | null>(null);
  readonly uploadedPhotoName = signal('');
  readonly notice = signal('');
  readonly errorMsg = signal('');

  readonly responderNames: Record<number, string> = {};
  readonly declineReasons: Record<number, string> = {};
  readonly progressStatuses: Record<number, string> = {};
  readonly outcomeNotes: Record<number, string> = {};

  readonly canRespond = computed(() => this.auth.hasAnyRole(['ORGANIZATION_MEMBER', 'ADMIN']));

  readonly cityPresets = [
    { label: 'Pune', lat: 18.5189, lng: 73.8445 },
    { label: 'Mumbai', lat: 19.0176, lng: 72.8300 },
    { label: 'Nashik', lat: 20.0059, lng: 73.7897 },
    { label: 'Yeola', lat: 20.0422, lng: 74.4892 },
    { label: 'Nagpur', lat: 21.1458, lng: 79.0882 },
    { label: 'Chh. Sambhajinagar', lat: 19.8762, lng: 75.3433 },
  ];

  readonly form = this.fb.nonNullable.group({
    species: ['', Validators.required],
    caseType: ['INJURED', Validators.required],
    title: ['', Validators.required],
    description: ['', Validators.required],
    exactAddress: ['', Validators.required],
    latitude: [18.5189],
    longitude: [73.8445],
    photoFile: [''],
  });

  ngOnInit(): void {
    this.load();
  }

  pickCity(lat: number, lng: number): void {
    this.form.patchValue({ latitude: lat, longitude: lng });
  }

  load(): void {
    this.api.listAnimalCases().subscribe({
      next: (res) => this.cases.set(res.cases),
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not load AnimalCare cases.')),
    });
  }

  onPhotoSelected(event: Event): void {
    const file = (event.target as HTMLInputElement).files?.[0];
    if (!file) return;
    this.api.uploadFile(file).subscribe({
      next: (res) => {
        this.form.patchValue({ photoFile: res.fileName });
        this.uploadedPhotoName.set(res.originalName);
      },
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Photo upload failed.')),
    });
  }

  viewPhoto(fileName: string): void {
    openProtectedUpload(this.api, fileName, (msg) => this.errorMsg.set(msg));
  }

  runAi(): void {
    const { species, description } = this.form.getRawValue();
    if (!species.trim() || !description.trim()) {
      this.errorMsg.set('Enter species and situation description for AI intake triage.');
      return;
    }
    this.errorMsg.set('');
    this.api.classifyAnimalAi(species, description).subscribe({
      next: (res) => {
        this.aiGuidance.set(res);
        this.form.patchValue({ caseType: res.suggestedCaseType });
      },
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'AI triage failed.')),
    });
  }

  submitCase(): void {
    if (this.form.invalid) return;
    this.errorMsg.set('');
    this.api.createAnimalCase(this.form.getRawValue()).subscribe({
      next: (res) => {
        this.notice.set(`AnimalCare report ${res.animalCase.caseCode} submitted to verified rescue organizations.`);
        this.uploadedPhotoName.set('');
        this.form.reset({
          species: '',
          caseType: 'INJURED',
          title: '',
          description: '',
          exactAddress: '',
          latitude: 18.5189,
          longitude: 73.8445,
          photoFile: '',
        });
        this.load();
      },
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not submit AnimalCare case.')),
    });
  }

  accept(id: number): void {
    const responder = (this.responderNames[id] || '').trim() || this.auth.user()?.fullName || 'Responder';
    this.errorMsg.set('');
    this.api.acceptAnimalCase(id, responder).subscribe({
      next: (res) => {
        this.notice.set(res.message);
        delete this.responderNames[id];
        this.load();
      },
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Could not accept case.')),
    });
  }

  decline(id: number): void {
    const reason = (this.declineReasons[id] || '').trim() || 'Unit currently dispatched elsewhere.';
    this.errorMsg.set('');
    this.api.declineAnimalCase(id, reason).subscribe({
      next: (res) => {
        this.notice.set(res.message);
        delete this.declineReasons[id];
        this.load();
      },
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Decline requires a brief reason.')),
    });
  }

  updateProgress(id: number): void {
    const status = this.progressStatuses[id] || 'RESPONDER_DISPATCHED';
    const note = (this.outcomeNotes[id] || '').trim();
    this.errorMsg.set('');
    this.api
      .updateAnimalProgress(id, {
        status,
        outcomeSummary: note,
        note: note || `Status changed to ${status}`,
      })
      .subscribe({
        next: (res) => {
          this.notice.set(res.message);
          delete this.outcomeNotes[id];
          this.load();
        },
        error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Update failed.')),
      });
  }
}
