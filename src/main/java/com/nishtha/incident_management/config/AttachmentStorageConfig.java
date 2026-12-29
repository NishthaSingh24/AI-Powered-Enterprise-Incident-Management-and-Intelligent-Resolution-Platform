
package com.nishtha.incident_management.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
public class AttachmentStorageConfig {

    @Bean
    public Path attachmentStorageLocation() {
        return Paths.get("uploads", "incident-attachments")
                .toAbsolutePath()
                .normalize();
    }
}
