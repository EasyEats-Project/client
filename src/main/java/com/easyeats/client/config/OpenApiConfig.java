package com.easyeats.client.config;

import io.swagger.v3.oas.models.ExternalDocumentation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Metadados da documentação OpenAPI (Swagger UI em /swagger-ui.html, JSON em /v3/api-docs).
 * Valores de ambiente podem ser sobrescritos por propriedades {@code app.openapi.*}.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI clientOpenAPI(
            @Value("${app.openapi.version:1.0.0}") String version,
            @Value("${app.openapi.server-url:http://localhost:${server.port:8084}}") String serverUrl,
            @Value("${app.openapi.server-description:Servidor local}") String serverDescription,
            @Value("${app.openapi.contact.name:Easy-Eats}") String contactName,
            @Value("${app.openapi.contact.email:}") String contactEmail,
            @Value("${app.openapi.contact.url:}") String contactUrl) {

        Contact contact = new Contact().name(contactName);
        if (!contactEmail.isBlank()) {
            contact.email(contactEmail);
        }
        if (!contactUrl.isBlank()) {
            contact.url(contactUrl);
        }

        return new OpenAPI()
                .info(new Info()
                        .title("Easy-Eats · Client API")
                        .version(version)
                        .summary("API de clientes (empresas) do Super Admin")
                        .description("""
                                Gerenciamento da entidade **Cliente** (empresas) do Super Admin.

                                - Cadastro, consulta, listagem paginada, atualização e exclusão lógica.
                                - O CNPJ aceita formato numérico e alfanumérico, com ou sem máscara, e é único.
                                - A exclusão apenas marca o cliente como `INATIVO`.
                                - Erros seguem o padrão **RFC 9457** (`application/problem+json`).

                                > API interna, sem autenticação própria por enquanto. A autorização por token (JWT) \
                                será adicionada em uma etapa futura.""")
                        .contact(contact)
                        .license(new License().name("Proprietary")))
                .servers(List.of(new Server().url(serverUrl).description(serverDescription)))
                .tags(List.of(new Tag()
                        .name("Client")
                        .description("Gerenciamento de clientes (empresas)")))
                .externalDocs(new ExternalDocumentation()
                        .description("RFC 9457 - Problem Details for HTTP APIs")
                        .url("https://www.rfc-editor.org/rfc/rfc9457"));
    }
}
