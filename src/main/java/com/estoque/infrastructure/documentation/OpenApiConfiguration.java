package com.estoque.infrastructure.documentation;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.info.License;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "API de Gestão de Estoque",
                version = "v1",
                description = "API para cadastros, consulta de estoque e registro de movimentações.",
                contact = @Contact(name = "Equipe de Estoque"),
                license = @License(name = "Uso interno")))
public class OpenApiConfiguration {
}
