import { DatabaseConnectionDTO, DatabaseType } from './migration.models';

export interface ColumnDefinitionDTO {
  columnName: string;
  dataType: string;
  nullable?: boolean;
  defaultValue?: string;
  sourceTable?: string;
  sourceColumn?: string;
}

export interface SchemaConnectionRequest extends DatabaseConnectionDTO {
  dbType?: DatabaseType;
  schemaName?: string;
}

export interface CreateDatabaseRequest extends SchemaConnectionRequest {
  newDatabaseName: string;
  createIfNotExists?: boolean;
}

export interface CreateSchemaRequest extends SchemaConnectionRequest {
  newSchemaName: string;
  createIfNotExists?: boolean;
}

export interface CreateTableRequest extends SchemaConnectionRequest {
  tableName: string;
  columns: ColumnDefinitionDTO[];
  engine?: string;
  createIfNotExists?: boolean;
  execute?: boolean;
}

export interface AddColumnRequest extends SchemaConnectionRequest {
  tableName: string;
  column: ColumnDefinitionDTO;
  execute?: boolean;
}

export interface SchemaOperationResponse {
  success: boolean;
  message?: string;
  ddl?: string;
  objectName?: string;
  executed?: boolean;
}

export interface DestinationColumnInfo {
  columnName: string;
  dataType: string;
  defaultExpression?: string;
  nullable: boolean;
}

export type SchemaAction = 'DATABASE' | 'SCHEMA' | 'TABLE' | 'COLUMN';
