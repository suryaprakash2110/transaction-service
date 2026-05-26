package com.financial.transaction.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenAPIConfig {

    @Bean
    public OpenAPI financialOpenAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("Financial Transaction Processing Service API")
                .description("Production-grade financial transaction processing system")
                .version("v1.0.0")
                .contact(new Contact()
                    .name("Financial Team")
                    .email("support@financial.com")
                    .url("https://financial.com"))
                .license(new License()
                    .name("Apache 2.0")
                    .url("http://springdoc.org")))
            .servers(List.of(
                new Server().url("http://localhost:8080").description("Local Server"),
                new Server().url("https://api.financial.com").description("Production Server")
            ));
    }
}