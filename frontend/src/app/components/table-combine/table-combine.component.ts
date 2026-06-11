import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { SchemaService } from '../../services/schema.service';
import { CombineService } from '../../services/combine.service';
import { SchemaConnectionRequest } from '../../models/schema.models';
import {
  CombineMode,
  CombineStrategy,
  CombinePreviewResponse,
  DraggableTable,
  DraggableColumn,
  JoinKeyDTO,
  TableColumnSelection,
  SqlInputMode,
  QueryBuilderTable,
  QueryBuilderColumn
} from '../../models/combine.models';
import { ColumnDefinitionDTO } from '../../models/schema.models';

@Component({
  selector: 'app-table-combine',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule],
  templateUrl: './table-combine.component.html',
  styleUrls: ['./table-combine.component.css']
})
export class TableCombineComponent {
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

  combineMode: CombineMode = 'DRAG_DROP';
  strategy: CombineStrategy = 'UNION_ALL';
  targetTableName = '';
  createIfNotExists = true;

  availableTables: string[] = [];
  selectedTables: DraggableTable[] = [];
  draggedTableName = '';
  mergedColumns: ColumnDefinitionDTO[] = [];
  joinKeys: JoinKeyDTO[] = [];

  sqlInputMode: SqlInputMode = 'VISUAL';
  builderTables: QueryBuilderTable[] = [];
  newBuilderTableName = '';
  sqlBuilderStrategy: CombineStrategy = 'UNION_ALL';
  isBuildingSql = false;
  castTypeOptions = ['', 'String', 'Int32', 'Int64', 'Float64', 'DateTime'];

  sqlQuery = `SELECT CAST(id AS String) AS value FROM chart
UNION ALL
SELECT CAST(name AS String) AS value FROM dataset`;

  preview: CombinePreviewResponse | null = null;
  isPreviewing = false;
  isExecuting = false;
  statusMessage = '';
  statusType: 'IDLE' | 'SUCCESS' | 'ERROR' = 'IDLE';

  constructor(
    private schemaService: SchemaService,
    private combineService: CombineService
  ) {}

