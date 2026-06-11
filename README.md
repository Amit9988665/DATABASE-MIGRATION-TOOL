# Database Migration Suite

A full-stack application for migrating data between relational databases (PostgreSQL, MySQL) and ClickHouse analytics engine.

---

## Project Structure

```
DatabaseMigrationSuite/
├── backend/                  ← Spring Boot 3.5  (Java 21+, Maven)
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/data/migration/
│   │   │   │   ├── config/           JDBC factories, CORS, properties
│   │   │   │   ├── controller/       REST API endpoints
│   │   │   │   ├── exception/        Global error handling
│   │   │   │   ├── mapper/           Type mappers (PG/MySQL → ClickHouse)
│   │   │   │   ├── metadata/         Schema metadata extractors
│   │   │   │   ├── model/            DTOs & request/response models
│   │   │   │   ├── repository/       Data access interfaces
│   │   │   │   ├── repositoryimpl/   Data access implementations
│   │   │   │   ├── schema/           DDL generators & schema operations
│   │   │   │   ├── service/          Business logic interfaces
│   │   │   │   ├── serviceimpl/      Business logic implementations
│   │   │   │   └── util/             SQL builders, validators, utilities
│   │   │   └── resources/
│   │   │       └── application.properties
│   │   └── test/
│   ├── pom.xml
│   ├── mvnw / mvnw.cmd
│   └── .mvn/wrapper/
│
├── frontend/                 ← Angular 17  (Node 18+, npm)
│   ├── src/
│   │   ├── app/
│   │   │   ├── components/
│   │   │   │   ├── dashboard/
│   │   │   │   ├── migration-wizard/
│   │   │   │   ├── schema-designer/
│   │   │   │   └── table-combine/
│   │   │   ├── models/              TypeScript interfaces
│   │   │   └── services/            HTTP API clients
│   │   ├── styles.css               Global design system
│   │   ├── index.html
│   │   └── main.ts
│   ├── angular.json
│   ├── package.json
│   ├── proxy.conf.json          Dev proxy: /api → localhost:8080
│   └── tsconfig.json
│
└── README.md                 ← This file
```

---

## Prerequisites

| Tool      | Version  |
|-----------|----------|
| Java      | 21+      |
| Maven     | via `mvnw` (no install needed) |
| Node.js   | 18+      |
| npm       | 9+       |

---

## Running the Application

### 1 — Start the Backend (Spring Boot)

```bash
cd backend
./mvnw spring-boot:run          # Linux / macOS
mvnw.cmd spring-boot:run        # Windows
```

The API starts on **http://localhost:8080**

### 2 — Start the Frontend (Angular)

```bash
cd frontend
npm install                     # first time only
npm start                       # runs ng serve --proxy-config proxy.conf.json
```

The UI starts on **http://localhost:4200**

All `/api/*` requests from the frontend are automatically proxied to the backend.

---

## API Endpoints

| Controller                  | Base Path              | Purpose                        |
|-----------------------------|------------------------|--------------------------------|
| MigrationController         | `/api/migration`       | Run full table migrations      |
| SourceMetadataController    | `/api/migration`       | Explore source DB schemas      |
| DestinationMetadataController | `/api/migration`     | Explore destination DB         |
| SchemaController            | `/api/schema`          | Create databases/tables/columns|
| TableCombineController      | `/api/combine`         | Merge tables via drag-drop/SQL |

---

## Features

- **Migration Wizard** — 3-step wizard to migrate PostgreSQL/MySQL tables to ClickHouse
- **Schema Designer** — Create databases, schemas, tables, and columns visually
- **Table Combine** — Merge 2+ tables using drag-and-drop or custom SQL queries
- **Real-time Logging** — Terminal-style console output during migration
- **Type Mapping** — Automatic PostgreSQL/MySQL → ClickHouse type conversion

---

## Tech Stack

**Backend**
- Spring Boot 3.5 + Spring Web
- Spring JDBC (direct JDBC templates, no ORM)
- PostgreSQL JDBC Driver
- MySQL Connector/J
- ClickHouse JDBC Driver

**Frontend**
- Angular 17 (standalone components)
- Angular Router + Forms
- Custom CSS design system (dark glassmorphism theme)
- Vite build toolchain
