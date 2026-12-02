export type UserRole =
  | 'CITIZEN'
  | 'VOLUNTEER'
  | 'ORGANIZATION_MEMBER'
  | 'DEPARTMENT_OFFICER'
  | 'SUPERVISOR'
  | 'ADMIN';

export type ComplaintStatus =
  | 'SUBMITTED'
  | 'UNDER_REVIEW'
  | 'ACKNOWLEDGED'
  | 'ASSIGNED'
  | 'IN_PROGRESS'
  | 'ON_HOLD'
  | 'RESOLVED'
  | 'CLOSED'
  | 'REJECTED'
  | 'REOPENED';

export type PriorityLevel = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';

export type AnimalCaseType =
  | 'INJURED'
  | 'SICK'
  | 'TRAPPED'
  | 'ABANDONED'
  | 'SHELTER_NEEDED'
  | 'OTHER';

export type AnimalCaseStatus =
  | 'REPORTED'
  | 'ORG_NOTIFIED'
  | 'ACCEPTED'
  | 'DECLINED'
  | 'RESPONDER_DISPATCHED'
  | 'RESCUED'
  | 'TRANSFERRED_TO_CLINIC'
  | 'CLOSED';

export type CampaignType =
  | 'RIVER_CLEANUP'
  | 'LAKE_RESTORATION'
  | 'TREE_PLANTATION'
  | 'NEIGHBORHOOD_CLEANLINESS'
  | 'BIODIVERSITY'
  | 'PUBLIC_AWARENESS';

export type CampaignStatus = 'UPCOMING' | 'ACTIVE' | 'COMPLETED' | 'CANCELLED';

export type VerificationStatus = 'PENDING' | 'UNDER_REVIEW' | 'VERIFIED' | 'REJECTED' | 'SUSPENDED';

export interface UserSummary {
  id: number;
  email: string;
  fullName: string;
  role: UserRole;
  departmentId: number | null;
  organizationId: number | null;
}

export interface AuthResponse {
  token: string;
  user: UserSummary;
}

export interface UserProfile {
  id: number;
  fullName: string;
  email: string;
  phone?: string;
  role: UserRole;
  departmentId?: number;
  departmentName?: string;
  organizationId?: number;
  organizationName?: string;
  orgVerificationStatus?: VerificationStatus;
  wardCode?: string;
  bio?: string;
  notifyInApp: boolean;
  notifySlaAlerts: boolean;
  notifyCampaignReminders: boolean;
  isDemo: boolean;
  createdAt: string;
}

export interface PublicStats {
  totalComplaints: number;
  resolvedComplaints: number;
  activeCampaigns: number;
  totalVolunteers: number;
  verifiedOrgs: number;
  rescuesCompleted: number;
  wasteKg: number;
  treesPlanted: number;
  dataLabel: string;
}

export interface AiStatus {
  configured: boolean;
  enabled: boolean;
}

export interface ComplaintCategory {
  id: number;
  code: string;
  name: string;
  description: string;
  defaultPriority: PriorityLevel;
}

export interface Jurisdiction {
  id: number;
  code: string;
  name: string;
  centerLat: number;
  centerLng: number;
  radiusKm: number;
  minLat: number;
  maxLat: number;
  minLng: number;
  maxLng: number;
  description: string;
  demo?: boolean;
}

export interface Department {
  id: number;
  code: string;
  name: string;
  description: string;
  contactEmail: string;
  active: boolean;
}

export interface ComplaintItem {
  id: number;
  trackingId: string;
  citizenId?: number;
  citizenName?: string;
  categoryId?: number;
  categoryCode?: string;
  categoryName?: string;
  departmentId?: number | null;
  departmentName?: string | null;
  jurisdictionId?: number | null;
  wardCode?: string | null;
  wardName?: string | null;
  assignedOfficerId?: number | null;
  officerName?: string | null;
  title: string;
  description: string;
  addressText: string;
  latitude: number;
  longitude: number;
  status: ComplaintStatus;
  priority: PriorityLevel;
  needsTriage?: boolean;
  routingIssueFlagged?: boolean;
  routingIssueNote?: string;
  aiSuggestedCategory?: string;
  aiSuggestedPriority?: string;
  aiSummary?: string;
  aiConfidence?: number;
  aiReasoning?: string;
  slaDeadline?: string;
  isOverdue: boolean;
  resolutionNotes?: string;
  isDemo?: boolean;
  createdAt: string;
  updatedAt?: string;
}

export interface StatusHistoryEntry {
  id: number;
  fromStatus: string | null;
  toStatus: string;
  note: string;
  createdAt: string;
  changedByName?: string;
  changedByRole?: string;
}

export interface RoutingHistoryEntry {
  id: number;
  decisionType: string;
  rationale: string;
  departmentName?: string | null;
  wardName?: string | null;
  createdAt: string;
}

export interface AssignmentHistoryEntry {
  id: number;
  officerName: string;
  assignedByName: string;
  note: string;
  createdAt: string;
}

