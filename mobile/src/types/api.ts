export type UserRole = 'ROLE_USER' | 'ROLE_ADMIN';
export type SupportedLanguage = 'en' | 'fr';
export type MessageRole = 'USER' | 'ASSISTANT';
export type FeedbackRating = 'HELPFUL' | 'NOT_HELPFUL';
export type RagStatus = 'GROUNDED' | 'INSUFFICIENT_CONTEXT' | 'REFUSED_SAFETY';

export type DocumentCategory =
  | 'PHISHING_SOCIAL_ENGINEERING'
  | 'PASSWORDS_AUTHENTICATION'
  | 'MALWARE_RANSOMWARE'
  | 'WEB_APPLICATION_SECURITY'
  | 'NETWORK_DATA_SECURITY'
  | 'CYBERSECURITY_AWARENESS_BEST_PRACTICES';

export type IngestionStatus = 'PENDING' | 'PROCESSING' | 'INDEXED' | 'FAILED';
export type JobStatus = 'QUEUED' | 'RUNNING' | 'COMPLETED' | 'COMPLETED_WITH_ERRORS' | 'FAILED';

export interface UserProfile {
  id: string;
  fullName: string;
  email: string;
  role: UserRole;
  preferredLanguage: SupportedLanguage;
  createdAt?: string;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresInSeconds: number;
  user: UserProfile;
}

export interface Citation {
  documentCode: string;
  title: string;
  organization: string;
  originalUrl: string;
  pageOrSection: string;
  relevanceScore: number;
}

export interface ChatRequest {
  question: string;
  conversationId?: string | null;
  category?: DocumentCategory | null;
  language?: SupportedLanguage;
}

export interface ChatResponse {
  conversationId: string;
  userMessageId: string;
  assistantMessageId: string;
  answer: string;
  grounded: boolean;
  status: RagStatus;
  modelUsed: string;
  citations: Citation[];
  createdAt: string;
}

export interface ChatMessage {
  id: string;
  role: MessageRole;
  content: string;
  grounded: boolean;
  status?: RagStatus;
  modelUsed?: string;
  citations: Citation[];
  userFeedback?: FeedbackRating | null;
  createdAt: string;
}

export interface ConversationSummary {
  id: string;
  title: string;
  language: SupportedLanguage;
  messageCount: number;
  lastMessagePreview: string;
  createdAt: string;
  updatedAt: string;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface CategoryOverview {
  category: DocumentCategory;
  slug: string;
  title: string;
  description: string;
  icon: string;
  accentColor: string;
  indexedDocumentCount: number;
  starterPrompts: string[];
}

export interface DailyTip {
  title: string;
  content: string;
  category: string;
  sourceOrganization: string;
  sourceUrl: string;
}

export interface SuggestedPrompt {
  text: string;
  category: DocumentCategory;
}

export interface KnowledgeDocument {
  id: string;
  documentCode: string;
  title: string;
  organization: string;
  category: DocumentCategory;
  format: string;
  language: string;
  originalUrl: string;
  publicationDate?: string;
  fileSizeBytes: number;
  chunkCount: number;
  embeddingModel?: string;
  status: IngestionStatus;
  errorMessage?: string;
  adminUploaded: boolean;
  ingestedAt?: string;
}

export interface IngestionJob {
  id: string;
  status: JobStatus;
  totalFiles: number;
  processedFiles: number;
  skippedFiles: number;
  failedFiles: number;
  forceReindex: boolean;
  triggeredBy: string;
  summaryMessage?: string;
  startedAt: string;
  finishedAt?: string;
}

export interface AdminStats {
  totalDocuments: number;
  indexedDocuments: number;
  failedDocuments: number;
  totalChunks: number;
  indexedDocumentsByCategory: Record<string, number>;
  totalUsers: number;
  totalConversations: number;
  helpfulFeedbackCount: number;
  notHelpfulFeedbackCount: number;
}

export interface ApiErrorResponse {
  timestamp: string;
  status: number;
  error: string;
  code: string;
  message: string;
  path: string;
  fieldErrors?: Array<{ field: string; message: string }>;
}
