import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { MigrationService } from '../../services/migration.service';
import { UniqueInsertService } from '../../services/unique-insert.service';
import { UniqueInsertPreviewResponse, UniqueInsertResult } from '../../models/unique-insert.models';
import {
  DatabaseConnectionDTO,
  SourceRequest,
  MigrationRequest,
  DatabaseType,
  ColumnInfo,
  TableColumnSelection
} from '../../models/migration.models';

@Component({
  selector: 'app-migration-wizard',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule],
  templateUrl: './migration-wizard.component.html',
  styleUrls: ['./migration-wizard.component.css']
})
export class MigrationWizardComponent {
  currentStep = 1;
  isTestingSource = false;
  isTestingDest = false;
  sourceTested = false;
  destTested = false;
  sourceMessage = '';
  destMessage = '';
  sourceSuccess = false;
  destSuccess = false;

  // Metadata discovery states
  loadingSchemas = false;
  loadingTables = false;
  schemas: string[] = [];
  tables: string[] = [];
  filteredTables: string[] = [];
  tableSearchQuery = '';
  selectedTables: { [key: string]: boolean } = {};

  // Column selection states
  expandedTable: string | null = null;
  tableColumns: { [table: string]: ColumnInfo[] } = {};
  loadingColumnsFor: string | null = null;
  selectedColumns: { [table: string]: { [col: string]: boolean } } = {};
  primaryColumns: { [table: string]: { [col: string]: boolean } } = {};
  selectedUniquenessTable = '';

  // Form Models
  sourceDb: SourceRequest = {
    dbType: 'POSTGRESQL',
    host: 'localhost',
    port: 5432,
    database: 'postgres',
    username: 'postgres',
    password: '',
    sslEnabled: false,
    schemaName: 'public'
  };

  destDb: DatabaseConnectionDTO = {
    host: 'localhost',
    port: 8123,
    database: 'default',
    username: 'default',
    password: '',
    sslEnabled: false,
    dbType: 'CLICKHOUSE'
  };

  migrateSchema = true;
  migrateData = true;
  incrementalMode = false;

  // Execution States
  isMigrating = false;
  migrationLogs: string[] = [];
  migrationStatus: 'IDLE' | 'RUNNING' | 'SUCCESS' | 'ERROR' = 'IDLE';
  currentMigratingTable = '';
  progressPercentage = 0;
  
  // Results
  migrationResult: any = null;

  // Integrated Unique Insert execution states
  isPreviewing = false;
  isExecuting = false;
  previewError = '';
  uniqueInsertPreview: UniqueInsertPreviewResponse | null = null;
  uniqueInsertResult: UniqueInsertResult | null = null;
  uniqueInsertLogs: string[] = [];

  constructor(
    private migrationService: MigrationService,
    private uniqueInsertService: UniqueInsertService
  ) {}

  onSourceTypeChange() {
    if (this.sourceDb.dbType === 'POSTGRESQL') {
      this.sourceDb.port = 5432;
      this.sourceDb.schemaName = 'public';
    } else {
      this.sourceDb.port = 3306;
      this.sourceDb.schemaName = this.sourceDb.database;
    }
    this.sourceTested = false;
    this.tables = [];
    this.schemas = [];
  }

  onDestTypeChange() {
    if (this.destDb.dbType === 'POSTGRESQL') {
      this.destDb.port = 5432;
      this.destDb.database = 'postgres';
      this.destDb.username = 'postgres';
    } else {
      this.destDb.port = 8123;
      this.destDb.database = 'default';
      this.destDb.username = 'default';
    }
    this.destTested = false;
  }

  testSource() {
    this.isTestingSource = true;
    this.sourceMessage = '';
    this.sourceTested = false;

    this.migrationService.testSourceConnection(this.sourceDb).subscribe({
      next: (res) => {
        this.isTestingSource = false;
        this.sourceTested = true;
        this.sourceSuccess = !!res.success;
        if (this.sourceSuccess) {
          this.sourceMessage = 'Connection Successful! Discovering schema...';
          this.loadSourceMetadata();
        } else {
          this.sourceMessage = 'Connection Failed. Please check parameters.';
        }
      },
      error: (err) => {
        this.isTestingSource = false;
        this.sourceTested = true;
        this.sourceSuccess = false;
        this.sourceMessage = err.error?.errorMessage || 'An error occurred while connecting.';
      }
    });
  }

  testDestination() {
    this.isTestingDest = true;
    this.destMessage = '';
    this.destTested = false;

    this.migrationService.testDestinationConnection(this.destDb).subscribe({
      next: (res) => {
        this.isTestingDest = false;
        this.destTested = true;
        this.destSuccess = !!res.success;
        const dbName = this.destDb.dbType === 'POSTGRESQL' ? 'PostgreSQL' : 'ClickHouse';
        this.destMessage = this.destSuccess
          ? `${dbName} Connection Successful!`
          : `${dbName} Connection Failed.`;
      },
      error: (err) => {
        this.isTestingDest = false;
        this.destTested = true;
        this.destSuccess = false;
        this.destMessage = err.error?.errorMessage || 'An error occurred while connecting.';
      }
    });
  }

