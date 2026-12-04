package com.miguelsouza.pagamentos.controller;

import com.miguelsouza.pagamentos.documentation.PagamentoApi;
import com.miguelsouza.pagamentos.dtos.CriarPagamentoRequest;
import com.miguelsouza.pagamentos.dtos.PagamentoResponse;
import com.miguelsouza.pagamentos.security.ClienteAutenticadoService;
import com.miguelsouza.pagamentos.service.PagamentoService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.UUID;

@RestController
@RequestMapping("/pagamentos")
@RequiredArgsConstructor
public class PagamentoController implements PagamentoApi {

    private final PagamentoService pagamentoService;

    private final ClienteAutenticadoService clienteAutenticadoService;

    @Override
    @PostMapping
    public ResponseEntity<PagamentoResponse> criarPagamento(

            @RequestHeader("Idempotency-Key")
            @NotBlank
            @Size(max = 100)
            String chaveIdempotencia,

            @RequestBody @Valid
            CriarPagamentoRequest request
    ) {

        Long codigoCliente =
                clienteAutenticadoService.obterCodigoCliente();

        var response = pagamentoService.criarPagamento(
                request,
                codigoCliente,
                chaveIdempotencia
        );

        var location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();

        return ResponseEntity
                .accepted()
                .location(location)
                .body(response);
    }

    @Override
    @GetMapping("/{id}")
    public ResponseEntity<PagamentoResponse> consultarPagamento(
            @PathVariable UUID id
    ) {

        Long codigoCliente =
                clienteAutenticadoService.obterCodigoCliente();

        var response = pagamentoService.consultarPagamento(
                id,
                codigoCliente
        );

        return ResponseEntity.ok(response);
    }
}
