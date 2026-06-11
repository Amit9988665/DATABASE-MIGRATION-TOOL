import { DatabaseConnectionDTO, DatabaseType, ColumnInfo } from './migration.models';

export interface UniqueInsertRequest {
  source?: DatabaseConnectionDTO;
  destination?: DatabaseConnectionDTO;
  sourceDbType?: DatabaseType;
  destinationDbType?: DatabaseType;
  schemaName?: string;
  tableName?: string;
  uniqueColumns?: string[];
}

export interface UniqueInsertPreviewResponse {
  tableName: string;
  sourceRowCount: number;
  destinationRowCount: number;
  existingCombinations: number;
  estimatedNewRows: number;
  selectedColumnCount: number;
}

export interface UniqueInsertResult {
  success: boolean;
  tableName: string;
  totalSourceRows: number;
  insertedRows: number;
  skippedRows: number;
  durationMs: number;
}
