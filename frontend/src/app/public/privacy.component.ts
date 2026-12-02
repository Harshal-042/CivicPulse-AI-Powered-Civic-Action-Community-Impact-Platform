import { Component } from '@angular/core';

@Component({
  selector: 'cp-privacy',
  standalone: true,
  template: `
    <div class="mx-auto max-w-4xl px-4 py-12 sm:px-6 space-y-6">
      <div class="border-b border-[#D9E1E5] pb-4">
        <span class="text-xs font-bold uppercase tracking-wider text-[#147D78]">Data Protection &amp; Transparency</span>
        <h1 class="mt-1 font-heading text-3xl font-bold text-[#142B3B]">CivicPulse Privacy &amp; Location Protection Policy</h1>
      </div>
      <div class="rounded-lg border border-[#D9E1E5] bg-white p-6 space-y-4 text-sm text-[#52616E] leading-relaxed">
        <p><strong class="text-[#142B3B]">AnimalCare Coordinate Masking:</strong> Public APIs and pages omit exact street addresses, GPS coordinates, and reporter IDs for AnimalCare cases. Only approximate Maharashtra ward zones are displayed publicly.</p>
        <p><strong class="text-[#142B3B]">In-Memory JWT Security:</strong> Access tokens issued by Spring Security are stored strictly in browser application memory and are never persisted in localStorage.</p>
        <p><strong class="text-[#142B3B]">Uploaded Media Hygiene:</strong> Evidence uploads are restricted server-side to validated JPG, PNG, WEBP, and PDF files up to 5 MB with UUID filenames.</p>
        <p><strong class="text-[#142B3B]">Sample Demonstration Disclosure:</strong> Pre-loaded Indian complaints, rescue cases, trusts marked <code class="font-mono">(Demo)</code>, and impact stories are illustrative sample records for workflow verification.</p>
      </div>
    </div>
  `,
})
export class PrivacyComponent {}
