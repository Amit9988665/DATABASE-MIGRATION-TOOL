import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { UniqueInsertRequest, UniqueInsertPreviewResponse, UniqueInsertResult } from '../models/unique-insert.models';

@Injectable({ providedIn: 'root' })
export class UniqueInsertService {
  private base = '/api/unique-insert';

  constructor(private http: HttpClient) {}

  preview(request: UniqueInsertRequest): Observable<UniqueInsertPreviewResponse> {
    return this.http.post<UniqueInsertPreviewResponse>(`${this.base}/preview`, request);
  }

  execute(request: UniqueInsertRequest): Observable<UniqueInsertResult> {
    return this.http.post<UniqueInsertResult>(`${this.base}/execute`, request);
  }
}
