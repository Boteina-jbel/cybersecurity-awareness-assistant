import { apiClient } from '../api/apiClient';
import {
  CategoryOverview,
  DailyTip,
  DocumentCategory,
  SuggestedPrompt,
  SupportedLanguage,
} from '../../types/api';

export const knowledgeService = {
  async getCategories(lang: SupportedLanguage): Promise<CategoryOverview[]> {
    const { data } = await apiClient.get<CategoryOverview[]>('/knowledge/categories', {
      params: { lang },
    });
    return data;
  },

  async getDailyTip(lang: SupportedLanguage): Promise<DailyTip> {
    const { data } = await apiClient.get<DailyTip>('/knowledge/daily-tip', {
      params: { lang },
    });
    return data;
  },

  async getSuggestedPrompts(
    lang: SupportedLanguage,
    category?: DocumentCategory
  ): Promise<SuggestedPrompt[]> {
    const { data } = await apiClient.get<SuggestedPrompt[]>('/knowledge/suggested-prompts', {
      params: { lang, category },
    });
    return data;
  },
};
