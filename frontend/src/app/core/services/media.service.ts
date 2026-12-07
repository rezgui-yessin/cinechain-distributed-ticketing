import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface CloudinaryUploadResponse {
  publicId: string;
  url: string;
  secureUrl: string;
  format: string;
  width?: number;
  height?: number;
  bytes?: number;
  resourceType: string;
  folder: string;
}

@Injectable({ providedIn: 'root' })
export class MediaService {
  private readonly API_URL = '/api/media';

  constructor(private http: HttpClient) {}

  uploadMedia(file: File, folder = 'general'): Observable<CloudinaryUploadResponse> {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('folder', folder);
    return this.http.post<CloudinaryUploadResponse>(`${this.API_URL}/upload`, formData);
  }

  deleteMedia(publicId: string, resourceType: 'image' | 'video' = 'image'): Observable<any> {
    return this.http.delete(this.API_URL, {
      params: { publicId, resourceType }
    });
  }
}
