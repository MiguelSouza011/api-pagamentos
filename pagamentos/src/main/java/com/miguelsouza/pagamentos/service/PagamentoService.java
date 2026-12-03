package com.miguelsouza.pagamentos.service;

import com.miguelsouza.pagamentos.client.PedidosClient;
import com.miguelsouza.pagamentos.client.representation.PedidoRepresentation;
import com.miguelsouza.pagamentos.dtos.CriarPagamentoRequest;
import com.miguelsouza.pagamentos.dtos.GatewayPagamentoResponse;
import com.miguelsouza.pagamentos.dtos.PagamentoResponse;
import com.miguelsouza.pagamentos.exception.*;
import com.miguelsouza.pagamentos.mapper.PagamentoMapper;
import com.miguelsouza.pagamentos.model.Pagamento;
import com.miguelsouza.pagamentos.model.enums.StatusPagamento;
import com.miguelsouza.pagamentos.repository.PagamentoRepository;
import com.miguelsouza.pagamentos.validator.PagamentoValidator;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PagamentoService {

    private final PagamentoRepository repository;
    private final PagamentoMapper mapper;
    private final PagamentoValidator validator;
    private final PedidosClient pedidosClient;
    private final JuntosSeFazService juntosSeFazService;
    private final PagamentoPersistenceService persistenceService;

    private static final List<StatusPagamento> STATUS_BLOQUEANTES =
            List.of(
                    StatusPagamento.CRIADO,
                    StatusPagamento.PROCESSANDO,
                    StatusPagamento.PENDENTE,
                    StatusPagamento.APROVADO,
                    StatusPagamento.INDETERMINADO
            );

    public PagamentoResponse criarPagamento(
            CriarPagamentoRequest request,
            Long codigoCliente,
            String chaveIdempotencia
    ) {

        String hash = gerarHash(request, codigoCliente);

        var existente = repository.findByChaveIdempotencia(
                chaveIdempotencia
        );

        if (existente.isPresent()) {
            return validarRepeticao(existente.get(), hash, codigoCliente);
        }

        var pedido = consultarPedido(request.codigoPedido());

        validator.validarPedido(pedido, codigoCliente);

        if (!Objects.equals(
                pedido.codigoPedido(),
                request.codigoPedido()
        )) {
            throw new IntegracaoException(
                    "Resposta de pedido inconsistente"
            );
        }

        if (repository.existsByCodigoPedidoAndStatusIn(
                request.codigoPedido(),
                STATUS_BLOQUEANTES
        )) {

            throw new ConflitoException(
                    "Já existe um pagamento ativo para este pedido"
            );
        }

        Pagamento pagamento;

        try {

            pagamento = persistenceService.registrar(
                    request,
                    pedido,
                    chaveIdempotencia,
                    hash
            );

        } catch (DataIntegrityViolationException e) {

            var repetido = repository.findByChaveIdempotencia(
                    chaveIdempotencia
            );

            if (repetido.isPresent()) {
                return validarRepeticao(
                        repetido.get(),
                        hash,
                        codigoCliente
                );
            }

            if (repository.existsByCodigoPedidoAndStatusIn(
                    request.codigoPedido(),
                    STATUS_BLOQUEANTES
            )) {
                throw new ConflitoException(
                        "Já existe um pagamento ativo para este pedido"
                );
            }

            throw e;
        }

        log.info(
                "Iniciando pagamento {} para pedido {}",
                pagamento.getId(),
                pagamento.getCodigoPedido()
        );

        GatewayPagamentoResponse response;

        try {

            response = juntosSeFazService.criarPagamento(
                    pagamento
            );

        } catch (FeignException e) {

            log.warn(
                    "Falha na integração do pagamento {}. HTTP: {}",
                    pagamento.getId(),
                    e.status()
            );

            var atualizado = persistenceService.registrarFalha(
                    pagamento.getId(),
                    StatusPagamento.INDETERMINADO,
                    "GATEWAY_ERROR",
                    "Não foi possível confirmar o resultado externo"
            );

            return mapper.toResponse(atualizado);
        }

        if (!respostaValida(response, pagamento)) {

            var atualizado = persistenceService.registrarFalha(
                    pagamento.getId(),
                    StatusPagamento.INDETERMINADO,
                    "INVALID_RESPONSE",
                    "Resposta inconsistente do provedor"
            );

            return mapper.toResponse(atualizado);
        }

        var status = juntosSeFazService.converterStatus(
                response.status()
        );

        // Um status desconhecido ou uma falha genérica
        // não comprova que nenhuma cobrança foi criada.
        if (status == StatusPagamento.ERRO_INTEGRACAO) {
            status = StatusPagamento.INDETERMINADO;
        }

        var atualizado = persistenceService.atualizarResposta(
                pagamento.getId(),
                response,
                status
        );

        log.info(
                "Pagamento {} atualizado para {}",
                atualizado.getId(),
                atualizado.getStatus()
        );

        return mapper.toResponse(atualizado);
    }

    public PagamentoResponse consultarPagamento(
            UUID id,
            Long codigoCliente
    ) {

        return repository.findByIdAndCodigoCliente(
                        id,
                        codigoCliente
                )
                .map(mapper::toResponse)
                .orElseThrow(() ->
                        new RecursoNaoEncontradoException(
                                "Pagamento não encontrado"
                        )
                );
    }

    private PedidoRepresentation consultarPedido(Long codigoPedido) {

        try {

            return pedidosClient.consultarPedido(codigoPedido);

        } catch (FeignException.NotFound e) {

            throw new RecursoNaoEncontradoException(
                    "Pedido não encontrado"
            );

        } catch (FeignException e) {

            throw new IntegracaoException(
                    "Não foi possível consultar o pedido"
            );
        }
    }

    private PagamentoResponse validarRepeticao(
            Pagamento pagamento,
            String hash,
            Long codigoCliente
    ) {

        if (!Objects.equals(
                pagamento.getCodigoCliente(),
                codigoCliente
        ) || !Objects.equals(
                pagamento.getHashRequisicao(),
                hash
        )) {

            throw new ConflitoException(
                    "Chave de idempotência já utilizada"
            );
        }

        return mapper.toResponse(pagamento);
    }

    private boolean respostaValida(
            GatewayPagamentoResponse response,
            Pagamento pagamento
    ) {

        return response != null
                && response.id() != null
                && !response.id().isBlank()
                && response.id().length() <= 150
                && response.amount() != null
                && response.amount().compareTo(
                pagamento.getValor()
        ) == 0
                && pagamento.getMoeda().equals(response.currency())
                && pagamento.getId().toString().equals(
                response.reference()
        )
                && Boolean.TRUE.equals(response.simulated());
    }

    private String gerarHash(
            CriarPagamentoRequest request,
            Long codigoCliente
    ) {

        String conteudo = codigoCliente
                + ":" + request.codigoPedido()
                + ":" + request.tipoPagamento().name();

        try {

            var digest = MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    conteudo.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException e) {

            throw new IllegalStateException(
                    "Não foi possível gerar hash",
                    e
            );
        }
    }
}
