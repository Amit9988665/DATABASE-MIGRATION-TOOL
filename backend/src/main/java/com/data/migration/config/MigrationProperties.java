package com.data.migration.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "migration")
public class MigrationProperties {

    private Integer batchSize = 10000;

    private Integer threadPoolSize = 10;

    private Boolean createDatabase = true;

    private Boolean createTables = true;
}