import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  DatabaseConnectionDTO,
  SourceRequest,
  MigrationRequest,
  MigrationResponse,
  ColumnInfo
} from '../models/migration.models';

@Injectable({
  providedIn: 'root'
})
export class MigrationService {
  private baseUrl = '/api/migration';

  constructor(private http: HttpClient) {}

  // Connection Testing
  testSourceConnection(request: DatabaseConnectionDTO): Observable<MigrationResponse> {
    return this.http.post<MigrationResponse>(`${this.baseUrl}/test-source`, request);
  }

  testDestinationConnection(request: DatabaseConnectionDTO): Observable<MigrationResponse> {
    return this.http.post<MigrationResponse>(`${this.baseUrl}/test-destination`, request);
  }

  // Source Metadata Discovery
  getSourceDatabases(request: SourceRequest): Observable<string[]> {
    return this.http.post<string[]>(`${this.baseUrl}/source/databases`, request);
  }

  getSourceSchemas(request: SourceRequest): Observable<string[]> {
    return this.http.post<string[]>(`${this.baseUrl}/source/schemas`, request);
  }

  getSourceTables(request: SourceRequest): Observable<string[]> {
    return this.http.post<string[]>(`${this.baseUrl}/source/tables`, request);
  }

  getSchemaTables(request: SourceRequest): Observable<string[]> {
    return this.http.post<string[]>(`${this.baseUrl}/source/schema/tables`, request);
  }

  getTableColumns(request: SourceRequest): Observable<ColumnInfo[]> {
    return this.http.post<ColumnInfo[]>(`${this.baseUrl}/source/table-columns`, request);
  }

  // Destination Metadata Discovery
  getDestinationDatabases(request: DatabaseConnectionDTO): Observable<string[]> {
    return this.http.post<string[]>(`${this.baseUrl}/destination/databases`, request);
  }

  getDestinationTables(request: DatabaseConnectionDTO): Observable<string[]> {
    return this.http.post<string[]>(`${this.baseUrl}/destination/tables`, request);
  }

  // Migration Executions
  startMigration(request: MigrationRequest): Observable<MigrationResponse> {
    return this.http.post<MigrationResponse>(`${this.baseUrl}/start`, request);
  }

  startFullMigration(request: MigrationRequest): Observable<string> {
    return this.http.post(`${this.baseUrl}/full`, request, { responseType: 'text' });
  }

  migrateSingleTable(request: MigrationRequest): Observable<string> {
    return this.http.post(`${this.baseUrl}/table`, request, { responseType: 'text' });
  }
}
