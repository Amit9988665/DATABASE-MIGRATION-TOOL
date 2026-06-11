import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  SchemaConnectionRequest,
  CreateDatabaseRequest,
  CreateSchemaRequest,
  CreateTableRequest,
  AddColumnRequest,
  SchemaOperationResponse,
  DestinationColumnInfo
} from '../models/schema.models';
import { DatabaseType, MigrationResponse } from '../models/migration.models';

@Injectable({
  providedIn: 'root'
})
export class SchemaService {
  private schemaUrl = '/api/schema';

  constructor(private http: HttpClient) {}

  testConnection(request: SchemaConnectionRequest): Observable<MigrationResponse> {
    return this.http.post<MigrationResponse>(
      `${this.schemaUrl}/test-connection`,
      request
    );
  }

  getDatabases(request: SchemaConnectionRequest): Observable<string[]> {
    return this.http.post<string[]>(
      `${this.schemaUrl}/databases`,
      request
    );
  }

  getSchemas(request: SchemaConnectionRequest): Observable<string[]> {
    return this.http.post<string[]>(
      `${this.schemaUrl}/schemas`,
      request
    );
  }

  getTables(request: SchemaConnectionRequest): Observable<string[]> {
    return this.http.post<string[]>(
      `${this.schemaUrl}/tables`,
      request
    );
  }

  getTableColumns(
    request: SchemaConnectionRequest,
    tableName: string
  ): Observable<DestinationColumnInfo[]> {
    return this.http.post<DestinationColumnInfo[]>(
      `${this.schemaUrl}/columns?tableName=${encodeURIComponent(tableName)}`,
      request
    );
  }

  getColumnTypes(dbType: DatabaseType): Observable<string[]> {
    return this.http.get<string[]>(
      `${this.schemaUrl}/column-types?dbType=${dbType}`
    );
  }

  createDatabase(request: CreateDatabaseRequest): Observable<SchemaOperationResponse> {
    return this.http.post<SchemaOperationResponse>(
      `${this.schemaUrl}/database`,
      request
    );
  }

  createSchema(request: CreateSchemaRequest): Observable<SchemaOperationResponse> {
    return this.http.post<SchemaOperationResponse>(
      `${this.schemaUrl}/pg-schema`,
      request
    );
  }

  createTable(request: CreateTableRequest): Observable<SchemaOperationResponse> {
    return this.http.post<SchemaOperationResponse>(
      `${this.schemaUrl}/table`,
      request
    );
  }

  previewTable(request: CreateTableRequest): Observable<SchemaOperationResponse> {
    return this.http.post<SchemaOperationResponse>(
      `${this.schemaUrl}/table/preview`,
      request
    );
  }

  addColumn(request: AddColumnRequest): Observable<SchemaOperationResponse> {
    return this.http.post<SchemaOperationResponse>(
      `${this.schemaUrl}/column`,
      request
    );
  }

  previewColumn(request: AddColumnRequest): Observable<SchemaOperationResponse> {
    return this.http.post<SchemaOperationResponse>(
      `${this.schemaUrl}/column/preview`,
      request
    );
  }
}
