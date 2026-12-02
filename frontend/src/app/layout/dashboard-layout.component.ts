import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { MatTooltipModule } from '@angular/material/tooltip';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import {
  Bell,
  Building2,
  ClipboardList,
  HandHelping,
  HeartPulse,
  LayoutDashboard,
  LogOut,
  LucideAngularModule,
  MapPinPlus,
  Menu,
  Settings,
  ShieldCheck,
  Trees,
  UserCircle,
  X,
} from 'lucide-angular';
import { AuthService } from '../core/auth/auth.service';
import { ApiService } from '../core/services/api.service';
import { NotificationItem, UserRole } from '../core/models/civic.models';

interface NavLinkItem {
  label: string;
  route: string;
  icon: any;
  roles: UserRole[];
}

@Component({
  selector: 'cp-dashboard-layout',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, LucideAngularModule, MatTooltipModule, DatePipe],
  template: `
    <div class="min-h-screen flex bg-[#F7F7F3] text-[#111827]">
      <!-- Sidebar (Desktop) -->
      <aside class="hidden lg:flex lg:w-64 lg:flex-col shrink-0 border-r border-[#D9E1E5] bg-[#142B3B] text-slate-200">
        <div class="flex h-16 items-center justify-between px-5 border-b border-slate-700/60">
          <a routerLink="/" class="flex items-center gap-2.5 font-heading font-bold text-white">
            <span class="flex h-8 w-8 items-center justify-center rounded-md bg-[#147D78]">
              <lucide-icon [img]="ShieldIcon" class="h-4 w-4 text-white" />
            </span>
            <span class="flex items-baseline gap-1.5">
              <span>CivicPulse</span>
              <span class="text-[10px] font-semibold uppercase tracking-wider text-[#5EEAD4]">IN</span>
            </span>
          </a>
        </div>

        <div class="px-4 py-4 border-b border-slate-700/60">
          <div class="text-[11px] font-semibold uppercase tracking-wider text-slate-400">Signed-In Account</div>
          <div class="mt-1 text-sm font-semibold text-white truncate">{{ auth.user()?.fullName }}</div>
          <div class="mt-0.5 text-xs text-[#5EEAD4] font-mono truncate">{{ auth.role()?.replaceAll('_', ' ') }}</div>
        </div>

        <nav aria-label="Workspace navigation" class="flex-1 overflow-y-auto px-3 py-4 space-y-1">
          @for (item of visibleNav(); track item.route) {
            <a
              [routerLink]="item.route"
              routerLinkActive="bg-[#147D78] text-white font-semibold"
              class="flex items-center gap-3 rounded-md px-3 py-2.5 text-sm text-slate-200 hover:bg-white/10 transition-colors duration-150"
            >
              <lucide-icon [img]="item.icon" class="h-4 w-4 shrink-0" />
              <span class="truncate">{{ item.label }}</span>
            </a>
          }
        </nav>

        <div class="border-t border-slate-700/60 p-3 space-y-1">
          <a routerLink="/" class="block rounded-md px-3 py-2 text-xs text-slate-300 hover:bg-white/10 transition-colors">
            &larr; Public Civic Portal
          </a>
          <button
            type="button"
            (click)="auth.logout()"
            class="w-full flex items-center gap-2.5 rounded-md px-3 py-2 text-sm text-red-300 hover:bg-red-500/15 transition-colors"
          >
            <lucide-icon [img]="LogoutIcon" class="h-4 w-4" />
            <span>Sign Out</span>
          </button>
        </div>
      </aside>

      <!-- Main Column -->
      <div class="flex-1 flex flex-col min-w-0">
        <header class="sticky top-0 z-30 flex h-16 items-center justify-between gap-4 border-b border-[#D9E1E5] bg-white px-4 sm:px-6">
          <div class="flex items-center gap-3 min-w-0">
            <button
              type="button"
              (click)="mobileNavOpen.set(true)"
              class="lg:hidden rounded-md border border-[#D9E1E5] p-2 text-[#142B3B]"
              aria-label="Open workspace menu"
            >
              <lucide-icon [img]="MenuIcon" class="h-5 w-5" />
            </button>
            <div class="min-w-0">
              <div class="text-[11px] font-semibold uppercase tracking-wider text-[#52616E]">Maharashtra Civic Workspace (Demo)</div>
              <div class="font-heading text-sm font-bold text-[#142B3B] truncate">
                {{ auth.user()?.fullName }} &middot; {{ auth.role()?.replaceAll('_', ' ') }}
              </div>
            </div>
          </div>

          <div class="relative flex items-center gap-3 shrink-0">
            <button
              type="button"
              (click)="toggleNotifications()"
              matTooltip="View role-scoped alerts and SLA notices"
              class="relative inline-flex items-center gap-2 rounded-md border border-[#D9E1E5] bg-white px-3 py-1.5 text-sm font-medium text-[#142B3B] hover:bg-[#F7F7F3] transition-colors"
            >
              <lucide-icon [img]="BellIcon" class="h-4 w-4" />
              <span class="hidden sm:inline">Alerts</span>
              @if (unreadCount() > 0) {
                <span class="rounded-sm bg-[#147D78] px-1.5 py-0.5 text-[11px] font-bold text-white tabular-nums">
                  {{ unreadCount() }}
                </span>
              }
            </button>

            @if (notifOpen()) {
              <div class="absolute right-0 top-12 z-50 w-80 sm:w-96 rounded-lg border border-[#D9E1E5] bg-white shadow-lg">
                <div class="flex items-center justify-between border-b border-[#D9E1E5] px-4 py-3">
                  <span class="font-heading text-sm font-bold text-[#142B3B]">Notifications</span>
                  <button type="button" (click)="markAllRead()" class="text-xs font-semibold text-[#147D78] hover:underline">
                    Mark all read
                  </button>
                </div>
                <div class="max-h-80 overflow-y-auto divide-y divide-[#E2E8F0]">
                  @for (n of notifications(); track n.id) {
                    <div
                      (click)="markRead(n)"
                      [class.bg-[#F7F7F3]]="!n.read"
                      class="cursor-pointer px-4 py-3 hover:bg-slate-50 transition-colors"
                    >
                      <div class="flex items-center justify-between gap-2">
                        <span class="text-xs font-semibold text-[#142B3B]">{{ n.title }}</span>
                        @if (!n.read) {
                          <span class="text-[10px] font-bold uppercase text-[#147D78]">New</span>
                        }
                      </div>
                      <p class="mt-1 text-xs text-[#52616E]">{{ n.message }}</p>
                      <div class="mt-1 text-[10px] text-slate-400">{{ n.createdAt | date: 'short' }}</div>
                    </div>
                  } @empty {
                    <div class="px-4 py-6 text-center text-xs text-[#52616E]">No notifications recorded yet.</div>
                  }
                </div>
              </div>
            }
          </div>
        </header>

        <main class="flex-1 p-4 sm:p-6 lg:p-8 max-w-7xl w-full mx-auto">
          <router-outlet />
        </main>
      </div>

      <!-- Mobile Drawer -->
      @if (mobileNavOpen()) {
        <div class="fixed inset-0 z-50 flex lg:hidden">
          <div class="fixed inset-0 bg-black/40" (click)="mobileNavOpen.set(false)"></div>
          <div class="relative w-72 bg-[#142B3B] text-white flex flex-col h-full p-4">
            <div class="flex items-center justify-between pb-4 border-b border-slate-700">
              <span class="font-heading font-bold">CivicPulse India</span>
              <button type="button" (click)="mobileNavOpen.set(false)" class="p-1 text-slate-300" aria-label="Close menu">
                <lucide-icon [img]="CloseIcon" class="h-5 w-5" />
              </button>
            </div>
            <nav class="flex-1 overflow-y-auto py-4 space-y-1">
              @for (item of visibleNav(); track item.route) {
                <a
                  [routerLink]="item.route"
                  (click)="mobileNavOpen.set(false)"
                  routerLinkActive="bg-[#147D78] text-white font-semibold"
                  class="flex items-center gap-3 rounded-md px-3 py-2.5 text-sm text-slate-200"
                >
                  <lucide-icon [img]="item.icon" class="h-4 w-4" />
                  <span>{{ item.label }}</span>
                </a>
              }
            </nav>
            <button
              type="button"
              (click)="auth.logout()"
              class="flex items-center gap-2 rounded-md px-3 py-2.5 text-sm text-red-300 border-t border-slate-700"
            >
              <lucide-icon [img]="LogoutIcon" class="h-4 w-4" />
              <span>Sign Out</span>
            </button>
          </div>
        </div>
      }
    </div>
  `,
})
export class DashboardLayoutComponent implements OnInit {
  readonly auth = inject(AuthService);
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);

  readonly mobileNavOpen = signal(false);
  readonly notifOpen = signal(false);
  readonly notifications = signal<NotificationItem[]>([]);
  readonly unreadCount = signal(0);

  readonly ShieldIcon = ShieldCheck;
  readonly MenuIcon = Menu;
  readonly CloseIcon = X;
  readonly BellIcon = Bell;
  readonly LogoutIcon = LogOut;

  private readonly navItems: NavLinkItem[] = [
    {
      label: 'Overview',
      route: '/app/dashboard',
      icon: LayoutDashboard,
      roles: ['CITIZEN', 'VOLUNTEER', 'ORGANIZATION_MEMBER', 'DEPARTMENT_OFFICER', 'SUPERVISOR', 'ADMIN'],
    },
    {
      label: 'Report Civic Issue',
      route: '/app/report',
      icon: MapPinPlus,
      roles: ['CITIZEN', 'VOLUNTEER', 'ORGANIZATION_MEMBER', 'DEPARTMENT_OFFICER', 'SUPERVISOR', 'ADMIN'],
    },
    {
      label: 'Complaints & Triage',
      route: '/app/complaints',
      icon: ClipboardList,
      roles: ['CITIZEN', 'VOLUNTEER', 'ORGANIZATION_MEMBER', 'DEPARTMENT_OFFICER', 'SUPERVISOR', 'ADMIN'],
    },
    {
      label: 'AnimalCare Rescue',
      route: '/app/animalcare',
      icon: HeartPulse,
      roles: ['CITIZEN', 'VOLUNTEER', 'ORGANIZATION_MEMBER', 'ADMIN'],
    },
    {
      label: 'Green Campaigns',
      route: '/app/campaigns',
      icon: Trees,
      roles: ['CITIZEN', 'VOLUNTEER', 'ORGANIZATION_MEMBER', 'ADMIN'],
    },
    {
      label: 'CommunityAid',
      route: '/app/communityaid',
      icon: HandHelping,
      roles: ['CITIZEN', 'VOLUNTEER', 'ORGANIZATION_MEMBER', 'ADMIN'],
    },
    {
      label: 'Organization Portal',
      route: '/app/organization',
      icon: Building2,
      roles: ['ORGANIZATION_MEMBER', 'ADMIN'],
    },
    {
      label: 'Admin & Governance',
      route: '/app/admin',
      icon: Settings,
      roles: ['DEPARTMENT_OFFICER', 'SUPERVISOR', 'ADMIN'],
    },
    {
      label: 'Profile & Alerts',
      route: '/app/profile',
      icon: UserCircle,
      roles: ['CITIZEN', 'VOLUNTEER', 'ORGANIZATION_MEMBER', 'DEPARTMENT_OFFICER', 'SUPERVISOR', 'ADMIN'],
    },
  ];

  readonly visibleNav = computed(() => {
    const role = this.auth.role();
    if (!role) return [];
    return this.navItems.filter((item) => item.roles.includes(role));
  });

  ngOnInit(): void {
    this.refreshNotifications();
  }

  refreshNotifications(): void {
    this.api.getNotifications().subscribe({
      next: (res) => {
        this.notifications.set(res.notifications);
        this.unreadCount.set(res.unreadCount);
      },
      error: () => {},
    });
  }

  toggleNotifications(): void {
    const next = !this.notifOpen();
    this.notifOpen.set(next);
    if (next) this.refreshNotifications();
  }

  markRead(item: NotificationItem): void {
    if (!item.read) {
      this.api.markNotificationRead(item.id).subscribe({
        next: () => this.refreshNotifications(),
        error: () => {},
      });
    }
    this.notifOpen.set(false);
    const route = this.resolveNotificationRoute(item);
    if (route) {
      void this.router.navigate([route]);
    }
  }

  private resolveNotificationRoute(item: NotificationItem): string | null {
    switch (item.referenceType) {
      case 'complaint':
        return '/app/complaints';
      case 'animal_case':
        return this.auth.hasAnyRole(['CITIZEN', 'VOLUNTEER', 'ORGANIZATION_MEMBER', 'ADMIN']) ? '/app/animalcare' : null;
      case 'campaign':
        return this.auth.hasAnyRole(['CITIZEN', 'VOLUNTEER', 'ORGANIZATION_MEMBER', 'ADMIN']) ? '/app/campaigns' : null;
      case 'organization':
        return this.auth.role() === 'ADMIN' ? '/app/admin' : '/app/organization';
      default:
        return null;
    }
  }

  markAllRead(): void {
    this.api.markAllNotificationsRead().subscribe({
      next: () => this.refreshNotifications(),
      error: () => {},
    });
  }
}
