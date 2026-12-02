import { Component } from '@angular/core';

@Component({
  selector: 'cp-terms',
  standalone: true,
  template: `
    <div class="mx-auto max-w-4xl px-4 py-12 sm:px-6 space-y-6">
      <div class="border-b border-[#D9E1E5] pb-4">
        <span class="text-xs font-bold uppercase tracking-wider text-[#147D78]">Governance Rules</span>
        <h1 class="mt-1 font-heading text-3xl font-bold text-[#142B3B]">Terms of Civic Participation</h1>
      </div>
      <div class="rounded-lg border border-[#D9E1E5] bg-white p-6 space-y-4 text-sm text-[#52616E] leading-relaxed">
        <p><strong class="text-[#142B3B]">Good-Faith Reporting:</strong> Citizens and volunteers agree to submit accurate municipal observations and non-fabricated field evidence.</p>
        <p><strong class="text-[#142B3B]">Non-Cash CommunityAid Rule (&#8377;0 Cash):</strong> CommunityAid strictly coordinates physical equipment, veterinary supplies, transport, and volunteer hours. Monetary donations or UPI/cash solicitation are prohibited.</p>
        <p><strong class="text-[#142B3B]">Non-Diagnostic AnimalCare Notice:</strong> AI triage notes are advisory intake aids and never constitute veterinary medical advice.</p>
      </div>
    </div>
  `,
})
export class TermsComponent {}
