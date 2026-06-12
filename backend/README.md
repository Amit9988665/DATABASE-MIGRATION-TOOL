# Database-migration-tool

A full-stack database migration suite for PostgreSQL, MySQL, and ClickHouse.

## Features

- **Migration Wizard** — migrate data between supported databases
- **Schema Designer** — create databases, schemas, tables, and columns
- **Table Combine** — merge tables via drag-and-drop or SQL (with visual query builder)
- **Connection Testing** — validate source and destination connections

## Tech Stack

- **Backend:** Spring Boot 3.5, Java 21
- **Frontend:** Angular 17

## Getting Started

### Backend

```bash
./mvnw spring-boot:run
```

Runs on `http://localhost:8080`

### Frontend

```bash
cd frontend
npm install
npm start
```

Runs on `http://localhost:4200`
