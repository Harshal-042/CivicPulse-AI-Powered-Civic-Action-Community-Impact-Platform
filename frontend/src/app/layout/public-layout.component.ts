import { Component, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { LucideAngularModule, Menu, ShieldCheck, X } from 'lucide-angular';
import { AuthService } from '../core/auth/auth.service';

@Component({
  selector: 'cp-public-layout',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, LucideAngularModule],
  template: `
    <div class="min-h-screen flex flex-col bg-[#F7F7F3] text-[#111827]">
      <header class="sticky top-0 z-40 border-b border-[#D9E1E5] bg-white/95 backdrop-blur-sm">
        <div class="mx-auto flex h-16 max-w-7xl items-center justify-between gap-6 px-4 sm:px-6 lg:px-8">
          <a routerLink="/" class="flex items-center gap-2.5 shrink-0 font-heading font-bold text-[#142B3B] tracking-tight">
            <span class="flex h-8 w-8 items-center justify-center rounded-md bg-[#142B3B] text-white">
              <lucide-icon [img]="ShieldIcon" class="h-4 w-4 text-[#5EEAD4]" />
            </span>
            <span class="flex items-baseline gap-1.5 whitespace-nowrap">
              <span class="text-lg">CivicPulse</span>
              <span class="hidden sm:inline text-xs font-semibold uppercase tracking-wider text-[#147D78]">India</span>
            </span>
          </a>

          <nav aria-label="Primary navigation" class="hidden md:flex items-center gap-8 text-sm font-medium text-[#334155]">
            <a
              routerLink="/issues"
              routerLinkActive="text-[#142B3B] font-semibold border-b-2 border-[#147D78]"
              class="whitespace-nowrap py-5 border-b-2 border-transparent hover:text-[#142B3B] transition-colors duration-150"
            >
              Issues
            </a>
            <a
              routerLink="/campaigns"
              routerLinkActive="text-[#142B3B] font-semibold border-b-2 border-[#147D78]"
              class="whitespace-nowrap py-5 border-b-2 border-transparent hover:text-[#142B3B] transition-colors duration-150"
            >
              Campaigns
            </a>
            <a
              routerLink="/animalcare"
              routerLinkActive="text-[#142B3B] font-semibold border-b-2 border-[#147D78]"
              class="whitespace-nowrap py-5 border-b-2 border-transparent hover:text-[#142B3B] transition-colors duration-150"
            >
              AnimalCare
            </a>
            <a
              routerLink="/organizations"
              routerLinkActive="text-[#142B3B] font-semibold border-b-2 border-[#147D78]"
              class="whitespace-nowrap py-5 border-b-2 border-transparent hover:text-[#142B3B] transition-colors duration-150"
            >
              Organizations
            </a>
            <a
              routerLink="/impact"
              routerLinkActive="text-[#142B3B] font-semibold border-b-2 border-[#147D78]"
              class="whitespace-nowrap py-5 border-b-2 border-transparent hover:text-[#142B3B] transition-colors duration-150"
            >
              Impact
            </a>
          </nav>

          <div class="flex items-center gap-3 shrink-0">
            @if (auth.isAuthenticated()) {
              <a
                routerLink="/app/dashboard"
                class="hidden sm:inline-flex items-center whitespace-nowrap rounded-md bg-[#147D78] px-4 py-2 text-sm font-semibold text-white hover:bg-[#0F6460] transition-colors duration-150"
              >
                Open Workspace
              </a>
            } @else {
              <a
                routerLink="/login"
                class="hidden sm:inline-flex items-center whitespace-nowrap rounded-md bg-[#142B3B] px-4 py-2 text-sm font-semibold text-white hover:bg-[#1E3B4F] transition-colors duration-150"
              >
                Sign In
              </a>
            }

            <button
              type="button"
              (click)="mobileOpen.set(!mobileOpen())"
              class="md:hidden inline-flex items-center justify-center rounded-md border border-[#D9E1E5] p-2 text-[#142B3B]"
              aria-label="Toggle navigation"
            >
              <lucide-icon [img]="mobileOpen() ? CloseIcon : MenuIcon" class="h-5 w-5" />
            </button>
          </div>
        </div>

        @if (mobileOpen()) {
          <div class="md:hidden border-t border-[#D9E1E5] bg-white px-4 py-4 space-y-1 text-sm font-medium">
            <a routerLink="/issues" (click)="mobileOpen.set(false)" class="block rounded-md px-2 py-2 text-[#142B3B] hover:bg-[#F7F7F3]">Issues</a>
            <a routerLink="/campaigns" (click)="mobileOpen.set(false)" class="block rounded-md px-2 py-2 text-[#142B3B] hover:bg-[#F7F7F3]">Campaigns</a>
            <a routerLink="/animalcare" (click)="mobileOpen.set(false)" class="block rounded-md px-2 py-2 text-[#142B3B] hover:bg-[#F7F7F3]">AnimalCare</a>
            <a routerLink="/organizations" (click)="mobileOpen.set(false)" class="block rounded-md px-2 py-2 text-[#142B3B] hover:bg-[#F7F7F3]">Organizations</a>
            <a routerLink="/impact" (click)="mobileOpen.set(false)" class="block rounded-md px-2 py-2 text-[#142B3B] hover:bg-[#F7F7F3]">Impact</a>
            <div class="pt-3 border-t border-[#E2E8F0]">
              @if (auth.isAuthenticated()) {
                <a routerLink="/app/dashboard" (click)="mobileOpen.set(false)" class="block rounded-md bg-[#147D78] px-4 py-2.5 text-center font-semibold text-white">Open Workspace</a>
              } @else {
                <a routerLink="/login" (click)="mobileOpen.set(false)" class="block rounded-md bg-[#142B3B] px-4 py-2.5 text-center font-semibold text-white">Sign In</a>
              }
            </div>
          </div>
        }
      </header>

      <main class="flex-1">
        <router-outlet />
      </main>

      <footer class="border-t border-[#D9E1E5] bg-[#142B3B] text-slate-300">
        <div class="mx-auto max-w-7xl px-4 py-12 sm:px-6 lg:px-8">
          <div class="grid gap-8 md:grid-cols-4">
            <div class="md:col-span-2 space-y-3">
              <div class="flex items-center gap-2 font-heading text-lg font-bold text-white">
                <lucide-icon [img]="ShieldIcon" class="h-5 w-5 text-[#5EEAD4]" />
                <span>CivicPulse India</span>
              </div>
              <p class="max-w-md text-sm leading-relaxed text-slate-300">
                Report problems. Coordinate action. Prove impact. Built for Maharashtra municipal corridors
                across Pune, Mumbai, Nashik, Yeola, Nagpur, and Chhatrapati Sambhajinagar.
              </p>
              <p class="text-xs text-slate-400">
                Demonstration Notice: Seeded departments, wards, NGOs, and field records are sample evaluation data labeled in PostgreSQL.
              </p>
            </div>
            <div>
              <h3 class="font-heading text-xs font-semibold uppercase tracking-wider text-slate-400">Civic Modules</h3>
              <ul class="mt-3 space-y-2 text-sm">
                <li><a routerLink="/issues" class="hover:text-white transition-colors">Public Issue Explorer</a></li>
                <li><a routerLink="/campaigns" class="hover:text-white transition-colors">Green Campaigns</a></li>
                <li><a routerLink="/animalcare" class="hover:text-white transition-colors">AnimalCare PrivacyZones</a></li>
                <li><a routerLink="/organizations" class="hover:text-white transition-colors">Partner NGOs (Demo)</a></li>
                <li><a routerLink="/impact" class="hover:text-white transition-colors">Verified Impact Ledger</a></li>
              </ul>
            </div>
            <div>
              <h3 class="font-heading text-xs font-semibold uppercase tracking-wider text-slate-400">Governance</h3>
              <ul class="mt-3 space-y-2 text-sm">
                <li><a routerLink="/about" class="hover:text-white transition-colors">About CivicPulse</a></li>
                <li><a routerLink="/how-it-works" class="hover:text-white transition-colors">Hybrid Routing &amp; SLA</a></li>
                <li><a routerLink="/contact" class="hover:text-white transition-colors">Municipal Onboarding</a></li>
                <li><a routerLink="/privacy" class="hover:text-white transition-colors">Privacy &amp; Masking Policy</a></li>
                <li><a routerLink="/terms" class="hover:text-white transition-colors">Terms of Participation</a></li>
              </ul>
            </div>
          </div>
          <div class="mt-10 border-t border-slate-700/70 pt-6 flex flex-col sm:flex-row justify-between gap-3 text-xs text-slate-400">
            <span>CivicPulse Java Full-Stack Architecture (Angular 19 · Spring Boot 3.5 · PostgreSQL/PostGIS)</span>
            <span>All monetary estimates shown in INR (₹) · CommunityAid handles ₹0 cash</span>
          </div>
        </div>
      </footer>
    </div>
  `,
})
export class PublicLayoutComponent {
  readonly auth = inject(AuthService);
  readonly mobileOpen = signal(false);

  readonly ShieldIcon = ShieldCheck;
  readonly MenuIcon = Menu;
  readonly CloseIcon = X;
}
