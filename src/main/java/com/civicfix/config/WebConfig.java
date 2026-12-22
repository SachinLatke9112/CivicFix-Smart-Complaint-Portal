package com.civicfix.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Exposes the external local uploads folder under /uploads/complaints/**
 * so uploaded photos can be rendered inside <img> tags.
 * Access is restricted to authenticated users by SecurityConfig.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${civicfix.upload.dir}")
    private String uploadDir;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
        String locationUri = uploadPath.toUri().toString();

        registry.addResourceHandler("/uploads/complaints/**")
                .addResourceLocations(locationUri);
    }
}
