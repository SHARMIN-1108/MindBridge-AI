import { ApiResponse } from '../types/api';
import { apiGet, apiPostForm, apiPostMultipart } from './apiClient';

export interface ProfileData {
  id: number;
  name: string;
  email: string;
  role: string;
  age?: string | number | null;
  phone?: string | null;
  phone_number?: string | null;
  profile_picture?: string | null;
  patient_id?: number | null;
}

export interface ProfileFetchResponse extends ApiResponse<ProfileData> {
  profile?: ProfileData;
  user?: ProfileData;
  is_patient_profile?: boolean;
  relationship?: string | null;
}

export const profileService = {
  fetchProfile(patientId?: number | null) {
    return apiGet<ProfileFetchResponse>(
      '/profile/profile_fetch.php',
      patientId ? { patient_id: patientId } : undefined,
    );
  },

  updateProfile(payload: {
    name?: string;
    age?: string;
    patientId?: number | null;
    profileImage?: File | null;
  }) {
    if (payload.profileImage) {
      const formData = new FormData();
      if (payload.name !== undefined) formData.append('name', payload.name);
      if (payload.age !== undefined) formData.append('age', payload.age);
      if (payload.patientId !== undefined && payload.patientId !== null) {
        formData.append('patient_id', String(payload.patientId));
      }
      formData.append('profile_image', payload.profileImage);
      return apiPostMultipart<ProfileFetchResponse>(
        '/profile/profile_edit.php',
        formData,
      );
    }

    return apiPostForm<ProfileFetchResponse>(
      '/profile/profile_edit.php',
      {
        name: payload.name,
        age: payload.age,
        patient_id: payload.patientId,
      },
    );
  },
};
