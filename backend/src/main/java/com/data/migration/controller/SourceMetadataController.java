package com.data.migration.controller;

import com.data.migration.model.ColumnMetadata;
import com.data.migration.model.SourceRequest;
import com.data.migration.service.SourceMetadataService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/migration/source")
@RequiredArgsConstructor
public class SourceMetadataController {

    private final SourceMetadataService sourceMetadataService;

    @PostMapping("/databases")
    public List<String> getDatabases(
            @RequestBody SourceRequest request) {

        return sourceMetadataService.getDatabases(
                request
        );
    }

    @PostMapping("/tables")
    public List<String> getTables(
            @RequestBody SourceRequest request) {

        return sourceMetadataService.getTables(
                request
        );
    }

    @PostMapping("/schemas")
    public List<String> getSchemas(
            @RequestBody SourceRequest request) {

        return sourceMetadataService.getSchemas(
                request
        );
    }

    @PostMapping("/schema/tables")
    public List<String> getSchemaTables(
            @RequestBody SourceRequest request) {

        return sourceMetadataService.getSchemaTables(
                request
        );
    }

    @PostMapping("/table-columns")
    public List<ColumnMetadata> getTableColumns(
            @RequestBody SourceRequest request) {

        return sourceMetadataService.getTableColumns(
                request
        );
    }
}