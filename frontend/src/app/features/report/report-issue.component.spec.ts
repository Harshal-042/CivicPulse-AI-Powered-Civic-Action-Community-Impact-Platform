import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { ReportIssueComponent } from './report-issue.component';

describe('ReportIssueComponent', () => {
  let httpMock: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ReportIssueComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();
    httpMock = TestBed.inject(HttpTestingController);
  });

  it('loads categories & jurisdictions and updates coordinates on map pick', () => {
    const fixture = TestBed.createComponent(ReportIssueComponent);
    const component = fixture.componentInstance;
    fixture.detectChanges();

    httpMock.expectOne('/api/public/categories').flush({
      categories: [{ id: 1, code: 'POTHOLES', name: 'Potholes', description: 'Potholes', defaultPriority: 'HIGH' }],
    });
    httpMock.expectOne('/api/public/jurisdictions').flush({
      jurisdictions: [
        {
          id: 1,
          code: 'WARD-1',
          name: 'Pune · Shivajinagar & Deccan',
          centerLat: 18.5204,
          centerLng: 73.8567,
          radiusKm: 6.5,
          minLat: 18.48,
          maxLat: 18.56,
          minLng: 73.80,
          maxLng: 73.91,
          description: 'Pune Municipal Corporation — Shivajinagar, Deccan & FC Road',
        },
      ],
    });

    component.onMapPick({ lat: 18.521, lng: 73.845 });
    expect(component.form.controls.latitude.value).toBe(18.521);
    expect(component.form.controls.longitude.value).toBe(73.845);
  });
});