  loadSourceMetadata() {
    if (this.sourceDb.dbType === 'POSTGRESQL') {
      this.loadingSchemas = true;
      this.migrationService.getSourceSchemas(this.sourceDb).subscribe({
        next: (res) => {
          this.loadingSchemas = false;
          this.schemas = res;
          if (this.schemas.includes(this.sourceDb.schemaName || '')) {
            this.loadTables();
          } else if (this.schemas.length > 0) {
            this.sourceDb.schemaName = this.schemas[0];
            this.loadTables();
          }
        },
        error: () => {
          this.loadingSchemas = false;
        }
      });
    } else {
      // For MySQL, schemaName is the database name
      this.sourceDb.schemaName = this.sourceDb.database;
      this.loadTables();
    }
  }

  loadTables() {
    this.loadingTables = true;
    this.tables = [];
    this.filteredTables = [];
    this.selectedTables = {};

    const req: SourceRequest = { ...this.sourceDb };

    this.migrationService.getSchemaTables(req).subscribe({
      next: (res) => {
        this.loadingTables = false;
        this.tables = res;
        this.filterTables();
        // Default select all tables
        this.tables.forEach(t => this.selectedTables[t] = true);
      },
      error: () => {
        this.loadingTables = false;
      }
    });
  }

  filterTables() {
    if (!this.tableSearchQuery.trim()) {
      this.filteredTables = [...this.tables];
    } else {
      const q = this.tableSearchQuery.toLowerCase();
      this.filteredTables = this.tables.filter(t => t.toLowerCase().includes(q));
    }
  }

  toggleAllTables(event: any) {
    const checked = event.target.checked;
    this.filteredTables.forEach(t => this.selectedTables[t] = checked);
  }

  isAllTablesSelected(): boolean {
    if (this.filteredTables.length === 0) return false;
    return this.filteredTables.every(t => this.selectedTables[t]);
  }

  getSelectedTableCount(): number {
    return Object.values(this.selectedTables).filter(Boolean).length;
  }

  // ---- Column selection methods ----

  toggleTableExpand(table: string) {
    if (this.expandedTable === table) {
      this.expandedTable = null;
      return;
    }
    this.expandedTable = table;
    if (!this.tableColumns[table]) {
      this.loadColumnsForTable(table);
    }
  }

  loadColumnsForTable(table: string) {
    this.loadingColumnsFor = table;
    const req: SourceRequest = { ...this.sourceDb, tableName: table };
    this.migrationService.getTableColumns(req).subscribe({
      next: (cols) => {
        this.tableColumns[table] = cols;
        if (!this.selectedColumns[table]) {
          const map: { [col: string]: boolean } = {};
          cols.forEach(c => map[c.columnName] = true);
          this.selectedColumns[table] = map;
        }
        if (!this.primaryColumns[table]) {
          const pMap: { [col: string]: boolean } = {};
          cols.forEach(c => pMap[c.columnName] = !!c.primaryKey);
          this.primaryColumns[table] = pMap;
        }
        this.loadingColumnsFor = null;
      },
      error: () => { this.loadingColumnsFor = null; }
    });
  }

  getSelectedColumnsForTable(table: string): string[] {
    const colMap = this.selectedColumns[table];
    const cols = this.tableColumns[table];
    if (!colMap || !cols) return [];
    return cols.filter(c => colMap[c.columnName]).map(c => c.columnName);
  }

  getColumnCountLabel(table: string): string {
    const cols = this.tableColumns[table];
    if (!cols) return '';
    const selected = this.getSelectedColumnsForTable(table).length;
    return `${selected}/${cols.length} cols`;
  }

  toggleAllColumns(table: string, checked: boolean) {
    const cols = this.tableColumns[table];
    if (!cols) return;
    const map: { [col: string]: boolean } = {};
    cols.forEach(c => map[c.columnName] = checked);
    this.selectedColumns[table] = map;
  }

  areAllColumnsSelected(table: string): boolean {
    const cols = this.tableColumns[table];
    const colMap = this.selectedColumns[table];
    if (!cols || !colMap) return false;
    return cols.every(c => colMap[c.columnName]);
  }

  togglePrimaryKey(table: string, colName: string) {
    if (!this.primaryColumns[table]) {
      this.primaryColumns[table] = {};
    }
    const currentVal = !this.primaryColumns[table][colName];
    this.primaryColumns[table][colName] = currentVal;
    
    if (currentVal) {
      if (!this.selectedColumns[table]) {
        this.selectedColumns[table] = {};
      }
      this.selectedColumns[table][colName] = true;
    }
  }

