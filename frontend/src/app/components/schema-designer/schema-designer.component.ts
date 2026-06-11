import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { SchemaService } from '../../services/schema.service';
import {
  SchemaConnectionRequest,
  ColumnDefinitionDTO,
  SchemaAction,
  DestinationColumnInfo,
  SchemaOperationResponse
} from '../../models/schema.models';
import { DatabaseType } from '../../models/migration.models';

@Component({
  selector: 'app-schema-designer',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule],
  templateUrl: './schema-designer.component.html',
  styleUrls: ['./schema-designer.component.css']
})
export class SchemaDesignerComponent {
  currentStep = 1;

  connection: SchemaConnectionRequest = {
    dbType: 'CLICKHOUSE',
    host: 'localhost',
    port: 8123,
    database: 'default',
    username: 'default',
    password: '',
    sslEnabled: false,
    schemaName: 'public'
  };

  isTesting = false;
  connectionTested = false;
  connectionSuccess = false;
  connectionMessage = '';

  databases: string[] = [];
  schemas: string[] = [];
  tables: string[] = [];
  existingColumns: DestinationColumnInfo[] = [];
  columnTypes: string[] = [];

  selectedAction: SchemaAction = 'TABLE';
  newDatabaseName = '';
  newSchemaName = '';
  createDatabaseIfNotExists = true;
  createSchemaIfNotExists = true;

  tableName = '';
  createTableIfNotExists = true;
  tableColumns: ColumnDefinitionDTO[] = [
    { columnName: 'id', dataType: 'UInt64', nullable: false },
    { columnName: 'created_at', dataType: 'DateTime', nullable: false }
  ];

  selectedTableForColumn = '';
  newColumn: ColumnDefinitionDTO = {
    columnName: '',
    dataType: 'String',
    nullable: true
  };

  ddlPreview = '';
  operationResult: SchemaOperationResponse | null = null;
  isExecuting = false;
  isPreviewing = false;
  statusMessage = '';
  statusType: 'IDLE' | 'SUCCESS' | 'ERROR' = 'IDLE';

  constructor(private schemaService: SchemaService) {
    this.loadColumnTypes();
  }

  onDbTypeChange(): void {
    const type = this.connection.dbType || 'CLICKHOUSE';

    if (type === 'POSTGRESQL') {
      this.connection.port = 5432;
      this.connection.database = 'postgres';
      this.connection.username = 'postgres';
      this.connection.schemaName = 'public';
      this.tableColumns = [
        { columnName: 'id', dataType: 'SERIAL', nullable: false },
        { columnName: 'created_at', dataType: 'TIMESTAMP', nullable: false }
      ];
    } else if (type === 'MYSQL') {
      this.connection.port = 3306;
      this.connection.database = 'mysql';
      this.connection.username = 'root';
      this.connection.schemaName = this.connection.database;
      this.tableColumns = [
        { columnName: 'id', dataType: 'INT', nullable: false },
        { columnName: 'created_at', dataType: 'DATETIME', nullable: false }
      ];
    } else {
      this.connection.port = 8123;
      this.connection.database = 'default';
      this.connection.username = 'default';
      this.tableColumns = [
        { columnName: 'id', dataType: 'UInt64', nullable: false },
        { columnName: 'created_at', dataType: 'DateTime', nullable: false }
      ];
    }

    this.connectionTested = false;
    this.connectionSuccess = false;
    this.connectionMessage = '';
    this.databases = [];
    this.schemas = [];
    this.tables = [];
    this.selectedAction = 'TABLE';
    this.loadColumnTypes();
  }

  loadColumnTypes(): void {
    const dbType = (this.connection.dbType || 'CLICKHOUSE') as DatabaseType;
    this.schemaService.getColumnTypes(dbType).subscribe({
      next: (types) => {
        this.columnTypes = types;
        if (this.newColumn.dataType && !types.includes(this.newColumn.dataType)) {
          this.newColumn.dataType = types[0];
        }
      },
      error: () => {
        this.columnTypes = ['String', 'INT', 'INTEGER'];
      }
    });
  }

