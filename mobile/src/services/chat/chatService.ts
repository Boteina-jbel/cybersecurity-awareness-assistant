import { apiClient } from '../api/apiClient';
import {
  ChatMessage,
  ChatRequest,
  ChatResponse,
  ConversationSummary,
  FeedbackRating,
  PageResponse,
} from '../../types/api';

export const chatService = {
  async ask(payload: ChatRequest): Promise<ChatResponse> {
    const { data } = await apiClient.post<ChatResponse>('/chat/ask', payload);
    return data;
  },

  async listConversations(search = '', page = 0, size = 20): Promise<PageResponse<ConversationSummary>> {
    const { data } = await apiClient.get<PageResponse<ConversationSummary>>('/conversations', {
      params: { search: search || undefined, page, size },
    });
    return data;
  },

  async getMessages(conversationId: string): Promise<ChatMessage[]> {
    const { data } = await apiClient.get<ChatMessage[]>(`/conversations/${conversationId}/messages`);
    return data;
  },

  async deleteConversation(conversationId: string): Promise<void> {
    await apiClient.delete(`/conversations/${conversationId}`);
  },

  async submitFeedback(messageId: string, rating: FeedbackRating, comment?: string): Promise<void> {
    await apiClient.post('/feedback', { messageId, rating, comment });
  },
};