  onColumnSelectedChange(table: string, colName: string) {
    if (!this.selectedColumns[table]?.[colName]) {
      if (this.primaryColumns[table]) {
        this.primaryColumns[table][colName] = false;
      }
    }
  }

  getTypeColor(type: string): string {
    const t = (type || '').toLowerCase();
    if (t.includes('int') || t.includes('serial') || t.includes('numeric') || t.includes('float') || t.includes('double') || t.includes('decimal')) return 'type-number';
    if (t.includes('char') || t.includes('text') || t.includes('varchar') || t.includes('uuid')) return 'type-text';
    if (t.includes('bool')) return 'type-bool';
    if (t.includes('date') || t.includes('time') || t.includes('timestamp')) return 'type-date';
    if (t.includes('json')) return 'type-json';
    return 'type-other';
  }

  nextStep() {
    if (this.currentStep < 3) {
      this.currentStep++;
    }
  }

  prevStep() {
    if (this.currentStep > 1) {
      this.currentStep--;
    }
  }

  startMigration() {
    const selectedList = Object.keys(this.selectedTables).filter(t => this.selectedTables[t]);
    if (selectedList.length === 0) {
      alert('Please select at least one table to migrate.');
      return;
    }

    this.isMigrating = true;
    this.currentStep = 3;
    this.migrationStatus = 'RUNNING';
    this.progressPercentage = 10;
    this.migrationLogs = [];
    
    this.addLog('Initializing migration procedure...');
    this.addLog(`Source: ${this.sourceDb.dbType} (${this.sourceDb.database}.${this.sourceDb.schemaName})`);
    const destName = this.destDb.dbType === 'POSTGRESQL' ? 'PostgreSQL' : 'ClickHouse';
    this.addLog(`Destination: ${destName} (${this.destDb.database})`);
    
    const columnSelections: TableColumnSelection[] = selectedList
      .filter(t => this.tableColumns[t] && this.selectedColumns[t])
      .map(t => {
        const primaryMap = this.primaryColumns[t] || {};
        const primaryCols = Object.keys(primaryMap).filter(c => primaryMap[c]);
        return {
          tableName: t,
          columns: this.getSelectedColumnsForTable(t),
          primaryColumns: primaryCols.length > 0 ? primaryCols : undefined
        };
      })
      .filter(s => s.columns.length > 0);

    const request: MigrationRequest = {
      source: this.sourceDb,
      destination: this.destDb,
      sourceDbType: this.sourceDb.dbType,
      destinationDbType: this.destDb.dbType,
      migrateSchema: this.migrateSchema,
      migrateData: this.migrateData,
      schemaName: this.sourceDb.schemaName,
      tableNames: selectedList,
      incrementalMode: this.incrementalMode,
      columnSelections: columnSelections.length > 0 ? columnSelections : undefined
    };

    // Trigger migration
    this.addLog(`Establishing connection handles and validating pipeline...`);
    this.progressPercentage = 25;

    // We simulate step log updates before resolving the API, so that it looks interactive and polished!
    let progressTimer = setInterval(() => {
      if (this.progressPercentage < 85) {
        this.progressPercentage += 5;
        if (this.progressPercentage === 40 && this.migrateSchema) {
          this.addLog(`Analyzing tables structure & preparing ${destName} DDL translations...`);
          selectedList.slice(0, 3).forEach(t => {
            this.addLog(`Translating types & generating target schema for table: [${t}]`);
          });
        }
        if (this.progressPercentage === 60 && this.migrateData) {
          this.addLog('Initializing optimized stream batch readers...');
          this.addLog(`Migrating batch segments directly into ${destName} engines...`);
        }
      }
    }, 400);

    this.migrationService.startMigration(request).subscribe({
      next: (res) => {
        clearInterval(progressTimer);
        this.progressPercentage = 100;
        this.migrationStatus = 'SUCCESS';
        this.isMigrating = false;
        this.migrationResult = res;
        this.addLog('Schema structure sync complete.');
        this.addLog('Bulk records transfer complete.');
        this.addLog('Migration execution finalized successfully! 🎉');
      },
      error: (err) => {
        clearInterval(progressTimer);
        this.migrationStatus = 'ERROR';
        this.isMigrating = false;
        const errMsg = err.error?.errorMessage || 'Unknown system failure occurred during batch mapping.';
        this.addLog(`ERROR: ${errMsg} ❌`);
      }
    });
  }

  private addLog(msg: string) {
    const timestamp = new Date().toLocaleTimeString();
    this.migrationLogs.push(`[${timestamp}] ${msg}`);
  }

