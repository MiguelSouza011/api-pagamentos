package com.miguelsouza.pedidos.config;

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
    public OpenAPI pedidosOpenApi(
            @Value("${api.gateway-url:http://localhost:8085}")
            String gatewayUrl
    ) {

        return new OpenAPI()

                .info(new Info()
                        .title("ICompras | API de Pedidos")
                        .version("1.0.0")
                        .description("""
                                Microsservico responsavel pelo
                                gerenciamento de pedidos.

                                Funcionalidades:
                                - Criacao de pedidos.
                                - Consulta de pedidos.
                                - Validacao de clientes e produtos.
                                - Calculo do valor total.
                                - Controle de propriedade.
                                - Integracao com Pagamentos.
                                - Processamento de eventos Kafka.
                                - Transactional Inbox.

                                Os valores dos produtos sao
                                consultados diretamente no catalogo.

                                A confirmacao do pagamento ocorre
                                de forma assincrona.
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
