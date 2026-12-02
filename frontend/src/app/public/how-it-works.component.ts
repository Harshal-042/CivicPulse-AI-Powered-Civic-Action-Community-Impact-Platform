import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'cp-how-it-works',
  standalone: true,
  imports: [RouterLink],
  template: `
    <div class="mx-auto max-w-5xl px-4 py-12 sm:px-6 space-y-8">
      <div class="border-b border-[#D9E1E5] pb-5">
        <span class="text-xs font-bold uppercase tracking-wider text-[#147D78]">Platform Architecture &amp; Workflows</span>
        <h1 class="mt-1 font-heading text-3xl font-bold text-[#142B3B]">How Hybrid Routing &amp; Accountability Work</h1>
        <p class="mt-1 text-sm text-[#52616E]">
          Deterministic municipal dispatch across Pune, Mumbai, Nashik, Yeola, Nagpur, and Chhatrapati Sambhajinagar.
        </p>
      </div>

      <div class="space-y-4">
        <div class="rounded-lg border border-[#D9E1E5] bg-white p-6 space-y-2">
          <h2 class="font-heading text-lg font-bold text-[#142B3B]">1. Spatial Containment + Department Rule Lookup</h2>
          <p class="text-sm text-[#52616E] leading-relaxed">
            When a resident pins an issue on the Leaflet OpenStreetMap canvas, the Spring Boot backend resolves the
            municipal ward boundary (e.g., PMC, BMC, NMC, or Yeola Municipal Council), matches category + ward routing rules across Water Supply, Road Maintenance, Sanitation, and Street Lighting departments, computes an SLA deadline, and logs an immutable entry in <code class="font-mono">routing_history</code>.
          </p>
        </div>
        <div class="rounded-lg border border-[#D9E1E5] bg-white p-6 space-y-2">
          <h2 class="font-heading text-lg font-bold text-[#142B3B]">2. Manual Triage Safety Net</h2>
          <p class="text-sm text-[#52616E] leading-relaxed">
            Unmapped categories (such as <em>Other Civic Infrastructure</em>) or out-of-bounds pins automatically enter
            <code class="font-mono">UNDER_REVIEW</code> with <code class="font-mono">needsTriage=true</code> so Ward Supervisors can inspect and assign accurately without silent misrouting.
          </p>
        </div>
        <div class="rounded-lg border border-[#D9E1E5] bg-white p-6 space-y-2">
          <h2 class="font-heading text-lg font-bold text-[#142B3B]">3. Two-Stage Closure &amp; Citizen Reopen Rights</h2>
          <p class="text-sm text-[#52616E] leading-relaxed">
            Department officers move assigned issues to <code class="font-mono">RESOLVED</code> with completion notes, work estimates in INR (&#8377;), and site evidence.
            Only Supervisors or Administrators can transition a ticket to <code class="font-mono">CLOSED</code>, and the reporting citizen retains reopen rights if the field fix is incomplete.
          </p>
        </div>
      </div>

      <div class="flex flex-wrap gap-3">
        <a routerLink="/issues" class="rounded-md bg-[#147D78] px-5 py-2.5 text-sm font-semibold text-white hover:bg-[#0F6460] transition-colors">Explore Live Issues</a>
        <a routerLink="/login" class="rounded-md border border-[#D9E1E5] bg-white px-5 py-2.5 text-sm font-semibold text-[#142B3B] hover:bg-[#F7F7F3] transition-colors">Sign In to Test Workflows</a>
      </div>
    </div>
  `,
})
export class HowItWorksComponent {}
