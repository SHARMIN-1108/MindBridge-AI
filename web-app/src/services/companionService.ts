import { ApiResponse } from '../types/api';
import { apiGet, apiPostJson } from './apiClient';

export const companionService = {
  getCompanionState() {
    return apiGet<ApiResponse>('/companion/chat.php');
  },

  sendCompanionMessage(payload: { message: string; conversation_id?: string | number | null }) {
    return apiPostJson<ApiResponse>('/companion/chat.php', payload);
  },
};
