package com.miguelsouza.pagamentos.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;

import java.util.List;

@Configuration
public class OpenApiConfig {

    public static final String BEARER_AUTH = "bearerAuth";

    @Bean
    public OpenAPI pagamentosOpenApi(
            @Value("${api.gateway-url:http://localhost:8085}")
            String gatewayUrl
    ) {

        return new OpenAPI()

                .info(new Info()
                        .title("ICompras | API de Pagamentos")
                        .version("1.0.0")
                        .description("""
                                API REST para gerenciamento de
                                transacoes financeiras.

                                Funcionalidades:
                                - Criacao de pagamentos PIX.
                                - Consulta de transacoes.
                                - Integracao com Juntos Se Faz.
                                - Controle de idempotencia.
                                - Simulacao de pagamentos em sandbox.
                                - Autenticacao JWT.
                                - Processamento assincrono com Kafka.

                                Nenhuma transacao representa
                                movimentacao financeira real.
                                """)
                        .contact(new Contact()
                                .name("Equipe de Desenvolvimento")
                                .url("https://github.com/MiguelSouza011/icompras")))

                .servers(List.of(
                        new Server()
                                .url(gatewayUrl)
                                .description("API Gateway")
                ))

                .components(new Components()
                        .addSecuritySchemes(
                                BEARER_AUTH,
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description("""
                                                Token obtido atraves
                                                do endpoint /auth/login.
                                                """)
                        ));
    }
}