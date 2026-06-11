package com.data.migration.model;

import lombok.Data;

@Data
public class DatabaseConnectionDTO {

    private String host;
    private Integer port;
    private String database;
    private String username;
    private String password;
    private Boolean sslEnabled;
    private DatabaseType dbType;
}