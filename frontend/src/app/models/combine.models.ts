import { ColumnDefinitionDTO, SchemaConnectionRequest } from './schema.models';

export type CombineStrategy = 'UNION_ALL' | 'UNION' | 'INNER_JOIN' | 'LEFT_JOIN';
export type CombineMode = 'DRAG_DROP' | 'SQL';

export interface JoinKeyDTO {
  leftTable: string;
  leftColumn: string;
  rightTable: string;
  rightColumn: string;
}

export interface TableColumnSelection {
  tableName: string;
  columns?: string[];
}

export interface DragDropCombineRequest extends SchemaConnectionRequest {
  targetTableName: string;
  sourceTables: TableColumnSelection[];
  strategy?: CombineStrategy;
  joinKeys?: JoinKeyDTO[];
  createIfNotExists?: boolean;
  execute?: boolean;
}

export interface SqlCombineRequest extends SchemaConnectionRequest {
  targetTableName: string;
  sql: string;
  createIfNotExists?: boolean;
  execute?: boolean;
}

export interface CombinePreviewResponse {
  success: boolean;
  message?: string;
  ddl?: string;
  sourceQuery?: string;
  insertQuery?: string;
  targetTableName?: string;
  columns?: ColumnDefinitionDTO[];
  executed?: boolean;
  rowsInserted?: number;
}

export interface DraggableColumn {
  columnName: string;
  selected: boolean;
  dataType?: string;
}

export interface DraggableTable {
  tableName: string;
  columnSelections: DraggableColumn[];
  loaded: boolean;
}

export type SqlInputMode = 'VISUAL' | 'RAW';

export interface QueryBuilderColumn {
  columnName: string;
  outputAlias: string;
  castType: string;
  selected: boolean;
}

export interface QueryBuilderTable {
  tableName: string;
  columns: QueryBuilderColumn[];
  loaded: boolean;
}

export interface SqlBuildRequest extends SchemaConnectionRequest {
  tables: QueryBuilderTable[];
  strategy?: CombineStrategy;
  joinKeys?: JoinKeyDTO[];
}
