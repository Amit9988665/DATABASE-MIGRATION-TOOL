package com.data.migration.controller;

import com.data.migration.model.DatabaseConnectionDTO;
import com.data.migration.model.MigrationRequest;
import com.data.migration.model.MigrationResponse;
import com.data.migration.model.SourceRequest;
import com.data.migration.service.ConnectionTestService;
import com.data.migration.service.MigrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/migration")
@RequiredArgsConstructor
public class MigrationController {

    private final MigrationService migrationService;

    private final ConnectionTestService connectionTestService;

    @PostMapping("/test-source")
    public ResponseEntity<MigrationResponse> testSourceConnection(
            @RequestBody SourceRequest request) {

        boolean connected =
                connectionTestService
                        .testSourceConnection(request);

        return ResponseEntity.ok(
                MigrationResponse.builder()
                        .success(connected)
                        .build()
        );
    }

    @PostMapping("/test-destination")
    public ResponseEntity<MigrationResponse> testDestinationConnection(
            @RequestBody DatabaseConnectionDTO request) {

        boolean connected =
                connectionTestService
                        .testDestinationConnection(request);

        return ResponseEntity.ok(
                MigrationResponse.builder()
                        .success(connected)
                        .build()
        );
    }

    @PostMapping("/start")
    public ResponseEntity<MigrationResponse> startMigration(
            @RequestBody MigrationRequest request) {

        migrationService.migrate(request);

        return ResponseEntity.ok(
                MigrationResponse.builder()
                        .success(true)
                        .build()
        );
    }


        @PostMapping("/full")
        public ResponseEntity<String> migrate(
                @RequestBody MigrationRequest request) {

            migrationService.migrate(request);

            return ResponseEntity.ok(
                    "Migration completed successfully"
            );
        }

    @GetMapping("/ping")
    public String ping() {
        return "Migration Controller Loaded";
    }

    @PostMapping("/table")
    public ResponseEntity<String> migrateSingleTable(
            @RequestBody MigrationRequest request) {

        migrationService.migrate(request);

        return ResponseEntity.ok(
                "Selected tables migrated successfully"
        );
    }
}