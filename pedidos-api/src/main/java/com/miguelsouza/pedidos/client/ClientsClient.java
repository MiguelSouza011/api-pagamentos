package com.miguelsouza.pedidos.client;

import com.miguelsouza.pedidos.client.representation.ClienteRepresentation;
import com.miguelsouza.pedidos.config.FeignClientInterceptorConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(
        name = "clientes",
        url = "${miguelsouza.pedidos.clients.clientes.url}"
)
public interface ClientsClient {

    @GetMapping("/{codigo}")
    ResponseEntity<ClienteRepresentation> obterDados(
            @PathVariable Long codigo,
            @RequestHeader("Authorization") String authorization);
}