  get dbTypeLabel(): string {
    const map: Record<string, string> = {
      POSTGRESQL: 'PostgreSQL',
      MYSQL: 'MySQL',
      CLICKHOUSE: 'ClickHouse'
    };
    return map[this.connection.dbType || 'CLICKHOUSE'] || 'Database';
  }

  isPostgres(): boolean {
    return this.connection.dbType === 'POSTGRESQL';
  }

  testConnection(): void {
    this.isTesting = true;
    this.connectionTested = false;
    this.connectionMessage = '';

    this.schemaService.testConnection(this.connection).subscribe({
      next: (res) => {
        this.isTesting = false;
        this.connectionTested = true;
        this.connectionSuccess = !!res.success;
        this.connectionMessage = this.connectionSuccess
          ? `${this.dbTypeLabel} connection successful!`
          : 'Connection failed. Check your credentials.';
        if (this.connectionSuccess) {
          this.loadMetadata();
        }
      },
      error: (err) => {
        this.isTesting = false;
        this.connectionTested = true;
        this.connectionSuccess = false;
        this.connectionMessage =
          err.error?.errorMessage || `Unable to connect to ${this.dbTypeLabel}.`;
      }
    });
  }

  loadMetadata(): void {
    this.schemaService.getDatabases(this.connection).subscribe({
      next: (dbs) => {
        this.databases = dbs;
      }
    });

    if (this.isPostgres()) {
      this.schemaService.getSchemas(this.connection).subscribe({
        next: (s) => {
          this.schemas = s;
        }
      });
    }

    this.loadTables();
  }

  onDatabaseChange(): void {
    if (!this.isPostgres()) {
      this.connection.schemaName = this.connection.database;
    }
    this.loadTables();
    this.selectedTableForColumn = '';
    this.existingColumns = [];
  }

  onSchemaChange(): void {
    this.loadTables();
    this.selectedTableForColumn = '';
    this.existingColumns = [];
  }

  loadTables(): void {
    this.schemaService.getTables(this.connection).subscribe({
      next: (tbls) => {
        this.tables = tbls;
      }
    });
  }

  loadExistingColumns(): void {
    if (!this.selectedTableForColumn) {
      this.existingColumns = [];
      return;
    }

    this.schemaService
      .getTableColumns(this.connection, this.selectedTableForColumn)
      .subscribe({
        next: (cols) => {
          this.existingColumns = cols;
        },
        error: () => {
          this.existingColumns = [];
        }
      });
  }

  addTableColumn(): void {
    const defaultType = this.columnTypes[0] || 'String';
    this.tableColumns.push({
      columnName: '',
      dataType: defaultType,
      nullable: true
    });
  }

  removeTableColumn(index: number): void {
    if (this.tableColumns.length > 1) {
      this.tableColumns.splice(index, 1);
    }
  }

  nextStep(): void {
    if (this.currentStep < 3) {
      this.currentStep++;
    }
  }

  prevStep(): void {
    if (this.currentStep > 1) {
      this.currentStep--;
    }
  }

  canProceedFromStep1(): boolean {
    return this.connectionSuccess;
  }

  canProceedFromStep2(): boolean {
    if (this.selectedAction === 'DATABASE') {
      return !!this.newDatabaseName.trim();
    }
    if (this.selectedAction === 'SCHEMA') {
      return !!this.newSchemaName.trim();
    }
    if (this.selectedAction === 'TABLE') {
      return !!this.tableName.trim()
        && this.tableColumns.length > 0
        && this.tableColumns.every(c => c.columnName.trim() && c.dataType);
    }
    return !!this.selectedTableForColumn
      && !!this.newColumn.columnName.trim()
      && !!this.newColumn.dataType;
  }

