package com.miguelsouza.pagamentos.service;

import com.miguelsouza.pagamentos.dtos.GatewayPagamentoResponse;
import com.miguelsouza.pagamentos.dtos.PagamentoResponse;
import com.miguelsouza.pagamentos.exception.IntegracaoException;
import com.miguelsouza.pagamentos.mapper.PagamentoMapper;
import com.miguelsouza.pagamentos.model.Pagamento;
import com.miguelsouza.pagamentos.model.enums.AcaoPagamento;
import com.miguelsouza.pagamentos.model.enums.StatusPagamento;
import com.miguelsouza.pagamentos.security.ClienteAutenticadoService;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.Objects;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "integrations.juntos-se-faz",
        name = "sandbox-enabled",
        havingValue = "true"
)
public class PagamentoSandboxService {

    private final PagamentoPersistenceService persistenceService;

    private final JuntosSeFazService juntosSeFazService;

    private final ClienteAutenticadoService clienteAutenticadoService;

    private final PagamentoMapper mapper;

    public PagamentoResponse executar(
            UUID id,
            AcaoPagamento acao
    ) {

        Long codigoCliente =
                clienteAutenticadoService.obterCodigoCliente();

        Pagamento pagamento = persistenceService
                .reservarOperacao(id, codigoCliente, acao);

        if (pagamento.getStatus() == acao.getStatusDestino()) {

            log.info(
                    "Operacao {} ja concluida para pagamento {}",
                    acao,
                    id
            );

            return mapper.toResponse(pagamento);
        }

        GatewayPagamentoResponse resposta;

        try {

            resposta = juntosSeFazService.executarAcao(
                    pagamento.getIdExterno(),
                    acao
            );

        } catch (FeignException exception) {

            log.warn(
                    "Falha no gateway. Pagamento: {}, HTTP: {}",
                    id,
                    exception.status()
            );

            persistenceService.registrarFalha(
                    id,
                    StatusPagamento.INDETERMINADO,
                    "GATEWAY_ERROR",
                    "Nao foi possivel confirmar a operacao"
            );

            throw new IntegracaoException(
                    "Falha ao confirmar operacao no gateway"
            );
        }

        if (!respostaValida(resposta, pagamento, acao)) {

            persistenceService.registrarFalha(
                    id,
                    StatusPagamento.INDETERMINADO,
                    "INVALID_RESPONSE",
                    "Resposta inesperada do gateway"
            );

            throw new IntegracaoException(
                    "Resposta invalida do provedor"
            );
        }

        Pagamento atualizado = persistenceService
                .finalizarOperacao(
                        id,
                        codigoCliente,
                        acao
                );

        log.info(
                "Pagamento {} atualizado para {}",
                id,
                atualizado.getStatus()
        );

        return mapper.toResponse(atualizado);
    }

    private boolean respostaValida(
            GatewayPagamentoResponse resposta,
            Pagamento pagamento,
            AcaoPagamento acao
    ) {

        if (resposta == null) {
            return false;
        }

        return Objects.equals(
                pagamento.getIdExterno(),
                resposta.id()
        )

                && "payments".equals(resposta.type())

                && Boolean.TRUE.equals(resposta.simulated())

                && "staging".equals(resposta.environment())

                && juntosSeFazService.converterStatus(
                resposta.status()
        ) == acao.getStatusDestino();
    }
}
