import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  DragDropCombineRequest,
  SqlCombineRequest,
  SqlBuildRequest,
  CombinePreviewResponse
} from '../models/combine.models';
import { ColumnDefinitionDTO } from '../models/schema.models';

@Injectable({
  providedIn: 'root'
})
export class CombineService {
  private baseUrl = '/api/combine';

  constructor(private http: HttpClient) {}

  previewDragDrop(request: DragDropCombineRequest): Observable<CombinePreviewResponse> {
    return this.http.post<CombinePreviewResponse>(
      `${this.baseUrl}/drag-drop/preview`,
      request
    );
  }

  executeDragDrop(request: DragDropCombineRequest): Observable<CombinePreviewResponse> {
    return this.http.post<CombinePreviewResponse>(
      `${this.baseUrl}/drag-drop/execute`,
      request
    );
  }

  previewSql(request: SqlCombineRequest): Observable<CombinePreviewResponse> {
    return this.http.post<CombinePreviewResponse>(
      `${this.baseUrl}/sql/preview`,
      request
    );
  }

  executeSql(request: SqlCombineRequest): Observable<CombinePreviewResponse> {
    return this.http.post<CombinePreviewResponse>(
      `${this.baseUrl}/sql/execute`,
      request
    );
  }

  mergeColumns(request: DragDropCombineRequest): Observable<ColumnDefinitionDTO[]> {
    return this.http.post<ColumnDefinitionDTO[]>(
      `${this.baseUrl}/columns/merge`,
      request
    );
  }

  buildSql(request: SqlBuildRequest): Observable<{ sql: string; message: string }> {
    return this.http.post<{ sql: string; message: string }>(
      `${this.baseUrl}/sql/build`,
      this.toBuildPayload(request)
    );
  }

  private toBuildPayload(request: SqlBuildRequest) {
    return {
      ...request,
      tables: request.tables.map(t => ({
        tableName: t.tableName,
        columns: t.columns
          .filter(c => c.selected)
          .map(c => ({
            columnName: c.columnName,
            outputAlias: c.outputAlias || c.columnName,
            castType: c.castType || undefined
          }))
      }))
    };
  }
}
