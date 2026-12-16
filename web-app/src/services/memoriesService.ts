import { ApiResponse } from '../types/api';
import { apiGet, apiPostJson } from './apiClient';

export const memoriesService = {
  getMemories(patientId?: number | null) {
    return apiGet<ApiResponse>('/memories/get_memories.php', patientId ? { patient_id: patientId } : undefined);
  },

  getMemoryDetails(id: string | number, patientId?: number | null) {
    return apiGet<ApiResponse>('/memories/get_memory_details.php', {
      id,
      ...(patientId ? { patient_id: patientId } : {}),
    });
  },

  addMemory(payload: Record<string, unknown>) {
    return apiPostJson<ApiResponse>('/memories/add_memory.php', payload);
  },

  deleteMemory(payload: Record<string, unknown>) {
    return apiPostJson<ApiResponse>('/memories/delete_memory.php', payload);
  },

  getPhotos(params?: { category?: string; patientId?: number | null }) {
    return apiGet<ApiResponse>('/album/get_photos.php', {
      ...(params?.category ? { category: params.category } : {}),
      ...(params?.patientId ? { patient_id: params.patientId } : {}),
    });
  },

  addPhoto(payload: Record<string, unknown>) {
    return apiPostJson<ApiResponse>('/album/add_photo.php', payload);
  },

  deletePhoto(payload: Record<string, unknown>) {
    return apiPostJson<ApiResponse>('/album/delete_photo.php', payload);
  },

  getVoiceMemories(patientId?: number | null) {
    return apiGet<ApiResponse>(
      '/voice/get_voice_memories.php',
      patientId ? { patient_id: patientId } : undefined,
    );
  },

  addVoiceMemory(payload: Record<string, unknown>) {
    return apiPostJson<ApiResponse>('/voice/add_voice_memory.php', payload);
  },

  deleteVoiceMemory(payload: Record<string, unknown>) {
    return apiPostJson<ApiResponse>('/voice/delete_voice_memory.php', payload);
  },
};
