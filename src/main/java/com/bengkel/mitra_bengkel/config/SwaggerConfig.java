package com.bengkel.mitra_bengkel.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.Components;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class SwaggerConfig {
    
    @Value("${server.port:8080}")
    private String serverPort;
    
    @Bean
    public OpenAPI customOpenAPI() {
        Server server = new Server();
        server.setUrl("http://localhost:" + serverPort);
        server.setDescription("Development Server");
        
        Contact contact = new Contact();
        contact.setEmail("admin@bengkel.com");
        contact.setName("Bengkel Admin");
        contact.setUrl("https://bengkel.com");
        
        License license = new License()
                .name("MIT License")
                .url("https://choosealicense.com/licenses/mit/");
        
        Info info = new Info()
                .title("Mitra Bengkel API")
                .version("1.0.0")
                .contact(contact)
                .description("API untuk sistem manajemen bengkel yang menyediakan layanan untuk mengelola data barang, inventory, dan operasi bengkel lainnya. API ini menggunakan teknologi asynchronous dengan CompletableFuture untuk performa yang optimal.")
                .termsOfService("https://bengkel.com/terms")
                .license(license);
        
        // JWT Security Scheme
        SecurityScheme jwtSecurityScheme = new SecurityScheme()
                .type(SecurityScheme.Type.HTTP)
                .scheme("bearer")
                .bearerFormat("JWT")
                .name("Authorization")
                .description("JWT Bearer Token");
        
        // Security Requirement
        SecurityRequirement securityRequirement = new SecurityRequirement()
                .addList("Bearer Authentication");
        
        return new OpenAPI()
                .info(info)
                .servers(List.of(server))
                .components(new Components()
                        .addSecuritySchemes("Bearer Authentication", jwtSecurityScheme))
                .addSecurityItem(securityRequirement);
    }
}