package com.euro6.backend.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({
    SemanticScholarProperties.class,
    AppProperties.class,
    PublicationsSyncScheduleProperties.class
})
public class ConfigurationBeans {}