  previewDdl(): void {
    this.isPreviewing = true;
    this.ddlPreview = '';
    this.operationResult = null;
    this.statusType = 'IDLE';

    const onSuccess = (res: SchemaOperationResponse) => {
      this.isPreviewing = false;
      this.ddlPreview = res.ddl || '';
      this.statusMessage = res.message || 'DDL preview ready';
    };

    const onError = (err: { error?: { errorMessage?: string } }) => {
      this.isPreviewing = false;
      this.statusType = 'ERROR';
      this.statusMessage =
        err.error?.errorMessage || 'Failed to generate DDL preview.';
    };

    if (this.selectedAction === 'TABLE') {
      this.schemaService.previewTable(this.buildTableRequest(false)).subscribe({
        next: onSuccess,
        error: onError
      });
      return;
    }

    if (this.selectedAction === 'COLUMN') {
      this.schemaService.previewColumn(this.buildColumnRequest(false)).subscribe({
        next: onSuccess,
        error: onError
      });
    }
  }

  executeOperation(): void {
    this.isExecuting = true;
    this.operationResult = null;
    this.statusType = 'IDLE';
    this.statusMessage = '';

    const onSuccess = (res: SchemaOperationResponse) => {
      this.isExecuting = false;
      this.operationResult = res;
      this.ddlPreview = res.ddl || '';
      this.statusType = 'SUCCESS';
      this.statusMessage = res.message || 'Operation completed successfully.';
      this.loadMetadata();
      if (this.selectedAction === 'DATABASE' && res.objectName) {
        this.connection.database = res.objectName;
        this.onDatabaseChange();
      }
      if (this.selectedAction === 'SCHEMA' && res.objectName) {
        this.connection.schemaName = res.objectName;
        this.onSchemaChange();
      }
    };

    const onError = (err: { error?: { errorMessage?: string } }) => {
      this.isExecuting = false;
      this.statusType = 'ERROR';
      this.statusMessage =
        err.error?.errorMessage || 'Schema operation failed.';
    };

    if (this.selectedAction === 'DATABASE') {
      this.schemaService.createDatabase({
        ...this.connection,
        newDatabaseName: this.newDatabaseName.trim(),
        createIfNotExists: this.createDatabaseIfNotExists
      }).subscribe({ next: onSuccess, error: onError });
      return;
    }

    if (this.selectedAction === 'SCHEMA') {
      this.schemaService.createSchema({
        ...this.connection,
        newSchemaName: this.newSchemaName.trim(),
        createIfNotExists: this.createSchemaIfNotExists
      }).subscribe({ next: onSuccess, error: onError });
      return;
    }

    if (this.selectedAction === 'TABLE') {
      this.schemaService.createTable(this.buildTableRequest(true)).subscribe({
        next: onSuccess,
        error: onError
      });
      return;
    }

    this.schemaService.addColumn(this.buildColumnRequest(true)).subscribe({
      next: onSuccess,
      error: onError
    });
  }

  private buildTableRequest(execute: boolean) {
    return {
      ...this.connection,
      tableName: this.tableName.trim(),
      columns: this.tableColumns.map(c => ({
        columnName: c.columnName.trim(),
        dataType: c.dataType,
        nullable: c.nullable
      })),
      createIfNotExists: this.createTableIfNotExists,
      execute
    };
  }

  private buildColumnRequest(execute: boolean) {
    return {
      ...this.connection,
      tableName: this.selectedTableForColumn,
      column: {
        columnName: this.newColumn.columnName.trim(),
        dataType: this.newColumn.dataType,
        nullable: this.newColumn.nullable
      },
      execute
    };
  }

  resetDesigner(): void {
    this.currentStep = 1;
    this.connectionTested = false;
    this.connectionSuccess = false;
    this.connectionMessage = '';
    this.ddlPreview = '';
    this.operationResult = null;
    this.statusMessage = '';
    this.statusType = 'IDLE';
  }
}
