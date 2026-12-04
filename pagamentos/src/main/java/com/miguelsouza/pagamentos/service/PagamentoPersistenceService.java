package com.miguelsouza.pagamentos.service;

import com.miguelsouza.pagamentos.client.representation.PedidoRepresentation;
import com.miguelsouza.pagamentos.dtos.CriarPagamentoRequest;
import com.miguelsouza.pagamentos.dtos.GatewayPagamentoResponse;
import com.miguelsouza.pagamentos.exception.ConflitoException;
import com.miguelsouza.pagamentos.exception.RecursoNaoEncontradoException;
import com.miguelsouza.pagamentos.model.Pagamento;
import com.miguelsouza.pagamentos.model.enums.AcaoPagamento;
import com.miguelsouza.pagamentos.model.enums.StatusPagamento;
import com.miguelsouza.pagamentos.repository.PagamentoRepository;
import com.miguelsouza.pagamentos.validator.StatusPagamentoValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PagamentoPersistenceService {

    private final PagamentoRepository repository;
    private final StatusPagamentoValidator statusValidator;
    private final OutboxService outboxService;

    @Transactional
    public Pagamento registrar(
            CriarPagamentoRequest request,
            PedidoRepresentation pedido,
            String chaveIdempotencia,
            String hashRequisicao
    ) {

        var pagamento = new Pagamento();

        pagamento.setCodigoPedido(pedido.codigoPedido());
        pagamento.setCodigoCliente(pedido.codigoCliente());
        pagamento.setValor(pedido.total());
        pagamento.setMoeda("BRL");
        pagamento.setTipoPagamento(request.tipoPagamento());
        pagamento.setProvedor("JUNTOS_SE_FAZ");
        pagamento.setChaveIdempotencia(chaveIdempotencia);
        pagamento.setHashRequisicao(hashRequisicao);
        pagamento.setStatus(StatusPagamento.PROCESSANDO);

        return repository.saveAndFlush(pagamento);
    }

    @Transactional
    public Pagamento reservarOperacao(
            UUID id,
            Long codigoCliente,
            AcaoPagamento acao
    ) {

        var pagamento = repository
                .buscarParaAtualizacao(id, codigoCliente)
                .orElseThrow(() ->
                        new RecursoNaoEncontradoException(
                                "Pagamento nao encontrado"
                        )
                );

        // Repetição de uma operação já concluída.
        if (pagamento.getStatus() == acao.getStatusDestino()) {
            return pagamento;
        }

        if (pagamento.getStatus() != StatusPagamento.PENDENTE) {
            throw new ConflitoException(
                    "Pagamento nao permite esta operacao"
            );
        }

        if (pagamento.getIdExterno() == null
                || pagamento.getIdExterno().isBlank()) {

            throw new ConflitoException(
                    "Pagamento sem identificador externo"
            );
        }

        statusValidator.validarTransicao(
                pagamento.getStatus(),
                StatusPagamento.PROCESSANDO
        );

        pagamento.setStatus(StatusPagamento.PROCESSANDO);

        return repository.saveAndFlush(pagamento);
    }


    @Transactional
    public Pagamento atualizarResposta(
            UUID id,
            GatewayPagamentoResponse response,
            StatusPagamento status
    ) {
        var pagamento = buscar(id);

        statusValidator.validarTransicao(
                pagamento.getStatus(),
                status
        );

        pagamento.setIdExterno(response.id());
        pagamento.setCodigoPix(response.pixCode());
        pagamento.setStatus(status);

        pagamento.setCodigoErro(null);
        pagamento.setMensagemErro(null);

        if (status == StatusPagamento.APROVADO
                && pagamento.getAprovadoEm() == null) {
            pagamento.setAprovadoEm(Instant.now());
        }

        Pagamento atualizado =
                repository.saveAndFlush(pagamento);

        if (status == StatusPagamento.APROVADO) {
            outboxService.registrarPagamentoAprovado(atualizado);
        }

        return atualizado;
    }

    @Transactional
    public Pagamento registrarFalha(
            UUID id,
            StatusPagamento status,
            String codigoErro,
            String mensagemErro
    ) {

        var pagamento = buscar(id);

        statusValidator.validarTransicao(
                pagamento.getStatus(),
                status
        );

        pagamento.setStatus(status);
        pagamento.setCodigoErro(codigoErro);
        pagamento.setMensagemErro(mensagemErro);

        return repository.saveAndFlush(pagamento);
    }

    @Transactional
    public Pagamento finalizarOperacao(
            UUID id,
            Long codigoCliente,
            AcaoPagamento acao
    ) {

        var pagamento = repository
                .buscarParaAtualizacao(id, codigoCliente)
                .orElseThrow(() ->
                        new RecursoNaoEncontradoException(
                                "Pagamento nao encontrado"
                        )
                );

        if (pagamento.getStatus() != StatusPagamento.PROCESSANDO) {

            throw new ConflitoException(
                    "Pagamento nao possui operacao em processamento"
            );
        }

        var novoStatus = acao.getStatusDestino();

        statusValidator.validarTransicao(
                pagamento.getStatus(),
                novoStatus
        );

        pagamento.setStatus(novoStatus);

        pagamento.setCodigoErro(null);
        pagamento.setMensagemErro(null);

        if (novoStatus == StatusPagamento.APROVADO) {

            pagamento.setAprovadoEm(Instant.now());
        }

        Pagamento atualizado = repository.saveAndFlush(pagamento);

        if (novoStatus == StatusPagamento.APROVADO) {

            outboxService.registrarPagamentoAprovado(atualizado);
        }

        return atualizado;
    }

    private Pagamento buscar(UUID id) {

        return repository.findById(id)
                .orElseThrow(() ->
                        new RecursoNaoEncontradoException(
                                "Pagamento não encontrado"
                        )
                );
    }
}
