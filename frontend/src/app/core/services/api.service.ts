import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  AiStatus,
  AnimalCaseItem,
  AnimalClassification,
  AssignmentHistoryEntry,
  AttachmentRecord,
  CampaignItem,
  ComplaintCategory,
  ComplaintClassification,
  ComplaintItem,
  Department,
  FeedbackRecord,
  FulfillmentItem,
  ImpactStoryItem,
  Jurisdiction,
  NotificationItem,
  OrganizationItem,
  PublicStats,
  ResourceOfferItem,
  ResourceRequestItem,
  RoutingHistoryEntry,
  StatusHistoryEntry,
  UploadedFileResponse,
} from '../models/civic.models';

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);

  // Public Endpoints
  checkBackendHealth(): Observable<{ status: string; service: string }> {
    return this.http.get<{ status: string; service: string }>('/api/health');
  }

  getPublicOverview(): Observable<{ stats: PublicStats; aiStatus: AiStatus }> {
    return this.http.get<{ stats: PublicStats; aiStatus: AiStatus }>('/api/public/overview');
  }

  getCategories(): Observable<{ categories: ComplaintCategory[] }> {
    return this.http.get<{ categories: ComplaintCategory[] }>('/api/public/categories');
  }

  getJurisdictions(): Observable<{ jurisdictions: Jurisdiction[] }> {
    return this.http.get<{ jurisdictions: Jurisdiction[] }>('/api/public/jurisdictions');
  }

  getDepartments(): Observable<{ departments: Department[] }> {
    return this.http.get<{ departments: Department[] }>('/api/public/departments');
  }

  getPublicIssues(filters?: { category?: string; status?: string; ward?: string; search?: string }): Observable<{ issues: ComplaintItem[] }> {
    let params = new HttpParams();
    if (filters?.category && filters.category !== 'ALL') params = params.set('category', filters.category);
    if (filters?.status && filters.status !== 'ALL') params = params.set('status', filters.status);
    if (filters?.ward && filters.ward !== 'ALL') params = params.set('ward', filters.ward);
    if (filters?.search) params = params.set('search', filters.search);
    return this.http.get<{ issues: ComplaintItem[] }>('/api/public/issues', { params });
  }

  trackIssue(trackingId: string): Observable<{ issue: ComplaintItem; timeline: StatusHistoryEntry[] }> {
    return this.http.get<{ issue: ComplaintItem; timeline: StatusHistoryEntry[] }>(
      `/api/public/issues/track/${encodeURIComponent(trackingId.trim())}`
    );
  }

  getPublicCampaigns(type?: string, status?: string): Observable<{ campaigns: CampaignItem[] }> {
    let params = new HttpParams();
    if (type && type !== 'ALL') params = params.set('type', type);
    if (status && status !== 'ALL') params = params.set('status', status);
    return this.http.get<{ campaigns: CampaignItem[] }>('/api/public/campaigns', { params });
  }

  getPublicOrganizations(): Observable<{ organizations: OrganizationItem[] }> {
    return this.http.get<{ organizations: OrganizationItem[] }>('/api/public/organizations');
  }

  getPublicAnimalZones(): Observable<{ cases: AnimalCaseItem[] }> {
    return this.http.get<{ cases: AnimalCaseItem[] }>('/api/public/animalcare-zones');
  }

  getPublicImpactStories(): Observable<{ stories: ImpactStoryItem[] }> {
    return this.http.get<{ stories: ImpactStoryItem[] }>('/api/public/impact-stories');
  }

  submitContact(payload: { name: string; email: string; topic: string; message: string }): Observable<{ message: string }> {
    return this.http.post<{ message: string }>('/api/public/contact', payload);
  }

  // File Uploads
  uploadFile(file: File): Observable<UploadedFileResponse> {
    const form = new FormData();
    form.append('file', file);
    return this.http.post<UploadedFileResponse>('/api/uploads', form);
  }

  downloadUpload(fileName: string): Observable<Blob> {
    return this.http.get(`/api/uploads/${encodeURIComponent(fileName)}`, { responseType: 'blob' });
  }

  // Notifications
  getNotifications(): Observable<{ notifications: NotificationItem[]; unreadCount: number }> {
    return this.http.get<{ notifications: NotificationItem[]; unreadCount: number }>('/api/notifications');
  }

  markNotificationRead(id: number): Observable<{ message: string }> {
    return this.http.patch<{ message: string }>(`/api/notifications/${id}/read`, {});
  }

  markAllNotificationsRead(): Observable<{ message: string }> {
    return this.http.post<{ message: string }>('/api/notifications/read-all', {});
  }

  // Complaints
  listComplaints(filters?: {
    status?: string;
    ward?: string;
    priority?: string;
    search?: string;
    overdue?: boolean;
    triageOnly?: boolean;
  }): Observable<{ complaints: ComplaintItem[] }> {
    let params = new HttpParams();
    if (filters?.status && filters.status !== 'ALL') params = params.set('status', filters.status);
    if (filters?.ward && filters.ward !== 'ALL') params = params.set('ward', filters.ward);
    if (filters?.priority && filters.priority !== 'ALL') params = params.set('priority', filters.priority);
    if (filters?.search) params = params.set('search', filters.search);
    if (filters?.overdue) params = params.set('overdue', 'true');
    if (filters?.triageOnly) params = params.set('triageOnly', 'true');
    return this.http.get<{ complaints: ComplaintItem[] }>('/api/complaints', { params });
  }

  checkDuplicates(payload: {
    title: string;
    description: string;
    categoryId: number;
    latitude: number;
    longitude: number;
  }): Observable<{ potentialDuplicates: Array<{ id: number; trackingId: string; title: string; status: string; addressText: string; similarityReason: string; score: number }>; source: string }> {
    return this.http.post<any>('/api/complaints/check-duplicates', payload);
  }

  createComplaint(payload: Record<string, unknown>): Observable<{ complaint: ComplaintItem; routing: any; aiSuggestion: ComplaintClassification }> {
    return this.http.post<any>('/api/complaints', payload);
  }

  getComplaintDetail(id: number): Observable<{
    complaint: ComplaintItem;
    statusHistory: StatusHistoryEntry[];
    assignmentHistory: AssignmentHistoryEntry[];
    routingHistory: RoutingHistoryEntry[];
    attachments: AttachmentRecord[];
    feedback: FeedbackRecord | null;
  }> {
    return this.http.get<any>(`/api/complaints/${id}`);
  }

  getSimilarCases(id: number): Observable<{ similarCases: Array<{ trackingId: string; title: string; resolutionNotes: string; departmentName: string; relevanceReason: string }>; source: string }> {
    return this.http.get<any>(`/api/complaints/${id}/similar-cases`);
  }

  updateComplaintStatus(id: number, payload: Record<string, unknown>): Observable<{ complaint: ComplaintItem }> {
    return this.http.patch<{ complaint: ComplaintItem }>(`/api/complaints/${id}/status`, payload);
  }

  assignOfficer(id: number, officerId: number, note: string): Observable<{ message: string }> {
    return this.http.post<{ message: string }>(`/api/complaints/${id}/assign`, { officerId, note });
  }

  reassignDepartment(id: number, departmentId: number, reason: string): Observable<{ message: string }> {
    return this.http.post<{ message: string }>(`/api/complaints/${id}/reassign-department`, { departmentId, reason });
  }

  flagRouting(id: number, note: string): Observable<{ message: string }> {
    return this.http.post<{ message: string }>(`/api/complaints/${id}/flag-routing`, { note });
  }

  reopenComplaint(id: number, reason: string): Observable<{ message: string }> {
    return this.http.post<{ message: string }>(`/api/complaints/${id}/reopen`, { reason });
  }

  submitFeedback(id: number, rating: number, comment: string): Observable<{ message: string }> {
    return this.http.post<{ message: string }>(`/api/complaints/${id}/feedback`, { rating, comment });
  }

  // AI Endpoints
  getAiStatus(): Observable<AiStatus> {
    return this.http.get<AiStatus>('/api/ai/status');
  }

  classifyComplaintAi(title: string, description: string): Observable<ComplaintClassification> {
    return this.http.post<ComplaintClassification>('/api/ai/classify-complaint', { title, description });
  }

  classifyAnimalAi(species: string, description: string): Observable<AnimalClassification> {
    return this.http.post<AnimalClassification>('/api/ai/classify-animal', { species, description });
  }

  draftCampaignAi(payload: { title: string; campaignType: string; locationName: string; goals: string }): Observable<{ description: string; equipmentSuggestions: string; source: string }> {
    return this.http.post<any>('/api/ai/draft-campaign', payload);
  }

  draftImpactAi(payload: Record<string, unknown>): Observable<{ summary: string; verificationNote: string; source: string }> {
    return this.http.post<any>('/api/ai/draft-impact', payload);
  }

  // AnimalCare
  listAnimalCases(): Observable<{ cases: AnimalCaseItem[] }> {
    return this.http.get<{ cases: AnimalCaseItem[] }>('/api/animalcare');
  }

  createAnimalCase(payload: Record<string, unknown>): Observable<{ animalCase: AnimalCaseItem; aiSuggestion: AnimalClassification }> {
    return this.http.post<any>('/api/animalcare', payload);
  }

  getAnimalCaseDetail(id: number): Observable<{ animalCase: AnimalCaseItem; updates: Array<{ id: number; status: string; note: string; updatedByName: string; createdAt: string }> }> {
    return this.http.get<any>(`/api/animalcare/${id}`);
  }

  acceptAnimalCase(id: number, responderName: string): Observable<{ message: string }> {
    return this.http.post<{ message: string }>(`/api/animalcare/${id}/accept`, { responderName });
  }

  declineAnimalCase(id: number, reason: string): Observable<{ message: string }> {
    return this.http.post<{ message: string }>(`/api/animalcare/${id}/decline`, { reason });
  }

  updateAnimalProgress(id: number, payload: Record<string, string>): Observable<{ message: string }> {
    return this.http.patch<{ message: string }>(`/api/animalcare/${id}/progress`, payload);
  }

  // Campaigns
  listCampaigns(): Observable<{ campaigns: CampaignItem[] }> {
    return this.http.get<{ campaigns: CampaignItem[] }>('/api/campaigns');
  }

  myCampaignRegistrations(): Observable<{ registrations: any[] }> {
    return this.http.get<{ registrations: any[] }>('/api/campaigns/my-registrations');
  }

  getCampaignDetail(id: number): Observable<{ campaign: CampaignItem; volunteers: any[]; followups: any[] }> {
    return this.http.get<any>(`/api/campaigns/${id}`);
  }

  createCampaign(payload: Record<string, unknown>): Observable<{ campaign: CampaignItem }> {
    return this.http.post<{ campaign: CampaignItem }>('/api/campaigns', payload);
  }

  registerCampaign(id: number): Observable<{ message: string }> {
    return this.http.post<{ message: string }>(`/api/campaigns/${id}/register`, {});
  }

  cancelCampaignRegistration(id: number): Observable<{ message: string }> {
    return this.http.post<{ message: string }>(`/api/campaigns/${id}/cancel`, {});
  }

  recordCampaignAttendance(id: number, payload: Record<string, unknown>): Observable<{ message: string }> {
    return this.http.post<{ message: string }>(`/api/campaigns/${id}/attendance`, payload);
  }

  updateCampaignMetrics(id: number, payload: Record<string, unknown>): Observable<{ message: string }> {
    return this.http.patch<{ message: string }>(`/api/campaigns/${id}/metrics`, payload);
  }

  recordCampaignFollowup(id: number, payload: Record<string, unknown>): Observable<{ message: string }> {
    return this.http.post<{ message: string }>(`/api/campaigns/${id}/followups`, payload);
  }

  // CommunityAid
  listCommunityAid(): Observable<{ requests: ResourceRequestItem[]; offers: ResourceOfferItem[]; fulfillments: FulfillmentItem[] }> {
    return this.http.get<any>('/api/communityaid/requests');
  }

  createResourceRequest(payload: Record<string, string>): Observable<{ id: number; message: string }> {
    return this.http.post<any>('/api/communityaid/requests', payload);
  }

  createResourceOffer(payload: Record<string, string>): Observable<{ id: number; message: string }> {
    return this.http.post<any>('/api/communityaid/offers', payload);
  }

  commitFulfillment(payload: Record<string, unknown>): Observable<{ message: string }> {
    return this.http.post<{ message: string }>('/api/communityaid/fulfillments', payload);
  }

  updateHandover(id: number, handoverStatus: string, handoverNote: string): Observable<{ message: string }> {
    return this.http.patch<{ message: string }>(`/api/communityaid/fulfillments/${id}`, { handoverStatus, handoverNote });
  }

  // Organizations
  listOrganizations(): Observable<{ organizations: OrganizationItem[] }> {
    return this.http.get<{ organizations: OrganizationItem[] }>('/api/organizations');
  }

  getMyOrganization(): Observable<{ organization: OrganizationItem | Record<string, never>; documents: any[]; members?: any[] }> {
    return this.http.get<any>('/api/organizations/mine');
  }

  getOrganizationMembers(id: number): Observable<{ members: any[] }> {
    return this.http.get<{ members: any[] }>(`/api/organizations/${id}/members`);
  }

  getOrganizationDocuments(id: number): Observable<{ documents: any[] }> {
    return this.http.get<{ documents: any[] }>(`/api/organizations/${id}/documents`);
  }

  updateOrganizationProfile(id: number, payload: Record<string, unknown>): Observable<{ organization: OrganizationItem }> {
    return this.http.patch<{ organization: OrganizationItem }>(`/api/organizations/${id}/profile`, payload);
  }

  attachOrganizationDocument(id: number, payload: { documentTitle: string; fileName: string; originalName: string }): Observable<{ message: string }> {
    return this.http.post<{ message: string }>(`/api/organizations/${id}/documents`, payload);
  }

  verifyOrganization(id: number, verificationStatus: string, verificationNotes: string): Observable<{ message: string }> {
    return this.http.patch<{ message: string }>(`/api/organizations/${id}/verify`, { verificationStatus, verificationNotes });
  }

  // Impact
  listImpactStories(): Observable<{ stories: ImpactStoryItem[] }> {
    return this.http.get<{ stories: ImpactStoryItem[] }>('/api/impact');
  }

  createImpactStory(payload: Record<string, unknown>): Observable<{ id: number; moderationStatus: string }> {
    return this.http.post<any>('/api/impact', payload);
  }

  moderateImpactStory(id: number, moderationStatus: string, dataClassification?: string): Observable<{ message: string }> {
    return this.http.patch<{ message: string }>(`/api/impact/${id}/moderate`, { moderationStatus, dataClassification });
  }

  // Admin & Governance
  getOfficers(departmentId?: number): Observable<{ officers: Array<{ id: number; fullName: string; email: string; role: string; departmentId: number | null; departmentName: string | null; activeCases: number }> }> {
    const params = departmentId ? new HttpParams().set('departmentId', departmentId) : undefined;
    return this.http.get<any>('/api/admin/officers', { params });
  }

  getAdminAnalytics(): Observable<any> {
    return this.http.get<any>('/api/admin/analytics');
  }

  getUsers(): Observable<{ users: any[] }> {
    return this.http.get<{ users: any[] }>('/api/admin/users');
  }

  updateUser(id: number, payload: Record<string, unknown>): Observable<{ message: string }> {
    return this.http.patch<{ message: string }>(`/api/admin/users/${id}`, payload);
  }

  getRoutingRules(): Observable<{ rules: any[] }> {
    return this.http.get<{ rules: any[] }>('/api/admin/routing-rules');
  }

  createRoutingRule(payload: Record<string, unknown>): Observable<{ id: number }> {
    return this.http.post<{ id: number }>('/api/admin/routing-rules', payload);
  }

  deleteRoutingRule(id: number): Observable<{ message: string }> {
    return this.http.delete<{ message: string }>(`/api/admin/routing-rules/${id}`);
  }

  getSlaPolicies(): Observable<{ policies: any[] }> {
    return this.http.get<{ policies: any[] }>('/api/admin/sla-policies');
  }

  updateSlaPolicy(id: number, acknowledgeHours: number, resolveHours: number): Observable<{ message: string }> {
    return this.http.patch<{ message: string }>(`/api/admin/sla-policies/${id}`, { acknowledgeHours, resolveHours });
  }

  triggerSlaCheck(): Observable<{ flaggedCount: number }> {
    return this.http.post<{ flaggedCount: number }>('/api/admin/sla-check', {});
  }

  getAuditLogs(): Observable<{ logs: any[] }> {
    return this.http.get<{ logs: any[] }>('/api/admin/audit-logs');
  }

  getContactInquiries(): Observable<{ inquiries: any[] }> {
    return this.http.get<{ inquiries: any[] }>('/api/admin/inquiries');
  }

  createDepartment(payload: { code: string; name: string; description: string; contactEmail: string }): Observable<{ id: number }> {
    return this.http.post<{ id: number }>('/api/admin/departments', payload);
  }

  toggleAi(enabled: boolean): Observable<{ aiStatus: AiStatus }> {
    return this.http.patch<{ aiStatus: AiStatus }>('/api/admin/settings/ai', { enabled });
  }
}
