package com.data.migration.controller;

import com.data.migration.model.UniqueInsertPreviewResponse;
import com.data.migration.model.UniqueInsertRequest;
import com.data.migration.model.UniqueInsertResult;
import com.data.migration.serviceimpl.UniqueInsertServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/unique-insert")
@RequiredArgsConstructor
public class UniqueInsertController {

    private final UniqueInsertServiceImpl uniqueInsertService;

    @PostMapping("/preview")
    public ResponseEntity<UniqueInsertPreviewResponse> preview(
            @RequestBody UniqueInsertRequest request) {

        return ResponseEntity.ok(uniqueInsertService.preview(request));
    }

    @PostMapping("/execute")
    public ResponseEntity<UniqueInsertResult> execute(
            @RequestBody UniqueInsertRequest request) {

        return ResponseEntity.ok(uniqueInsertService.execute(request));
    }
}
