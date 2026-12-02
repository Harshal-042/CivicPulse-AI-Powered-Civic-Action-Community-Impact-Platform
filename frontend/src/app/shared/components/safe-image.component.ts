import { Component, Input, signal } from '@angular/core';
import { LucideAngularModule, ImageOff } from 'lucide-angular';

@Component({
  selector: 'cp-safe-image',
  standalone: true,
  imports: [LucideAngularModule],
  template: `
    @if (!failed() && src) {
      <img
        [src]="src"
        [alt]="alt"
        [class]="imgClass"
        (error)="failed.set(true)"
        loading="lazy"
      />
    } @else {
      <div [class]="fallbackClass" class="flex flex-col items-center justify-center bg-gradient-to-br from-[#142B3B] to-[#147D78] text-white/80 p-4 text-center">
        <lucide-icon [img]="ImageOffIcon" class="h-6 w-6 mb-1.5 opacity-80" />
        <span class="text-xs font-medium">{{ alt || 'CivicPulse visual' }}</span>
      </div>
    }
  `,
})
export class SafeImageComponent {
  @Input() src?: string | null;
  @Input() alt = '';
  @Input() imgClass = 'w-full h-full object-cover';
  @Input() fallbackClass = 'w-full h-full';

  readonly ImageOffIcon = ImageOff;
  readonly failed = signal(false);
}
