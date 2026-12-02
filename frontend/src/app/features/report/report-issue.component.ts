import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { CheckCircle2, LucideAngularModule, Sparkles, Upload } from 'lucide-angular';
import { ApiService } from '../../core/services/api.service';
import { toMapZones } from '../../core/constants/civic.constants';
import { extractApiErrorMessage } from '../../core/interceptors/auth.interceptor';
import {
  ComplaintCategory,
  ComplaintClassification,
  Jurisdiction,
  PriorityLevel,
  UploadedFileResponse,
} from '../../core/models/civic.models';
import { CivicMapComponent, CivicMapZone } from '../../shared/components/civic-map.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';

@Component({
  selector: 'cp-report-issue',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, LucideAngularModule, CivicMapComponent, StatusBadgeComponent],
  template: `
    <div class="space-y-6">
      <div>
        <h1 class="font-heading text-2xl sm:text-3xl font-bold text-[#142B3B]">Report a Civic Infrastructure Issue</h1>
        <p class="mt-1 text-sm text-[#52616E]">
          Click the map to place your exact GPS pin. Advisory AI suggests category &amp; priority while deterministic ward routing dispatches the ticket.
        </p>
      </div>

      @if (receipt(); as rec) {
        <div class="rounded-lg border border-[#147D78] bg-white p-6 space-y-4">
          <div class="flex items-center gap-2 text-[#147D78]">
            <lucide-icon [img]="CheckIcon" class="h-6 w-6" />
            <h2 class="font-heading text-xl font-bold text-[#142B3B]">Report Submitted: {{ rec.complaint.trackingId }}</h2>
          </div>
          <div class="grid gap-4 sm:grid-cols-3 text-xs">
            <div class="rounded bg-[#F7F7F3] p-3">
              <div class="font-semibold text-[#52616E]">Routing Decision</div>
              <div class="mt-1 font-mono font-bold text-[#142B3B]">{{ rec.routing.decisionType }}</div>
            </div>
            <div class="rounded bg-[#F7F7F3] p-3">
              <div class="font-semibold text-[#52616E]">Assigned Department</div>
              <div class="mt-1 font-bold text-[#142B3B]">{{ rec.complaint.departmentName || 'Supervisor Manual Triage Queue' }}</div>
            </div>
            <div class="rounded bg-[#F7F7F3] p-3">
              <div class="font-semibold text-[#52616E]">Current Status</div>
              <div class="mt-1"><cp-status-badge [value]="rec.complaint.status" /></div>
            </div>
          </div>
          <p class="text-xs text-[#52616E]">{{ rec.routing.rationale }}</p>
          <div class="flex gap-3">
            <a routerLink="/app/complaints" class="rounded-md bg-[#142B3B] px-4 py-2 text-xs font-semibold text-white">Open in Complaints Queue</a>
            <button type="button" (click)="resetForm()" class="rounded-md border border-[#D9E1E5] px-4 py-2 text-xs font-semibold text-[#142B3B]">Submit Another Issue</button>
          </div>
        </div>
      } @else {
        <div class="grid gap-6 lg:grid-cols-12">
          <form [formGroup]="form" (ngSubmit)="submit()" class="lg:col-span-7 rounded-lg border border-[#D9E1E5] bg-white p-6 space-y-4">
            @if (errorMsg()) {
              <div class="rounded-md border border-red-300 bg-red-50 p-3 text-xs text-red-800">{{ errorMsg() }}</div>
            }

            <div>
              <label class="block text-xs font-semibold uppercase tracking-wider text-[#52616E]">Issue Title</label>
              <input formControlName="title" placeholder="e.g., Damaged stormwater grating near FC Road bus stop" class="mt-1.5 w-full rounded-md border border-[#D9E1E5] px-3 py-2 text-sm" />
            </div>

            <div>
              <div class="flex items-center justify-between">
                <label class="block text-xs font-semibold uppercase tracking-wider text-[#52616E]">Detailed Description</label>
                <button
                  type="button"
                  (click)="runAiTriage()"
                  [disabled]="aiLoading()"
                  class="inline-flex items-center gap-1.5 text-xs font-semibold text-[#147D78] hover:underline"
                >
                  <lucide-icon [img]="SparklesIcon" class="h-3.5 w-3.5" />
                  <span>{{ aiLoading() ? 'Analyzing...' : 'Get AI Triage Suggestion' }}</span>
                </button>
              </div>
              <textarea rows="4" formControlName="description" placeholder="Describe the hazard, size, and exact impact on residents..." class="mt-1.5 w-full rounded-md border border-[#D9E1E5] px-3 py-2 text-sm"></textarea>
            </div>

            @if (aiSuggestion(); as ai) {
              <div class="rounded-md border border-[#147D78]/30 bg-[#147D78]/5 p-3.5 space-y-1.5 text-xs">
                <div class="flex items-center justify-between font-bold text-[#142B3B]">
                  <span>Advisory AI Suggestion ({{ ai.source }})</span>
                  <span class="font-mono text-[#147D78]">Confidence {{ (ai.confidence * 100).toFixed(0) }}%</span>
                </div>
                <p class="text-[#52616E]">
                  Suggested: <strong>{{ ai.suggestedCategoryCode }}</strong> &middot; Priority <strong>{{ ai.suggestedPriority }}</strong>. {{ ai.reasoning }}
                </p>
                <button type="button" (click)="applyAiSuggestion()" class="font-semibold text-[#147D78] hover:underline">
                  Apply Suggestion to Form
                </button>
              </div>
            }

            <div class="grid gap-4 sm:grid-cols-2">
              <div>
                <label class="block text-xs font-semibold uppercase tracking-wider text-[#52616E]">Category</label>
                <select formControlName="categoryId" class="mt-1.5 w-full rounded-md border border-[#D9E1E5] bg-white px-3 py-2 text-sm">
                  @for (cat of categories(); track cat.id) {
                    <option [ngValue]="cat.id">{{ cat.name }}</option>
                  }
                </select>
              </div>
              <div>
                <label class="block text-xs font-semibold uppercase tracking-wider text-[#52616E]">Priority</label>
                <select formControlName="priority" class="mt-1.5 w-full rounded-md border border-[#D9E1E5] bg-white px-3 py-2 text-sm">
                  <option value="LOW">LOW</option>
                  <option value="MEDIUM">MEDIUM</option>
                  <option value="HIGH">HIGH</option>
                  <option value="CRITICAL">CRITICAL</option>
                </select>
              </div>
            </div>

            <div>
              <label class="block text-xs font-semibold uppercase tracking-wider text-[#52616E]">Road, Ward &amp; Landmark (with PIN)</label>
              <input formControlName="addressText" placeholder="e.g., Near Fergusson College Main Gate, Shivajinagar, Pune 411004" class="mt-1.5 w-full rounded-md border border-[#D9E1E5] px-3 py-2 text-sm" />
            </div>

            <div class="grid gap-4 sm:grid-cols-2">
              <div>
                <label class="block text-xs font-semibold uppercase tracking-wider text-[#52616E]">Latitude</label>
                <input type="number" step="0.00001" formControlName="latitude" class="mt-1.5 w-full rounded-md border border-[#D9E1E5] px-3 py-2 text-sm font-mono" />
              </div>
              <div>
                <label class="block text-xs font-semibold uppercase tracking-wider text-[#52616E]">Longitude</label>
                <input type="number" step="0.00001" formControlName="longitude" class="mt-1.5 w-full rounded-md border border-[#D9E1E5] px-3 py-2 text-sm font-mono" />
              </div>
            </div>

            <!-- Upload Photo -->
            <div class="rounded-md border border-dashed border-[#D9E1E5] bg-[#F7F7F3] p-4">
              <div class="flex flex-wrap items-center justify-between gap-2">
                <label class="inline-flex items-center gap-2 cursor-pointer text-xs font-semibold text-[#142B3B]">
                  <lucide-icon [img]="UploadIcon" class="h-4 w-4 text-[#147D78]" />
                  <span>Attach Evidence Photo or PDF (max 5 MB)</span>
                  <input type="file" accept=".jpg,.jpeg,.png,.webp,.pdf" (change)="onFileSelected($event)" class="hidden" />
                </label>
                <button type="button" (click)="checkDuplicates()" class="text-xs font-semibold text-[#147D78] hover:underline">
                  Check Nearby Duplicates
                </button>
              </div>
              @if (uploadedFiles().length > 0) {
                <div class="mt-2 flex flex-wrap gap-2">
                  @for (f of uploadedFiles(); track f.fileName) {
                    <span class="rounded bg-white border border-[#D9E1E5] px-2 py-1 text-[11px] font-mono">{{ f.originalName }}</span>
                  }
                </div>
              }
            </div>

            @if (duplicates().length > 0) {
              <div class="rounded-md border border-amber-300 bg-amber-50 p-3 space-y-1.5 text-xs">
                <div class="font-bold text-amber-900">Potential Nearby Duplicate Reports</div>
                @for (d of duplicates(); track d.id) {
                  <div class="text-amber-800">
                    <span class="font-mono font-bold">{{ d.trackingId }}</span> &middot; {{ d.title }} ({{ d.status }})
                  </div>
                }
              </div>
            }

            <button
              type="submit"
              [disabled]="submitting() || form.invalid"
              class="w-full rounded-md bg-[#142B3B] py-2.5 text-sm font-semibold text-white hover:bg-[#1E3B4F] disabled:opacity-50"
            >
              {{ submitting() ? 'Submitting & Routing...' : 'Submit Civic Report' }}
            </button>
          </form>

          <div class="lg:col-span-5 space-y-4">
            <div class="rounded-lg border border-[#D9E1E5] bg-white p-4 space-y-3">
              <h2 class="font-heading text-sm font-bold text-[#142B3B]">Select Exact Location on Map</h2>
              <div class="flex flex-wrap gap-2">
                @for (j of jurisdictions(); track j.id) {
                  <button
                    type="button"
                    (click)="selectWardCenter(j)"
                    class="rounded border border-[#D9E1E5] bg-[#F7F7F3] px-2.5 py-1 text-[11px] font-semibold text-[#142B3B] hover:border-[#147D78]"
                  >
                    {{ j.code }} ({{ j.name }})
                  </button>
                }
              </div>
              <cp-civic-map
                [centerLat]="form.controls.latitude.value"
                [centerLng]="form.controls.longitude.value"
                [zoom]="12"
                [zones]="mapZones()"
                [interactivePick]="true"
                (coordinateSelected)="onMapPick($event)"
                height="360px"
              />
            </div>
          </div>
        </div>
      }
    </div>
  `,
})
export class ReportIssueComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(ApiService);

  readonly categories = signal<ComplaintCategory[]>([]);
  readonly jurisdictions = signal<Jurisdiction[]>([]);
  readonly uploadedFiles = signal<UploadedFileResponse[]>([]);
  readonly aiSuggestion = signal<ComplaintClassification | null>(null);
  readonly duplicates = signal<any[]>([]);
  readonly receipt = signal<any | null>(null);
  readonly aiLoading = signal(false);
  readonly submitting = signal(false);
  readonly errorMsg = signal('');

  readonly SparklesIcon = Sparkles;
  readonly UploadIcon = Upload;
  readonly CheckIcon = CheckCircle2;

  readonly form = this.fb.nonNullable.group({
    categoryId: [1, Validators.required],
    title: ['', [Validators.required, Validators.maxLength(200)]],
    description: ['', [Validators.required, Validators.maxLength(2500)]],
    addressText: ['', [Validators.required, Validators.maxLength(260)]],
    latitude: [18.5229, Validators.required],
    longitude: [73.8414, Validators.required],
    priority: ['MEDIUM' as PriorityLevel, Validators.required],
  });

  readonly mapZones = computed<CivicMapZone[]>(() => toMapZones(this.jurisdictions()));

  ngOnInit(): void {
    this.api.getCategories().subscribe({
      next: (res) => {
        this.categories.set(res.categories);
        if (res.categories.length > 0) {
          this.form.patchValue({ categoryId: res.categories[0].id });
        }
      },
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'Unable to load categories from backend.')),
    });
    this.api.getJurisdictions().subscribe({
      next: (res) => this.jurisdictions.set(res.jurisdictions),
      error: () => {},
    });
  }

  onMapPick(coords: { lat: number; lng: number }): void {
    this.form.patchValue({ latitude: coords.lat, longitude: coords.lng });
  }

  selectWardCenter(j: Jurisdiction): void {
    this.form.patchValue({ latitude: j.centerLat, longitude: j.centerLng });
  }

  runAiTriage(): void {
    const { title, description } = this.form.getRawValue();
    if (title.trim().length < 4) {
      this.errorMsg.set('Enter at least 4 characters in the issue title before requesting AI triage.');
      return;
    }
    this.errorMsg.set('');
    this.aiLoading.set(true);
    this.api.classifyComplaintAi(title, description).subscribe({
      next: (res) => {
        this.aiSuggestion.set(res);
        this.aiLoading.set(false);
      },
      error: (err) => {
        this.errorMsg.set(extractApiErrorMessage(err, 'AI triage unavailable.'));
        this.aiLoading.set(false);
      },
    });
  }

  applyAiSuggestion(): void {
    const ai = this.aiSuggestion();
    if (!ai) return;
    const cat = this.categories().find((c) => c.code === ai.suggestedCategoryCode);
    this.form.patchValue({
      categoryId: cat ? cat.id : this.form.controls.categoryId.value,
      priority: ai.suggestedPriority,
    });
  }

  checkDuplicates(): void {
    const v = this.form.getRawValue();
    if (!v.title.trim()) return;
    this.api
      .checkDuplicates({
        title: v.title,
        description: v.description,
        categoryId: v.categoryId,
        latitude: v.latitude,
        longitude: v.longitude,
      })
      .subscribe({
        next: (res) => this.duplicates.set(res.potentialDuplicates),
        error: () => {},
      });
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) return;
    this.api.uploadFile(file).subscribe({
      next: (res) => this.uploadedFiles.update((prev) => [...prev, res].slice(0, 4)),
      error: (err) => this.errorMsg.set(extractApiErrorMessage(err, 'File upload failed.')),
    });
  }

  submit(): void {
    if (this.form.invalid) return;
    this.submitting.set(true);
    this.errorMsg.set('');
    const payload = {
      ...this.form.getRawValue(),
      attachmentFiles: this.uploadedFiles().map((f) => ({
        fileName: f.fileName,
        originalName: f.originalName,
        mimeType: f.mimeType,
        sizeBytes: f.sizeBytes,
      })),
    };
    this.api.createComplaint(payload).subscribe({
      next: (res) => {
        this.receipt.set(res);
        this.submitting.set(false);
      },
      error: (err) => {
        this.errorMsg.set(extractApiErrorMessage(err, 'Failed to submit complaint.'));
        this.submitting.set(false);
      },
    });
  }

  resetForm(): void {
    this.receipt.set(null);
    this.uploadedFiles.set([]);
    this.aiSuggestion.set(null);
    this.duplicates.set([]);
    this.form.patchValue({ title: '', description: '', addressText: '' });
  }
}
