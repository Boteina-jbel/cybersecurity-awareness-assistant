import { apiClient } from '../api/apiClient';
import {
  AdminStats,
  DocumentCategory,
  IngestionJob,
  KnowledgeDocument,
  PageResponse,
  SupportedLanguage,
} from '../../types/api';

export const adminService = {
  async getStats(): Promise<AdminStats> {
    const { data } = await apiClient.get<AdminStats>('/admin/stats');
    return data;
  },

  async listDocuments(page = 0, size = 30): Promise<PageResponse<KnowledgeDocument>> {
    const { data } = await apiClient.get<PageResponse<KnowledgeDocument>>('/admin/documents', {
      params: { page, size },
    });
    return data;
  },

  async triggerIngestion(forceReindex = false): Promise<IngestionJob> {
    const { data } = await apiClient.post<IngestionJob>('/admin/documents/ingest', { forceReindex });
    return data;
  },

  async getLatestIngestionStatus(): Promise<IngestionJob> {
    const { data } = await apiClient.get<IngestionJob>('/admin/ingestion/status');
    return data;
  },

  async deleteDocument(id: string): Promise<void> {
    await apiClient.delete(`/admin/documents/${id}`);
  },

  async uploadDocument(
    file: { uri: string; name: string; mimeType?: string },
    metadata: {
      title: string;
      organization: string;
      category: DocumentCategory;
      language: SupportedLanguage;
      originalUrl: string;
      publicationDate?: string;
      license?: string;
    }
  ): Promise<KnowledgeDocument> {
    const formData = new FormData();
    formData.append('file', {
      uri: file.uri,
      name: file.name,
      type: file.mimeType || 'application/octet-stream',
    } as unknown as Blob);
    formData.append(
      'metadata',
      new Blob([JSON.stringify(metadata)], { type: 'application/json' })
    );

    const { data } = await apiClient.post<KnowledgeDocument>('/admin/documents/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
    return data;
  },
};
