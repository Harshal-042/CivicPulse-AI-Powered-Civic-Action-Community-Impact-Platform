import { Component, Input } from '@angular/core';

@Component({
  selector: 'cp-status-badge',
  standalone: true,
  template: `
    <span [class]="classes" class="inline-flex items-center gap-1.5 rounded-sm border px-2 py-0.5 text-[11px] font-semibold tracking-wide uppercase">
      {{ label }}
    </span>
  `,
})
export class StatusBadgeComponent {
  @Input() value = '';

  get label(): string {
    return (this.value || 'UNKNOWN').replaceAll('_', ' ');
  }

  get classes(): string {
    const v = (this.value || '').toUpperCase();
    if (['RESOLVED', 'CLOSED', 'VERIFIED', 'PUBLISHED', 'CONFIRMED_FULFILLED', 'RESCUED', 'ATTENDED', 'COMPLETED'].includes(v)) {
      return 'border-[#147D78]/30 bg-[#147D78]/10 text-[#0F6460]';
    }
    if (['CRITICAL', 'OVERDUE', 'REJECTED', 'DECLINED', 'CANCELLED'].includes(v)) {
      return 'border-red-300 bg-red-50 text-red-800';
    }
    if (['HIGH', 'UNDER_REVIEW', 'REOPENED', 'PENDING', 'ON_HOLD', 'PARTIALLY_MATCHED', 'ORG_NOTIFIED'].includes(v)) {
      return 'border-amber-300 bg-amber-50 text-amber-900';
    }
    if (['IN_PROGRESS', 'ASSIGNED', 'ACCEPTED', 'RESPONDER_DISPATCHED', 'ACTIVE', 'TRANSFERRED_TO_CLINIC', 'IN_HANDOVER'].includes(v)) {
      return 'border-sky-300 bg-sky-50 text-sky-900';
    }
    return 'border-[#D9E1E5] bg-[#F1F4F6] text-[#334155]';
  }
}
