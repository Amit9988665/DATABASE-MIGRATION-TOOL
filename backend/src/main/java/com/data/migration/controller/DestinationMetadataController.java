package com.data.migration.controller;

import com.data.migration.model.DatabaseConnectionDTO;
import com.data.migration.service.DestinationMetadataService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/migration/destination")
@RequiredArgsConstructor
public class DestinationMetadataController {

    private final DestinationMetadataService destinationMetadataService;

    @PostMapping("/databases")
    public List<String> getDatabases(
            @RequestBody DatabaseConnectionDTO request) {

        return destinationMetadataService
                .getDatabases(request);
    }

    @PostMapping("/tables")
    public List<String> getTables(
            @RequestBody DatabaseConnectionDTO request) {

        return destinationMetadataService
                .getTables(request);
    }
}