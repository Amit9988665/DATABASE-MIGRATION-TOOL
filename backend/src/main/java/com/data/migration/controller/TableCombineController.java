package com.data.migration.controller;

import com.data.migration.model.*;
import com.data.migration.service.TableCombineService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/combine")
@RequiredArgsConstructor
public class TableCombineController {

    private final TableCombineService tableCombineService;

    @PostMapping("/drag-drop/preview")
    public ResponseEntity<CombinePreviewResponse> previewDragDrop(
            @RequestBody DragDropCombineRequest request) {

        return ResponseEntity.ok(
                tableCombineService.previewDragDrop(request)
        );
    }

    @PostMapping("/drag-drop/execute")
    public ResponseEntity<CombinePreviewResponse> executeDragDrop(
            @RequestBody DragDropCombineRequest request) {

        return ResponseEntity.ok(
                tableCombineService.executeDragDrop(request)
        );
    }

    @PostMapping("/sql/preview")
    public ResponseEntity<CombinePreviewResponse> previewSql(
            @RequestBody SqlCombineRequest request) {

        return ResponseEntity.ok(
                tableCombineService.previewSql(request)
        );
    }

    @PostMapping("/sql/execute")
    public ResponseEntity<CombinePreviewResponse> executeSql(
            @RequestBody SqlCombineRequest request) {

        return ResponseEntity.ok(
                tableCombineService.executeSql(request)
        );
    }

    @PostMapping("/columns/merge")
    public ResponseEntity<List<ColumnDefinitionDTO>> mergeColumns(
            @RequestBody DragDropCombineRequest request) {

        return ResponseEntity.ok(
                tableCombineService.mergeTableColumns(
                        request,
                        request.getSourceTables()
                )
        );
    }

    @PostMapping("/sql/build")
    public ResponseEntity<Map<String, String>> buildSql(
            @RequestBody SqlBuildRequest request) {

        String sql = tableCombineService.buildSqlQuery(request);

        return ResponseEntity.ok(
                Map.of(
                        "sql",
                        sql,
                        "message",
                        "Query generated successfully"
                )
        );
    }
}
