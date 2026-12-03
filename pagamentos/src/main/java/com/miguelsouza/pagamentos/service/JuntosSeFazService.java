package com.miguelsouza.pagamentos.service;

import com.miguelsouza.pagamentos.client.JuntosSeFazClient;
import com.miguelsouza.pagamentos.dtos.GatewayAcaoRequest;
import com.miguelsouza.pagamentos.dtos.GatewayPagamentoRequest;
import com.miguelsouza.pagamentos.dtos.GatewayPagamentoResponse;
import com.miguelsouza.pagamentos.model.Pagamento;
import com.miguelsouza.pagamentos.model.enums.AcaoPagamento;
import com.miguelsouza.pagamentos.model.enums.StatusPagamento;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class JuntosSeFazService {

    private final JuntosSeFazClient client;

    public GatewayPagamentoResponse executarAcao(
            String idExterno,
            AcaoPagamento acao
    ) {

        return switch (acao) {

            case APROVAR -> aprovarPagamento(idExterno);

            case RECUSAR -> recusarPagamento(idExterno);

            case CANCELAR -> cancelarPagamento(idExterno);
        };
    }

    public GatewayPagamentoResponse criarPagamento(
            Pagamento pagamento
    ) {

        var request = new GatewayPagamentoRequest(
                pagamento.getValor(),
                pagamento.getMoeda(),
                pagamento.getId().toString(),
                pagamento.getTipoPagamento()
                        .name()
                        .toLowerCase(Locale.ROOT)
        );

        return client.criarPagamento(request);
    }

    public GatewayPagamentoResponse aprovarPagamento(
            String idExterno
    ) {

        return client.aprovarPagamento(
                idExterno,
                new GatewayAcaoRequest("Simulacao de aprovacao")
        );
    }

    public GatewayPagamentoResponse recusarPagamento(
            String idExterno
    ) {

        return client.recusarPagamento(
                idExterno,
                new GatewayAcaoRequest("Simulacao de recusa")
        );
    }

    public GatewayPagamentoResponse cancelarPagamento(
            String idExterno
    ) {

        return client.cancelarPagamento(
                idExterno,
                new GatewayAcaoRequest("Simulacao de cancelamento")
        );
    }

    public StatusPagamento converterStatus(String status) {

        if (status == null) {
            return StatusPagamento.INDETERMINADO;
        }

        return switch (status.toLowerCase(Locale.ROOT)) {

            case "pending" ->
                    StatusPagamento.PENDENTE;

            case "approved" ->
                    StatusPagamento.APROVADO;

            case "declined" ->
                    StatusPagamento.RECUSADO;

            case "cancelled" ->
                    StatusPagamento.CANCELADO;

            case "failed" ->
                    StatusPagamento.ERRO_INTEGRACAO;

            default ->
                    StatusPagamento.INDETERMINADO;
        };
    }
}
