package com.data.migration.model;

import lombok.Data;

@Data
public class JoinKeyDTO {

    private String leftTable;

    private String leftColumn;

    private String rightTable;

    private String rightColumn;
}
