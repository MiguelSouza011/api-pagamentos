package com.miguelsouza.produtos.config;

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
    public OpenAPI produtosOpenApi(
            @Value("${api.gateway-url:http://localhost:8085}")
            String gatewayUrl
    ) {

        return new OpenAPI()

                .info(new Info()
                        .title("ICompras | API de Produtos")
                        .version("1.0.0")
                        .description("""
                                Microsservico responsavel pelo
                                gerenciamento do catalogo de produtos.

                                Funcionalidades:
                                - Cadastro de produtos.
                                - Consulta de produtos ativos.
                                - Atualizacao de dados e precos.
                                - Exclusao logica.
                                - Controle de acesso por JWT.

                                Os valores unitarios cadastrados
                                sao utilizados pelo microsservico
                                de pedidos para calcular o valor
                                das transacoes financeiras.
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
