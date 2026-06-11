package com.data.migration.service;

import com.data.migration.model.*;

import java.util.List;

public interface TableCombineService {

    CombinePreviewResponse previewDragDrop(
            DragDropCombineRequest request
    );

    CombinePreviewResponse executeDragDrop(
            DragDropCombineRequest request
    );

    CombinePreviewResponse previewSql(
            SqlCombineRequest request
    );

    CombinePreviewResponse executeSql(
            SqlCombineRequest request
    );

    List<ColumnDefinitionDTO> mergeTableColumns(
            SchemaConnectionRequest request,
            List<TableColumnSelection> sources
    );

    String buildSqlQuery(SqlBuildRequest request);
}
