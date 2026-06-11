import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, RouterModule],
  templateUrl: './dashboard.component.html',
  styleUrls: ['./dashboard.component.css']
})
export class DashboardComponent {
  stats = [
    { label: 'Total Migrated Rows', value: '14.2M+', icon: 'database-stack', color: 'primary' },
    { label: 'Average Sync Speed', value: '85,000 r/s', icon: 'zap', color: 'secondary' },
    { label: 'Supported Engines', value: 'Postgres / MySQL / ClickHouse', icon: 'network', color: 'accent' },
    { label: 'Average Success Rate', value: '99.98%', icon: 'shield-check', color: 'success' }
  ];

  features = [
    {
      title: 'High Performance Batching',
      description: 'Stream millions of rows with optimized buffer batch insertion directly into ClickHouse.',
      icon: '⚡'
    },
    {
      title: 'Auto-Inferred Schema Migration',
      description: 'Automatically maps PostgreSQL and MySQL data types directly to optimized ClickHouse equivalents.',
      icon: '⚙️'
    },
    {
      title: 'Real-time Migration Diagnostics',
      description: 'Monitor row-by-row status, validation logs, and errors in a simple step-by-step wizard.',
      icon: '📊'
    },
    {
      title: 'Schema Designer',
      description: 'Create ClickHouse databases, tables, and columns from scratch — database creation is optional.',
      icon: '🗄️'
    },
    {
      title: 'Table Combine',
      description: 'Merge 2+ tables via drag-and-drop or custom SQL. Creates a new table and copies combined data.',
      icon: '🧩'
    },
    {
      title: 'Unique Column Insert',
      description: 'Select specific columns as the uniqueness key — only rows not already in the destination are inserted.',
      icon: '🔑'
    }
  ];
}
