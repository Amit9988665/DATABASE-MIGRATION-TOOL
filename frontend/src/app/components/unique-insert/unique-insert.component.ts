import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { MigrationService } from '../../services/migration.service';
import { UniqueInsertService } from '../../services/unique-insert.service';
import { SourceRequest, DatabaseConnectionDTO, ColumnInfo } from '../../models/migration.models';
import { UniqueInsertPreviewResponse, UniqueInsertResult } from '../../models/unique-insert.models';

@Component({
  selector: 'app-unique-insert',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule],
  templateUrl: './unique-insert.component.html',
  styleUrls: ['./unique-insert.component.css']
})
export class UniqueInsertComponent {

  // ── Connection ──────────────────────────────────────────
  sourceDb: SourceRequest = {
    dbType: 'POSTGRESQL', host: 'localhost', port: 5432,
    database: 'postgres', username: 'postgres', password: '', sslEnabled: false, schemaName: 'public'
  };
  destDb: DatabaseConnectionDTO = {
    host: 'localhost', port: 8123, database: 'default',
    username: 'default', password: '', sslEnabled: false
  };

  isTestingSrc = false;  srcOk = false;  srcMsg = '';
  isTestingDst = false;  dstOk = false;  dstMsg = '';

  // ── Table ────────────────────────────────────────────────
  schemas: string[] = [];
  tables: string[] = [];
  selectedTable = '';
  tableSearch = '';
  loadingSchemas = false;
  loadingTables  = false;

  // ── Columns ──────────────────────────────────────────────
  columns: ColumnInfo[] = [];
  colSelected: { [col: string]: boolean } = {};
  loadingCols = false;

  // ── Preview ──────────────────────────────────────────────
  preview: UniqueInsertPreviewResponse | null = null;
  isPreviewing = false;
  previewError = '';

  // ── Execute ──────────────────────────────────────────────
  result: UniqueInsertResult | null = null;
  isExecuting = false;
  logs: string[] = [];

  constructor(
    private migrationService: MigrationService,
    private uniqueInsertService: UniqueInsertService
  ) {}

  // ── Connection tests ─────────────────────────────────────
  testSource() {
    this.isTestingSrc = true; this.srcMsg = ''; this.srcOk = false;
    this.migrationService.testSourceConnection(this.sourceDb).subscribe({
      next: r => {
        this.isTestingSrc = false; this.srcOk = !!r.success;
        if (this.srcOk) { this.srcMsg = 'Connected!'; this.loadMeta(); }
        else this.srcMsg = 'Connection failed.';
      },
      error: e => { this.isTestingSrc = false; this.srcMsg = e.error?.errorMessage || 'Error'; }
    });
  }

  testDest() {
    this.isTestingDst = true; this.dstMsg = ''; this.dstOk = false;
    this.migrationService.testDestinationConnection(this.destDb).subscribe({
      next: r => {
        this.isTestingDst = false; this.dstOk = !!r.success;
        this.dstMsg = this.dstOk ? 'Connected!' : 'Connection failed.';
      },
      error: e => { this.isTestingDst = false; this.dstMsg = e.error?.errorMessage || 'Error'; }
    });
  }

  onSourceTypeChange() {
    this.sourceDb.port = this.sourceDb.dbType === 'POSTGRESQL' ? 5432 : 3306;
    this.sourceDb.schemaName = this.sourceDb.dbType === 'MYSQL' ? this.sourceDb.database : 'public';
    this.srcOk = false; this.tables = []; this.schemas = [];
    this.resetTableColumn();
  }

  // ── Metadata ─────────────────────────────────────────────
  loadMeta() {
    if (this.sourceDb.dbType === 'POSTGRESQL') {
      this.loadingSchemas = true;
      this.migrationService.getSourceSchemas(this.sourceDb).subscribe({
        next: s => {
          this.loadingSchemas = false; this.schemas = s;
          if (!this.schemas.includes(this.sourceDb.schemaName || '')) {
            this.sourceDb.schemaName = s[0] || 'public';
          }
          this.loadTables();
        },
        error: () => { this.loadingSchemas = false; }
      });
    } else {
      this.sourceDb.schemaName = this.sourceDb.database;
      this.loadTables();
    }
  }

