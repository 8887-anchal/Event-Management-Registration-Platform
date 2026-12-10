export type Role = 'ORG_ADMIN' | 'PLATFORM_ADMIN';

export interface Organization {
  id: number;
  name: string;
  slug: string;
  email: string;
  phone: string;
  logoUrl?: string | null;
  description?: string | null;
  role: Role;
  active: boolean;
  createdAt: string;
}

export interface AuthResponse {
  token: string;
  expiresInMs: number;
  organization: Organization;
}

export type EventMode = 'ONLINE' | 'OFFLINE' | 'HYBRID';
export type EventStatus = 'DRAFT' | 'PUBLISHED' | 'REGISTRATIONS_CLOSED' | 'CANCELLED' | 'TAKEN_DOWN';
export type FieldType =
  | 'SHORT_TEXT'
  | 'LONG_TEXT'
  | 'EMAIL'
  | 'PHONE'
  | 'NUMBER'
  | 'DROPDOWN'
  | 'RADIO'
  | 'CHECKBOX'
  | 'DATE'
  | 'FILE_UPLOAD';

export type LandingSectionType =
  | 'ABOUT'
  | 'SCHEDULE'
  | 'SPEAKERS'
  | 'SPONSORS'
  | 'VENUE'
  | 'FAQS'
  | 'CONTACT';

export interface LandingSection {
  id: string;
  type: LandingSectionType;
  title: string;
  visible: boolean;
  orderIndex: number;
  content: Record<string, any>;
}

export interface LandingConfig {
  templateId: 'modern-summit' | 'tech-minimal' | 'vibrant-fest' | string;
  heroTitle: string;
  heroSubtitle: string;
  heroDescription: string;
  highlights: string[];
  primaryColor: string;
  accentColor: string;
  backgroundColor: string;
  textColor: string;
  fontFamily: string;
  customBannerUrl?: string | null;
  sections: LandingSection[];
}

export interface FormField {
  id?: number;
  fieldKey: string;
  label: string;
  fieldType: FieldType;
  required: boolean;
  placeholder?: string;
  options: string[];
  validationRules: {
    minLength?: number;
    maxLength?: number;
    minValue?: number;
    maxValue?: number;
  };
  sortOrder: number;
}

export interface TicketCategory {
  id?: number;
  name: string;
  description?: string;
  capacity: number;
  registeredCount: number;
  remainingSeats: number;
  sortOrder: number;
  active: boolean;
}

export interface EventSummary {
  id: number;
  organizationId: number;
  organizationName: string;
  title: string;
  slug: string;
  description: string;
  category: string;
  eventDate: string;
  startTime: string;
  endTime: string;
  mode: EventMode;
  venueLocation: string;
  bannerUrl?: string | null;
  logoUrl?: string | null;
  maxRegistrations?: number | null;
  totalRegistrations: number;
  registrationStart: string;
  registrationEnd: string;
  status: EventStatus;
  orgActive: boolean;
  registrationOpen: boolean;
  registrationClosedReason?: string | null;
  createdAt: string;
}

export interface EventDetail extends EventSummary {
  organizerName: string;
  contactEmail: string;
  contactPhone?: string | null;
  galleryUrls: string[];
  promoVideoUrl?: string | null;
  takedownReason?: string | null;
  landingConfig: LandingConfig;
  formFields: FormField[];
  ticketCategories: TicketCategory[];
  updatedAt: string;
}

export interface OrgDashboardData {
  totalEvents: number;
  activeEvents: number;
  totalRegistrations: number;
  upcomingEvents: EventSummary[];
  pastEvents: EventSummary[];
}

export interface RegistrationRecord {
  id: number;
  registrationCode: string;
  eventId: number;
  eventSlug: string;
  eventTitle: string;
  eventDate: string;
  eventTimeRange: string;
  venueLocation: string;
  organizationId: number;
  organizationName: string;
  ticketCategoryId: number;
  ticketCategoryName: string;
  attendeeName: string;
  attendeeEmail: string;
  attendeePhone?: string | null;
  answers: Record<string, any>;
  qrPayload: string;
  checkedIn: boolean;
  checkedInAt?: string | null;
  createdAt: string;
}

export interface EventAnalytics {
  eventId: number;
  totalRegistrations: number;
  totalCapacity: number;
  totalRemainingSeats: number;
  checkedInCount: number;
  categoryBreakdown: {
    ticketCategoryId: number;
    ticketCategoryName: string;
    capacity: number;
    registeredCount: number;
    remainingSeats: number;
  }[];
  registrationsOverTime: {
    date: string;
    count: number;
  }[];
}

export interface EventReport {
  id: number;
  eventId: number;
  eventTitle: string;
  reporterEmail: string;
  reason: string;
  status: string;
  createdAt: string;
}

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}
