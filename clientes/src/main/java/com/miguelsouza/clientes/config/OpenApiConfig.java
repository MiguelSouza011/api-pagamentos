package com.miguelsouza.clientes.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI clientesOpenApi(
            @Value("${api.gateway-url:http://localhost:8085}")
            String gatewayUrl
    ) {

        return new OpenAPI()

                .info(new Info()
                        .title("ICompras | API de Clientes")
                        .version("1.0.0")
                        .description("""
                                Microsservico responsavel pela
                                autenticacao e gerenciamento de clientes.

                                Funcionalidades:
                                - Registro de usuarios.
                                - Autenticacao JWT.
                                - Cadastro e consulta de clientes.
                                - Atualizacao cadastral.
                                - Exclusao logica.
                                - Controle de acesso por perfis.

                                Perfis disponiveis:
                                VENDEDOR, GERENTE e ADMIN.
                                """)
                        .contact(new Contact()
                                .name("ICompras")
                                .url("https://github.com/MiguelSouza011/icompras")))

                .servers(List.of(
                        new Server()
                                .url(gatewayUrl)
                                .description("API Gateway")
                ))

                .components(new Components()
                        .addSecuritySchemes(
                                "bearerAuth",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description("""
                                                Token obtido atraves
                                                de POST /auth/login.
                                                """)
                        ));
    }
}
