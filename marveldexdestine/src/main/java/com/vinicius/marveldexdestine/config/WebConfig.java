package com.vinicius.marveldexdestine.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Configurações Web da API:
 * 1. Libera o acesso HTTP aos sprites salvos localmente.
 * 2. Define política segura de CORS apenas para as portas do Frontend local.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // Mapeia requisições GET /sprites/arquivo.png para a pasta física uploads/sprites/
        registry.addResourceHandler("/sprites/**")
                .addResourceLocations("file:uploads/sprites/");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        // Permite apenas origens conhecidas (Vite React :5173 e Angular :4200)
        registry.addMapping("/api/**")
                .allowedOrigins("http://localhost:5173", "http://localhost:4200")
                .allowedMethods("GET", "POST", "PUT", "DELETE")
                .allowedHeaders("*");

    }
}