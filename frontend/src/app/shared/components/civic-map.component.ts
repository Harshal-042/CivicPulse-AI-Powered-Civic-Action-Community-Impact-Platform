import {
  AfterViewInit,
  Component,
  ElementRef,
  EventEmitter,
  Input,
  OnChanges,
  OnDestroy,
  Output,
  SimpleChanges,
  ViewChild,
} from '@angular/core';
import * as L from 'leaflet';

export interface CivicMapMarker {
  id?: string | number;
  lat: number;
  lng: number;
  title: string;
  subtitle?: string;
  badge?: string;
  kind: 'issue' | 'campaign' | 'story' | 'animal-zone' | 'selected';
}

export interface CivicMapZone {
  code: string;
  name: string;
  centerLat: number;
  centerLng: number;
  radiusKm: number;
}

@Component({
  selector: 'cp-civic-map',
  standalone: true,
  template: `
    <div class="relative w-full overflow-hidden rounded-lg border border-[#D9E1E5] bg-[#E8EEF1]">
      <div #mapHost [style.height]="height" class="w-full"></div>
    </div>
  `,
})
export class CivicMapComponent implements AfterViewInit, OnChanges, OnDestroy {
  @ViewChild('mapHost', { static: true }) mapHost!: ElementRef<HTMLDivElement>;

  @Input() centerLat = 19.65;
  @Input() centerLng = 75.35;
  @Input() zoom = 6;
  @Input() height = '360px';
  @Input() interactivePick = false;
  @Input() markers: CivicMapMarker[] = [];
  @Input() zones: CivicMapZone[] = [];

  @Output() coordinateSelected = new EventEmitter<{ lat: number; lng: number }>();

  private map?: L.Map;
  private markerLayer?: L.LayerGroup;
  private zoneLayer?: L.LayerGroup;
  private pickMarker?: L.CircleMarker;

  ngAfterViewInit(): void {
    this.map = L.map(this.mapHost.nativeElement, {
      center: [this.centerLat, this.centerLng],
      zoom: this.zoom,
      scrollWheelZoom: false,
    });

    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      maxZoom: 19,
      attribution: '&copy; OpenStreetMap contributors',
    }).addTo(this.map);

    this.zoneLayer = L.layerGroup().addTo(this.map);
    this.markerLayer = L.layerGroup().addTo(this.map);

    if (this.interactivePick) {
      this.map.on('click', (ev: L.LeafletMouseEvent) => {
        const lat = Math.round(ev.latlng.lat * 100000) / 100000;
        const lng = Math.round(ev.latlng.lng * 100000) / 100000;
        this.renderPickMarker(lat, lng);
        this.coordinateSelected.emit({ lat, lng });
      });
    }

    this.renderZones();
    this.renderMarkers();
    setTimeout(() => this.map?.invalidateSize(), 150);
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (!this.map) return;
    if (changes['zones']) this.renderZones();
    if (changes['markers']) this.renderMarkers();
    if (changes['centerLat'] || changes['centerLng'] || changes['zoom']) {
      this.map.setView([this.centerLat, this.centerLng], this.zoom);
      if (this.interactivePick) {
        this.renderPickMarker(this.centerLat, this.centerLng);
      }
    }
  }

  ngOnDestroy(): void {
    this.map?.remove();
  }

  private renderPickMarker(lat: number, lng: number): void {
    if (!this.map) return;
    const popupHtml = `Selected Pin<br/>${lat.toFixed(5)}, ${lng.toFixed(5)}`;
    if (this.pickMarker) {
      this.pickMarker.setLatLng([lat, lng]).setPopupContent(popupHtml);
    } else {
      this.pickMarker = L.circleMarker([lat, lng], {
        radius: 9,
        color: '#142B3B',
        weight: 3,
        fillColor: '#147D78',
        fillOpacity: 0.9,
      })
        .bindPopup(popupHtml)
        .addTo(this.map);
    }
  }

  private renderZones(): void {
    if (!this.zoneLayer) return;
    this.zoneLayer.clearLayers();
    for (const z of this.zones) {
      L.circle([z.centerLat, z.centerLng], {
        radius: (z.radiusKm || 3.0) * 1000,
        color: '#147D78',
        weight: 1.25,
        opacity: 0.45,
        fillColor: '#147D78',
        fillOpacity: 0.06,
      })
        .bindTooltip(`${z.code}: ${z.name}`)
        .addTo(this.zoneLayer);
    }
  }

  private renderMarkers(): void {
    if (!this.markerLayer) return;
    this.markerLayer.clearLayers();

    for (const m of this.markers) {
      if (typeof m.lat !== 'number' || typeof m.lng !== 'number') continue;
      const style = this.markerStyle(m.kind);
      const circle = L.circleMarker([m.lat, m.lng], style);
      const esc = (s: string) =>
        s.replaceAll('&', '&amp;').replaceAll('<', '&lt;').replaceAll('>', '&gt;');
      const popupHtml = `
        <div style="font-family: DM Sans, sans-serif; min-width: 180px;">
          ${m.badge ? `<div style="font-size: 11px; font-weight: 700; color: #147D78; text-transform: uppercase;">${esc(m.badge)}</div>` : ''}
          <div style="font-size: 13px; font-weight: 600; color: #142B3B; margin-top: 2px;">${esc(m.title)}</div>
          ${m.subtitle ? `<div style="font-size: 12px; color: #52616E; margin-top: 3px;">${esc(m.subtitle)}</div>` : ''}
        </div>
      `;
      circle.bindPopup(popupHtml);
      circle.addTo(this.markerLayer);
    }
  }

  private markerStyle(kind: CivicMapMarker['kind']): L.CircleMarkerOptions {
    switch (kind) {
      case 'issue':
        return { radius: 7, color: '#142B3B', weight: 2, fillColor: '#D97706', fillOpacity: 0.9 };
      case 'campaign':
        return { radius: 8, color: '#142B3B', weight: 2, fillColor: '#245B46', fillOpacity: 0.9 };
      case 'story':
        return { radius: 8, color: '#142B3B', weight: 2, fillColor: '#147D78', fillOpacity: 0.9 };
      case 'animal-zone':
        return { radius: 14, color: '#0369A1', weight: 1.5, dashArray: '4 3', fillColor: '#0284C7', fillOpacity: 0.18 };
      case 'selected':
        return { radius: 9, color: '#142B3B', weight: 3, fillColor: '#147D78', fillOpacity: 0.95 };
    }
  }
}