export interface AttachmentRecord {
  id: number;
  fileName: string;
  originalName: string;
  mimeType: string;
  sizeBytes: number;
  attachmentType: string;
  createdAt: string;
}

export interface FeedbackRecord {
  id: number;
  rating: number;
  comment?: string;
  createdAt: string;
}

export interface AnimalCaseItem {
  id: number;
  caseCode: string;
  reporterId?: number;
  reporterName?: string;
  organizationId?: number | null;
  organizationName?: string | null;
  assignedResponder?: string | null;
  caseType: AnimalCaseType;
  species: string;
  title?: string;
  description?: string;
  publicZoneLabel: string;
  exactAddress?: string | null;
  latitude?: number | null;
  longitude?: number | null;
  locationMasked?: boolean;
  urgency: string;
  status: AnimalCaseStatus;
  declineReason?: string;
  aiSuggestedCaseType?: string;
  aiSuggestedUrgency?: string;
  aiGuidanceNote?: string;
  photoFile?: string;
  clinicName?: string;
  outcomeSummary?: string;
  isDemo?: boolean;
  createdAt: string;
}

export interface CampaignItem {
  id: number;
  slug: string;
  organizationId?: number | null;
  organizationName?: string | null;
  orgVerificationStatus?: VerificationStatus | null;
  title: string;
  campaignType: CampaignType;
  description: string;
  locationName: string;
  jurisdictionId?: number | null;
  wardName?: string | null;
  latitude: number;
  longitude: number;
  eventDate: string;
  scheduleText: string;
  volunteerLimit: number;
  equipmentRequirements?: string;
  coverImage?: string;
  status: CampaignStatus;
  wasteCollectedKg: number;
  treesPlanted: number;
  registeredCount: number;
  myRegistrationStatus?: string | null;
  myAssignedTask?: string | null;
  isDemo?: boolean;
  createdAt: string;
}

export interface OrganizationItem {
  id: number;
  name: string;
  orgType: string;
  registrationNumber: string;
  description: string;
  contactEmail: string;
  contactPhone?: string;
  operatingHours: string;
  supportedServices: string;
  supportedAnimalCases: string;
  serviceZones: string;
  verificationStatus: VerificationStatus;
  verificationNotes?: string;
  acceptingCases: boolean;
  demo?: boolean;
  createdAt: string;
}

export interface ResourceRequestItem {
  id: number;
  organizationId: number;
  organizationName: string;
  orgVerificationStatus?: VerificationStatus;
  title: string;
  resourceType: string;
  quantityNeeded: string;
  wardLabel: string;
  description: string;
  urgency: string;
  status: string;
  fulfillmentCount: number;
  isDemo?: boolean;
  createdAt: string;
}

export interface ResourceOfferItem {
  id: number;
  donorId: number;
  donorName: string;
  title: string;
  resourceType: string;
  quantityAvailable: string;
  wardLabel: string;
  description: string;
  status: string;
  createdAt: string;
}

export interface FulfillmentItem {
  id: number;
  requestId: number;
  requestTitle: string;
  offerId?: number | null;
  providerId: number;
  providerName: string;
  commitmentNote: string;
  handoverStatus: string;
  handoverNote?: string;
  createdAt: string;
}

export interface ImpactStoryItem {
  id: number;
  title: string;
  category: string;
  summary: string;
  fullNarrative: string;
  locationLabel: string;
  latitude: number;
  longitude: number;
  timelineLabel: string;
  volunteersCount: number;
  wasteCollectedKg: number;
  treesPlanted: number;
  treeSurvivalPct?: number | null;
  dataClassification: 'DEMO' | 'VERIFIED' | 'SELF_REPORTED';
  moderationStatus: 'PENDING' | 'PUBLISHED' | 'ARCHIVED';
  beforeImage?: string;
  afterImage?: string;
  createdAt: string;
}

export interface NotificationItem {
  id: number;
  title: string;
  message: string;
  category: string;
  referenceType?: string;
  referenceId?: number;
  read: boolean;
  createdAt: string;
}

export interface OrganizationMemberItem {
  id: number;
  fullName: string;
  email: string;
  phone?: string;
  wardCode?: string;
  role: UserRole;
  isActive: boolean;
}

export interface ContactInquiryItem {
  id: number;
  name: string;
  email: string;
  topic: string;
  message: string;
  createdAt: string;
}

export interface UploadedFileResponse {
  fileName: string;
  originalName: string;
  mimeType: string;
  sizeBytes: number;
  url: string;
}

export interface ComplaintClassification {
  suggestedCategoryCode: string;
  summary: string;
  suggestedPriority: PriorityLevel;
  confidence: number;
  reasoning: string;
  source: string;
}

export interface AnimalClassification {
  suggestedCaseType: AnimalCaseType;
  suggestedUrgency: PriorityLevel;
  recommendedServiceType: string;
  guidanceNote: string;
  source: string;
}