  onDbTypeChange(): void {
    const type = this.connection.dbType || 'CLICKHOUSE';

    if (type === 'POSTGRESQL') {
      this.connection.port = 5432;
      this.connection.database = 'postgres';
      this.connection.username = 'postgres';
      this.connection.schemaName = 'public';
      this.castTypeOptions = ['', 'TEXT', 'INTEGER', 'BIGINT', 'TIMESTAMP'];
    } else if (type === 'MYSQL') {
      this.connection.port = 3306;
      this.connection.database = 'mysql';
      this.connection.username = 'root';
      this.connection.schemaName = this.connection.database;
      this.castTypeOptions = ['', 'TEXT', 'INT', 'BIGINT', 'DATETIME'];
    } else {
      this.connection.port = 8123;
      this.connection.database = 'default';
      this.connection.username = 'default';
      this.castTypeOptions = ['', 'String', 'Int32', 'Int64', 'Float64', 'DateTime'];
    }

    this.resetConnectionState();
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

  isJoinStrategy(): boolean {
    return this.strategy === 'INNER_JOIN' || this.strategy === 'LEFT_JOIN';
  }

  isSqlJoinStrategy(): boolean {
    return this.sqlBuilderStrategy === 'INNER_JOIN' || this.sqlBuilderStrategy === 'LEFT_JOIN';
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
          : 'Connection failed.';
        if (this.connectionSuccess) {
          this.loadTables();
        }
      },
      error: (err) => {
        this.isTesting = false;
        this.connectionTested = true;
        this.connectionSuccess = false;
        this.connectionMessage = err.error?.errorMessage || 'Connection error.';
      }
    });
  }

  loadTables(): void {
    this.schemaService.getTables(this.connection).subscribe({
      next: (tables) => {
        this.availableTables = tables;
      }
    });
  }

  onDragStart(tableName: string): void {
    this.draggedTableName = tableName;
  }

  onDragOver(event: DragEvent): void {
    event.preventDefault();
  }

  onDropToSelected(event: DragEvent): void {
    event.preventDefault();
    if (!this.draggedTableName) return;

    if (this.selectedTables.some(t => t.tableName === this.draggedTableName)) {
      this.draggedTableName = '';
      return;
    }

    const entry: DraggableTable = {
      tableName: this.draggedTableName,
      columnSelections: [],
      loaded: false
    };

    this.selectedTables.push(entry);
    this.loadTableColumns(entry);
    this.draggedTableName = '';

    if (this.isJoinStrategy() && this.selectedTables.length >= 2) {
      this.ensureJoinKey();
    }

    this.refreshMergedColumns();
  }

  removeSelectedTable(index: number): void {
    const removed = this.selectedTables[index]?.tableName;
    this.selectedTables.splice(index, 1);
    this.joinKeys = this.joinKeys.filter(
      j => j.leftTable !== removed && j.rightTable !== removed
    );
    this.refreshMergedColumns();
  }

  moveSelectedTable(index: number, direction: -1 | 1): void {
    const target = index + direction;
    if (target < 0 || target >= this.selectedTables.length) return;
    const temp = this.selectedTables[index];
    this.selectedTables[index] = this.selectedTables[target];
    this.selectedTables[target] = temp;
    this.refreshMergedColumns();
  }

  loadTableColumns(entry: DraggableTable): void {
    this.schemaService.getTableColumns(this.connection, entry.tableName).subscribe({
      next: (cols) => {
        entry.columnSelections = cols.map(c => ({
          columnName: c.columnName,
          selected: true,
          dataType: c.dataType
        }));
        entry.loaded = true;
        this.refreshMergedColumns();
      }
    });
  }

  toggleColumn(table: DraggableTable, col: DraggableColumn): void {
    col.selected = !col.selected;
    this.refreshMergedColumns();
  }

  selectAllColumns(table: DraggableTable): void {
    table.columnSelections.forEach(c => c.selected = true);
    this.refreshMergedColumns();
  }

  deselectAllColumns(table: DraggableTable): void {
    table.columnSelections.forEach(c => c.selected = false);
    this.refreshMergedColumns();
  }

  getSelectedColumnNames(table: DraggableTable): string[] {
    return table.columnSelections
      .filter(c => c.selected)
      .map(c => c.columnName);
  }

  hasSelectedColumns(): boolean {
    return this.selectedTables.some(
      t => t.columnSelections.some(c => c.selected)
    );
  }

  refreshMergedColumns(): void {
    if (this.selectedTables.length < 2) {
      this.mergedColumns = [];
      return;
    }

    const request = this.buildDragDropRequest(false);
    this.combineService.mergeColumns(request).subscribe({
      next: (cols) => {
        this.mergedColumns = cols;
      },
      error: () => {
        this.mergedColumns = [];
      }
    });
  }

  addBuilderTable(): void {
    if (!this.newBuilderTableName) return;
    if (this.builderTables.some(t => t.tableName === this.newBuilderTableName)) return;

    const entry: QueryBuilderTable = {
      tableName: this.newBuilderTableName,
      columns: [],
      loaded: false
    };

    this.builderTables.push(entry);
    this.loadBuilderTableColumns(entry);
    this.newBuilderTableName = '';
  }

  removeBuilderTable(index: number): void {
    this.builderTables.splice(index, 1);
  }

  loadBuilderTableColumns(entry: QueryBuilderTable): void {
    this.schemaService.getTableColumns(this.connection, entry.tableName).subscribe({
      next: (cols) => {
        entry.columns = cols.map(c => ({
          columnName: c.columnName,
          outputAlias: c.columnName,
          castType: '',
          selected: true
        }));
        entry.loaded = true;
      }
    });
  }

  alignBuilderAliases(): void {
    if (this.builderTables.length < 2) return;

    const firstSelected = this.builderTables[0].columns.filter(c => c.selected);
    const aliases = firstSelected.map(c => c.outputAlias || c.columnName);

    for (let i = 1; i < this.builderTables.length; i++) {
      const table = this.builderTables[i];
      const selected = table.columns.filter(c => c.selected);

      selected.forEach((col, idx) => {
        if (aliases[idx]) {
          col.outputAlias = aliases[idx];
        }
      });
    }
  }

  generateSqlFromBuilder(): void {
    if (this.builderTables.length < 2) {
      this.statusType = 'ERROR';
      this.statusMessage = 'Add at least 2 tables in the visual builder.';
      return;
    }

    this.isBuildingSql = true;
    this.statusType = 'IDLE';

    this.combineService.buildSql({
      ...this.connection,
      tables: this.builderTables,
      strategy: this.sqlBuilderStrategy,
      joinKeys: this.isSqlJoinStrategy() ? this.joinKeys : []
    }).subscribe({
      next: (res) => {
        this.isBuildingSql = false;
        this.sqlQuery = res.sql;
        this.statusMessage = res.message;
      },
      error: (err) => {
        this.isBuildingSql = false;
        this.statusType = 'ERROR';
        this.statusMessage = err.error?.errorMessage || 'Failed to build SQL.';
      }
    });
  }

  ensureJoinKey(): void {
    if (this.selectedTables.length < 2) return;

    const left = this.selectedTables[this.selectedTables.length - 2];
    const right = this.selectedTables[this.selectedTables.length - 1];

    const exists = this.joinKeys.some(
      j => j.leftTable === left.tableName && j.rightTable === right.tableName
    );

    if (!exists) {
      this.joinKeys.push({
        leftTable: left.tableName,
        leftColumn: this.getSelectedColumnNames(left)[0] || '',
        rightTable: right.tableName,
        rightColumn: this.getSelectedColumnNames(right)[0] || ''
      });
    }
  }

  addJoinKey(): void {
    if (this.selectedTables.length < 2 && this.builderTables.length < 2) return;

    const tables = this.combineMode === 'SQL' && this.sqlInputMode === 'VISUAL'
      ? this.builderTables
      : this.selectedTables;

    this.joinKeys.push({
      leftTable: tables[0]?.tableName || '',
      leftColumn: '',
      rightTable: tables[1]?.tableName || '',
      rightColumn: ''
    });
  }

  removeJoinKey(index: number): void {
    this.joinKeys.splice(index, 1);
  }

  getColumnsForTable(tableName: string): string[] {
    const drag = this.selectedTables.find(t => t.tableName === tableName);
    if (drag) return this.getSelectedColumnNames(drag);

    const builder = this.builderTables.find(t => t.tableName === tableName);
    return builder?.columns.map(c => c.columnName) || [];
  }

  isTableSelected(tableName: string): boolean {
    return this.selectedTables.some(t => t.tableName === tableName);
  }

  nextStep(): void {
    if (this.currentStep < 4) {
      this.currentStep++;
      if (this.currentStep === 4) {
        this.previewCombine();
      }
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
    return this.combineMode === 'DRAG_DROP' || this.combineMode === 'SQL';
  }

  canProceedFromStep3(): boolean {
    if (!this.targetTableName.trim()) return false;

    if (this.combineMode === 'SQL') {
      if (this.sqlInputMode === 'VISUAL') {
        return this.builderTables.length >= 2
          && this.builderTables.every(t => t.columns.some(c => c.selected));
      }
      return !!this.sqlQuery.trim();
    }

    if (this.selectedTables.length < 2) return false;
    if (!this.hasSelectedColumns()) return false;

    if (this.isJoinStrategy()) {
      return this.joinKeys.length > 0
        && this.joinKeys.every(j =>
          j.leftTable && j.rightTable && j.leftColumn && j.rightColumn
        );
    }

    return true;
  }

  previewCombine(): void {
    this.isPreviewing = true;
    this.preview = null;
    this.statusType = 'IDLE';

    const runPreview = () => {
      const onSuccess = (res: CombinePreviewResponse) => {
        this.isPreviewing = false;
        this.preview = res;
        this.statusMessage = res.message || 'Preview ready';
        this.statusType = 'SUCCESS';
      };

      const onError = (err: { error?: { errorMessage?: string } }) => {
        this.isPreviewing = false;
        this.statusType = 'ERROR';
        this.statusMessage = err.error?.errorMessage || 'Preview failed.';
      };

      if (this.combineMode === 'SQL') {
        this.combineService.previewSql(this.buildSqlRequest(false)).subscribe({
          next: onSuccess,
          error: onError
        });
        return;
      }

      this.combineService.previewDragDrop(this.buildDragDropRequest(false)).subscribe({
        next: onSuccess,
        error: onError
      });
    };

    if (this.combineMode === 'SQL' && this.sqlInputMode === 'VISUAL') {
      this.combineService.buildSql({
        ...this.connection,
        tables: this.builderTables,
        strategy: this.sqlBuilderStrategy,
        joinKeys: this.isSqlJoinStrategy() ? this.joinKeys : []
      }).subscribe({
        next: (res) => {
          this.sqlQuery = res.sql;
          runPreview();
        },
        error: (err) => {
          this.isPreviewing = false;
          this.statusType = 'ERROR';
          this.statusMessage = err.error?.errorMessage || 'Failed to build SQL.';
        }
      });
      return;
    }

    runPreview();
  }

  executeCombine(): void {
    this.isExecuting = true;
    this.statusType = 'IDLE';

    const runExecute = () => {
      const onSuccess = (res: CombinePreviewResponse) => {
        this.isExecuting = false;
        this.preview = res;
        this.statusType = 'SUCCESS';
        this.statusMessage = res.rowsInserted != null
          ? `${res.message} (${res.rowsInserted} rows inserted)`
          : (res.message || 'Combine completed.');
        this.loadTables();
      };

      const onError = (err: { error?: { errorMessage?: string } }) => {
        this.isExecuting = false;
        this.statusType = 'ERROR';
        this.statusMessage = err.error?.errorMessage || 'Combine execution failed.';
      };

      if (this.combineMode === 'SQL') {
        this.combineService.executeSql(this.buildSqlRequest(true)).subscribe({
          next: onSuccess,
          error: onError
        });
        return;
      }

      this.combineService.executeDragDrop(this.buildDragDropRequest(true)).subscribe({
        next: onSuccess,
        error: onError
      });
    };

    if (this.combineMode === 'SQL' && this.sqlInputMode === 'VISUAL') {
      this.combineService.buildSql({
        ...this.connection,
        tables: this.builderTables,
        strategy: this.sqlBuilderStrategy,
        joinKeys: this.isSqlJoinStrategy() ? this.joinKeys : []
      }).subscribe({
        next: (res) => {
          this.sqlQuery = res.sql;
          runExecute();
        },
        error: (err) => {
          this.isExecuting = false;
          this.statusType = 'ERROR';
          this.statusMessage = err.error?.errorMessage || 'Failed to build SQL.';
        }
      });
      return;
    }

    runExecute();
  }

  private buildDragDropRequest(execute: boolean) {
    const sourceTables: TableColumnSelection[] = this.selectedTables.map(t => ({
      tableName: t.tableName,
      columns: this.getSelectedColumnNames(t)
    }));

    return {
      ...this.connection,
      targetTableName: this.targetTableName.trim(),
      sourceTables,
      strategy: this.strategy,
      joinKeys: this.isJoinStrategy() ? this.joinKeys : [],
      createIfNotExists: this.createIfNotExists,
      execute
    };
  }

  private buildSqlRequest(execute: boolean) {
    return {
      ...this.connection,
      targetTableName: this.targetTableName.trim(),
      sql: this.sqlQuery.trim(),
      createIfNotExists: this.createIfNotExists,
      execute
    };
  }

  private resetConnectionState(): void {
    this.connectionTested = false;
    this.connectionSuccess = false;
    this.connectionMessage = '';
    this.availableTables = [];
    this.selectedTables = [];
    this.builderTables = [];
    this.mergedColumns = [];
    this.joinKeys = [];
    this.preview = null;
    this.statusMessage = '';
    this.statusType = 'IDLE';
  }

  resetWizard(): void {
    this.currentStep = 1;
    this.resetConnectionState();
  }
}
