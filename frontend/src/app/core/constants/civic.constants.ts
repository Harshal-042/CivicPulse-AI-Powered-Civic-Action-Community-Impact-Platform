import { Jurisdiction } from '../models/civic.models';
import { CivicMapZone } from '../../shared/components/civic-map.component';

export const MAHARASHTRA_FALLBACK_WARDS: Array<{ code: string; name: string }> = [
  { code: 'WARD-1', name: 'Pune · Shivajinagar & Deccan' },
  { code: 'WARD-2', name: 'Mumbai · Dadar & Prabhadevi' },
  { code: 'WARD-3', name: 'Nashik · Panchavati & Gangapur' },
  { code: 'WARD-4', name: 'Yeola · Station Road & Town' },
  { code: 'WARD-5', name: 'Nagpur · Dharampeth & Civil Lines' },
  { code: 'WARD-6', name: 'Chhatrapati Sambhajinagar · CIDCO' },
];

export function toMapZones(jurisdictions: Jurisdiction[]): CivicMapZone[] {
  return jurisdictions.map((j) => ({
    code: j.code,
    name: j.name,
    centerLat: j.centerLat,
    centerLng: j.centerLng,
    radiusKm: j.radiusKm,
  }));
}
