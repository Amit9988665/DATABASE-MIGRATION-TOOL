export type DatabaseType = 'POSTGRESQL' | 'MYSQL' | 'CLICKHOUSE';

export interface DatabaseConnectionDTO {
  host?: string;
  port?: number;
  database?: string;
  username?: string;
  password?: string;
  sslEnabled?: boolean;
  dbType?: DatabaseType;
}

export interface SourceRequest extends DatabaseConnectionDTO {
  schemaName?: string;
  dbType?: DatabaseType;
  tableName?: string;
}

export interface ColumnInfo {
  columnName: string;
  postgresType: string;
  nullable: boolean;
  primaryKey: boolean;
  length?: number;
  precision?: number;
  scale?: number;
  defaultValue?: string;
}

export interface TableColumnSelection {
  tableName: string;
  columns: string[];
  primaryColumns?: string[];
}

export interface MigrationRequest {
  source?: DatabaseConnectionDTO;
  destination?: DatabaseConnectionDTO;
  sourceDbType?: DatabaseType;
  destinationDbType?: DatabaseType;
  migrateSchema?: boolean;
  migrateData?: boolean;
  schemaName?: string;
  tableNames?: string[];
  incrementalMode?: boolean;
  columnSelections?: TableColumnSelection[];
}

export interface MigrationResponse {
  success?: boolean;
  sourceDatabase?: string;
  destinationDatabase?: string;
  totalTables?: number;
  totalRows?: number;
  migratedRows?: number;
  failedRows?: number;
  durationMs?: number;
}