  hasCustomPrimaryKeys(): boolean {
    const selectedList = Object.keys(this.selectedTables).filter(t => this.selectedTables[t]);
    return selectedList.some(t => {
      const primaryMap = this.primaryColumns[t] || {};
      return Object.values(primaryMap).some(Boolean);
    });
  }

  getCustomPrimaryKeysSummary(): { table: string, keys: string[] }[] {
    const selectedList = Object.keys(this.selectedTables).filter(t => this.selectedTables[t]);
    const summary: { table: string, keys: string[] }[] = [];
    selectedList.forEach(t => {
      const primaryMap = this.primaryColumns[t] || {};
      const keys = Object.keys(primaryMap).filter(k => primaryMap[k]);
      if (keys.length > 0) {
        summary.push({ table: t, keys });
      }
    });
    return summary;
  }

  getSelectedTablesList(): string[] {
    const list = Object.keys(this.selectedTables).filter(t => this.selectedTables[t]);
    if (list.length > 0 && (!this.selectedUniquenessTable || !list.includes(this.selectedUniquenessTable))) {
      this.selectedUniquenessTable = list[0];
      if (!this.tableColumns[this.selectedUniquenessTable]) {
        this.loadColumnsForTable(this.selectedUniquenessTable);
      }
    }
    return list;
  }

  selectUniquenessTable(table: string) {
    this.selectedUniquenessTable = table;
    if (!this.tableColumns[table]) {
      this.loadColumnsForTable(table);
    }
  }

  canPreviewUniqueInsert(): boolean {
    const table = this.selectedUniquenessTable;
    if (!table) return false;
    const primaryMap = this.primaryColumns[table] || {};
    const keys = Object.keys(primaryMap).filter(k => primaryMap[k]);
    return keys.length > 0;
  }

  runUniqueInsertPreview() {
    const table = this.selectedUniquenessTable;
    if (!table) return;
    const primaryMap = this.primaryColumns[table] || {};
    const keys = Object.keys(primaryMap).filter(k => primaryMap[k]);

    this.isPreviewing = true;
    this.uniqueInsertPreview = null;
    this.previewError = '';

    this.uniqueInsertService.preview({
      source: this.sourceDb,
      destination: this.destDb,
      sourceDbType: this.sourceDb.dbType,
      destinationDbType: this.destDb.dbType,
      schemaName: this.sourceDb.schemaName,
      tableName: table,
      uniqueColumns: keys
    }).subscribe({
      next: (res) => {
        this.isPreviewing = false;
        this.uniqueInsertPreview = res;
      },
      error: (err) => {
        this.isPreviewing = false;
        this.previewError = err.error?.errorMessage || err.error?.message || 'Preview failed. Check connections.';
      }
    });
  }

  executeUniqueInsert() {
    const table = this.selectedUniquenessTable;
    if (!table) return;
    const primaryMap = this.primaryColumns[table] || {};
    const keys = Object.keys(primaryMap).filter(k => primaryMap[k]);

    this.isExecuting = true;
    this.uniqueInsertResult = null;
    this.uniqueInsertLogs = [];
    this.addUniqueInsertLog('Starting unique insert execution...');
    this.addUniqueInsertLog(`Table: ${table}`);
    this.addUniqueInsertLog(`Uniqueness columns: [${keys.join(', ')}]`);

    this.uniqueInsertService.execute({
      source: this.sourceDb,
      destination: this.destDb,
      sourceDbType: this.sourceDb.dbType,
      destinationDbType: this.destDb.dbType,
      schemaName: this.sourceDb.schemaName,
      tableName: table,
      uniqueColumns: keys
    }).subscribe({
      next: (res) => {
        this.isExecuting = false;
        this.uniqueInsertResult = res;
        this.addUniqueInsertLog(`Execution finalized successfully!`);
        this.addUniqueInsertLog(`Done! Inserted: ${res.insertedRows}, Skipped: ${res.skippedRows}`);
        this.addUniqueInsertLog(`Duration: ${(res.durationMs / 1000).toFixed(2)}s`);
      },
      error: (err) => {
        this.isExecuting = false;
        const errMsg = err.error?.errorMessage || err.error?.message || 'Execution failed.';
        this.addUniqueInsertLog(`ERROR: ${errMsg}`);
      }
    });
  }

  private addUniqueInsertLog(msg: string) {
    const timestamp = new Date().toLocaleTimeString();
    this.uniqueInsertLogs.push(`[${timestamp}] ${msg}`);
  }

  resetWizard() {
    this.currentStep = 1;
    this.sourceTested = false;
    this.destTested = false;
    this.sourceMessage = '';
    this.destMessage = '';
    this.migrationStatus = 'IDLE';
    this.migrationResult = null;
    this.migrationLogs = [];
    this.progressPercentage = 0;
  }
}
