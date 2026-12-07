package com.rag.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Defines descriptive metadata for the REST API documentation. */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI ragOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Enterprise RAG Knowledge Assistant API")
                        .version("0.1.0")
                        .description("Spring AI RAG API with document ingestion, source-grounded chat, streaming, and evaluation metrics."));
    }
}
