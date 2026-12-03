package com.miguelsouza.pagamentos.client;

import com.miguelsouza.pagamentos.config.JuntosSeFazConfig;
import com.miguelsouza.pagamentos.dtos.GatewayAcaoRequest;
import com.miguelsouza.pagamentos.dtos.GatewayPagamentoRequest;
import com.miguelsouza.pagamentos.dtos.GatewayPagamentoResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(
        name = "juntos-se-faz",
        url = "${integrations.juntos-se-faz.url}",
        configuration = JuntosSeFazConfig.class
)
public interface JuntosSeFazClient {

    @PostMapping("/payments")
    GatewayPagamentoResponse criarPagamento(
            @RequestBody GatewayPagamentoRequest request
    );

    @GetMapping("/payments/{id}")
    GatewayPagamentoResponse consultarPagamento(
            @PathVariable("id") String id
    );

    @PostMapping("/payments/{id}/approve")
    GatewayPagamentoResponse aprovarPagamento(
            @PathVariable("id") String id,
            @RequestBody GatewayAcaoRequest request
    );

    @PostMapping("/payments/{id}/decline")
    GatewayPagamentoResponse recusarPagamento(
            @PathVariable("id") String id,
            @RequestBody GatewayAcaoRequest request
    );

    @PostMapping("/payments/{id}/cancel")
    GatewayPagamentoResponse cancelarPagamento(
            @PathVariable("id") String id,
            @RequestBody GatewayAcaoRequest request
    );
}
