package com.intern.team_activity_portal;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties
@EntityScan(basePackages = "com.intern.team_activity_portal.Entity")
public class TeamActivityPortalApplication {

    public static void main(String[] args) {
        SpringApplication.run(TeamActivityPortalApplication.class, args);
    }
}