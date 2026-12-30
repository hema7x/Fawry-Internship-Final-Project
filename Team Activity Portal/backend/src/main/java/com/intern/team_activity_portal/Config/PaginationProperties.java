package com.intern.team_activity_portal.Config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "app.pagination")
@Getter
@Setter
public class PaginationProperties {
    private int defaultSize = 10;
}