  loadTables() {
    this.loadingTables = true; this.tables = [];
    this.resetTableColumn();
    this.migrationService.getSchemaTables(this.sourceDb).subscribe({
      next: t => { this.loadingTables = false; this.tables = t; },
      error: () => { this.loadingTables = false; }
    });
  }

  get filteredTables(): string[] {
    const q = this.tableSearch.trim().toLowerCase();
    return q ? this.tables.filter(t => t.toLowerCase().includes(q)) : this.tables;
  }

  selectTable(table: string) {
    if (this.selectedTable === table) return;
    this.selectedTable = table;
    this.columns = []; this.colSelected = {};
    this.preview = null; this.result = null;
    this.loadColumns();
  }

  loadColumns() {
    this.loadingCols = true;
    const req: SourceRequest = { ...this.sourceDb, tableName: this.selectedTable };
    this.migrationService.getTableColumns(req).subscribe({
      next: cols => {
        this.loadingCols = false;
        this.columns = cols;
        const map: { [c: string]: boolean } = {};
        cols.forEach(c => map[c.columnName] = true);
        this.colSelected = map;
      },
      error: () => { this.loadingCols = false; }
    });
  }

  // ── Column helpers ────────────────────────────────────────
  get selectedColumnNames(): string[] {
    return this.columns.filter(c => this.colSelected[c.columnName]).map(c => c.columnName);
  }

  get allColsSelected(): boolean {
    return this.columns.length > 0 && this.columns.every(c => this.colSelected[c.columnName]);
  }

  toggleAllCols(checked: boolean) {
    this.columns.forEach(c => this.colSelected[c.columnName] = checked);
  }

  getTypeClass(type: string): string {
    const t = (type || '').toLowerCase();
    if (/int|serial|numeric|float|double|decimal/.test(t)) return 'type-number';
    if (/char|text|varchar|uuid/.test(t)) return 'type-text';
    if (/bool/.test(t)) return 'type-bool';
    if (/date|time|timestamp/.test(t)) return 'type-date';
    if (/json/.test(t)) return 'type-json';
    return 'type-other';
  }

  // ── Preview ──────────────────────────────────────────────
  canPreview(): boolean {
    return this.srcOk && this.dstOk && !!this.selectedTable && this.selectedColumnNames.length > 0;
  }

  runPreview() {
    this.isPreviewing = true; this.preview = null; this.previewError = '';
    this.uniqueInsertService.preview({
      source: this.sourceDb, destination: this.destDb,
      sourceDbType: this.sourceDb.dbType,
      schemaName: this.sourceDb.schemaName,
      tableName: this.selectedTable,
      uniqueColumns: this.selectedColumnNames
    }).subscribe({
      next: p => { this.isPreviewing = false; this.preview = p; },
      error: e => {
        this.isPreviewing = false;
        this.previewError = e.error?.message || 'Preview failed. Check connections.';
      }
    });
  }

  // ── Execute ──────────────────────────────────────────────
  execute() {
    this.isExecuting = true; this.result = null; this.logs = [];
    this.addLog('Starting unique insert...');
    this.addLog(`Table: ${this.selectedTable}`);
    this.addLog(`Uniqueness columns: [${this.selectedColumnNames.join(', ')}]`);

    this.uniqueInsertService.execute({
      source: this.sourceDb, destination: this.destDb,
      sourceDbType: this.sourceDb.dbType,
      schemaName: this.sourceDb.schemaName,
      tableName: this.selectedTable,
      uniqueColumns: this.selectedColumnNames
    }).subscribe({
      next: r => {
        this.isExecuting = false; this.result = r;
        this.addLog(`Done! Inserted: ${r.insertedRows}, Skipped: ${r.skippedRows}`);
        this.addLog(`Duration: ${(r.durationMs / 1000).toFixed(2)}s`);
      },
      error: e => {
        this.isExecuting = false;
        this.addLog(`ERROR: ${e.error?.message || 'Execution failed.'}`);
      }
    });
  }

  private addLog(msg: string) {
    this.logs.push(`[${new Date().toLocaleTimeString()}] ${msg}`);
  }

  private resetTableColumn() {
    this.selectedTable = ''; this.columns = []; this.colSelected = {};
    this.preview = null; this.result = null; this.logs = [];
  }
}
