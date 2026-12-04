package com.miguelsouza.pagamentos.controller;

import com.miguelsouza.pagamentos.documentation.PagamentoSandboxApi;
import com.miguelsouza.pagamentos.dtos.PagamentoResponse;
import com.miguelsouza.pagamentos.model.enums.AcaoPagamento;
import com.miguelsouza.pagamentos.service.PagamentoSandboxService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/pagamentos/sandbox")
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "integrations.juntos-se-faz",
        name = "sandbox-enabled",
        havingValue = "true"
)
public class PagamentoSandboxController implements PagamentoSandboxApi {

    private final PagamentoSandboxService service;

    @Override
    @PostMapping("/{id}/aprovar")
    public ResponseEntity<PagamentoResponse> aprovar(
            @PathVariable UUID id
    ) {

        return ResponseEntity.ok(
                service.executar(id, AcaoPagamento.APROVAR)
        );
    }

    @Override
    @PostMapping("/{id}/recusar")
    public ResponseEntity<PagamentoResponse> recusar(
            @PathVariable UUID id
    ) {

        return ResponseEntity.ok(
                service.executar(id, AcaoPagamento.RECUSAR)
        );
    }

    @Override
    @PostMapping("/{id}/cancelar")
    public ResponseEntity<PagamentoResponse> cancelar(
            @PathVariable UUID id
    ) {

        return ResponseEntity.ok(
                service.executar(id, AcaoPagamento.CANCELAR)
        );
    }
}