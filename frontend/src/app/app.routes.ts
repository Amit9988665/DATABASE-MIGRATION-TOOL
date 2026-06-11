import { Routes } from '@angular/router';
import { DashboardComponent } from './components/dashboard/dashboard.component';
import { MigrationWizardComponent } from './components/migration-wizard/migration-wizard.component';
import { SchemaDesignerComponent } from './components/schema-designer/schema-designer.component';
import { TableCombineComponent } from './components/table-combine/table-combine.component';

export const routes: Routes = [
  { path: '', component: DashboardComponent },
  { path: 'wizard', component: MigrationWizardComponent },
  { path: 'schema', component: SchemaDesignerComponent },
  { path: 'combine', component: TableCombineComponent },
  { path: '**', redirectTo: '' }
];
