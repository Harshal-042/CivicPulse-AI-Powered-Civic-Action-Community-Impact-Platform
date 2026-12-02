import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'cp-about',
  standalone: true,
  imports: [RouterLink],
  template: `
    <div class="mx-auto max-w-4xl px-4 py-12 sm:px-6 space-y-8">
      <div class="space-y-3 border-b border-[#D9E1E5] pb-6">
        <span class="text-xs font-bold uppercase tracking-wider text-[#147D78]">About CivicPulse India</span>
        <h1 class="font-heading text-3xl sm:text-4xl font-bold text-[#142B3B]">Civic Accountability Backed by Deterministic Engineering</h1>
        <p class="text-base text-[#52616E] leading-relaxed">
          CivicPulse is designed for Indian municipal corporations, ward offices, citizen volunteers, and rescue trusts—replacing fragmented complaint helplines with transparent, auditable accountability.
        </p>
      </div>

      <div class="grid gap-6 sm:grid-cols-2">
        <div class="rounded-lg border border-[#D9E1E5] bg-white p-6 space-y-2">
          <h2 class="font-heading text-lg font-bold text-[#142B3B]">Java 21, Spring Boot &amp; PostGIS Core</h2>
          <p class="text-sm text-[#52616E] leading-relaxed">
            Built with Spring Boot 3.5, Spring Security JWT + BCrypt, Flyway-versioned PostgreSQL + PostGIS spatial containment across Maharashtra wards, and an Angular standalone frontend.
          </p>
        </div>
        <div class="rounded-lg border border-[#D9E1E5] bg-white p-6 space-y-2">
          <h2 class="font-heading text-lg font-bold text-[#142B3B]">AI as Advisory, Never Authority</h2>
          <p class="text-sm text-[#52616E] leading-relaxed">
            Google Gemini triage suggestions accelerate classification and duplicate detection with deterministic fallbacks when offline—while municipal routing rules and ward supervisors retain final authority.
          </p>
        </div>
      </div>

      <div class="rounded-lg border border-[#D9E1E5] bg-white p-6 flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
        <div>
          <h3 class="font-heading text-base font-bold text-[#142B3B]">Explore Live Governance Architecture</h3>
          <p class="text-sm text-[#52616E]">See how Maharashtra ward routing, SLA monitors, INR repair budgets, and AnimalCare masking operate end to end.</p>
        </div>
        <a routerLink="/how-it-works" class="rounded-md bg-[#142B3B] px-4 py-2 text-sm font-semibold text-white hover:bg-[#1E3B4F] transition-colors shrink-0">How It Works</a>
      </div>
    </div>
  `,
})
export class AboutComponent {}
