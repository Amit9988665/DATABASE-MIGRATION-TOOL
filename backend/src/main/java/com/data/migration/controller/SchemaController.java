package com.data.migration.controller;

import com.data.migration.model.*;
import com.data.migration.service.SchemaDesignService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/schema")
@RequiredArgsConstructor
public class SchemaController {

    private final SchemaDesignService schemaDesignService;

    @PostMapping("/test-connection")
    public ResponseEntity<MigrationResponse> testConnection(
            @RequestBody SchemaConnectionRequest request) {

        boolean connected =
                schemaDesignService.testConnection(request);

        return ResponseEntity.ok(
                MigrationResponse.builder()
                        .success(connected)
                        .build()
        );
    }

    @PostMapping("/databases")
    public ResponseEntity<List<String>> getDatabases(
            @RequestBody SchemaConnectionRequest request) {

        return ResponseEntity.ok(
                schemaDesignService.getDatabases(request)
        );
    }

    @PostMapping("/schemas")
    public ResponseEntity<List<String>> getSchemas(
            @RequestBody SchemaConnectionRequest request) {

        return ResponseEntity.ok(
                schemaDesignService.getSchemas(request)
        );
    }

    @PostMapping("/tables")
    public ResponseEntity<List<String>> getTables(
            @RequestBody SchemaConnectionRequest request) {

        return ResponseEntity.ok(
                schemaDesignService.getTables(request)
        );
    }

    @PostMapping("/database")
    public ResponseEntity<SchemaOperationResponse> createDatabase(
            @RequestBody CreateDatabaseRequest request) {

        return ResponseEntity.ok(
                schemaDesignService.createDatabase(request)
        );
    }

    @PostMapping("/pg-schema")
    public ResponseEntity<SchemaOperationResponse> createSchema(
            @RequestBody CreateSchemaRequest request) {

        return ResponseEntity.ok(
                schemaDesignService.createSchema(request)
        );
    }

    @PostMapping("/table")
    public ResponseEntity<SchemaOperationResponse> createTable(
            @RequestBody CreateTableRequest request) {

        return ResponseEntity.ok(
                schemaDesignService.createTable(request)
        );
    }

    @PostMapping("/table/preview")
    public ResponseEntity<SchemaOperationResponse> previewTable(
            @RequestBody CreateTableRequest request) {

        request.setExecute(false);

        return ResponseEntity.ok(
                schemaDesignService.createTable(request)
        );
    }

    @PostMapping("/column")
    public ResponseEntity<SchemaOperationResponse> addColumn(
            @RequestBody AddColumnRequest request) {

        return ResponseEntity.ok(
                schemaDesignService.addColumn(request)
        );
    }

    @PostMapping("/column/preview")
    public ResponseEntity<SchemaOperationResponse> previewColumn(
            @RequestBody AddColumnRequest request) {

        request.setExecute(false);

        return ResponseEntity.ok(
                schemaDesignService.addColumn(request)
        );
    }

    @PostMapping("/columns")
    public ResponseEntity<List<DestinationColumnInfo>> getColumns(
            @RequestBody SchemaConnectionRequest request,
            @RequestParam String tableName) {

        return ResponseEntity.ok(
                schemaDesignService.getTableColumns(
                        request,
                        tableName
                )
        );
    }

    @GetMapping("/column-types")
    public ResponseEntity<List<String>> getColumnTypes(
            @RequestParam(defaultValue = "CLICKHOUSE")
            DatabaseType dbType) {

        return ResponseEntity.ok(
                schemaDesignService.getSupportedColumnTypes(dbType)
        );
    }
}
