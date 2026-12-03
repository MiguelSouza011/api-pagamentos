package com.miguelsouza.pedidos.service;

import com.miguelsouza.pedidos.exception.EventoInvalidoException;
import com.miguelsouza.pedidos.model.Pedido;
import com.miguelsouza.pedidos.model.enums.StatusPedido;
import com.miguelsouza.pedidos.repository.EventoProcessadoRepository;
import com.miguelsouza.pedidos.repository.PedidoRepository;
import com.miguelsouza.pedidos.subscriber.representation.PagamentoAprovadoEvent;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class AtualizacaoStatusPagamentoService {

    private static final String EVENT_TYPE =
            "PAGAMENTO_APROVADO";

    private final PedidoRepository pedidoRepository;

    private final EventoProcessadoRepository eventoRepository;

    @Transactional
    public void processarPagamentoAprovado(
            PagamentoAprovadoEvent evento
    ) {

        validarEvento(evento);

        int registrado = eventoRepository.registrarEvento(

                evento.eventId(),

                EVENT_TYPE,

                evento.pagamentoId(),

                evento.codigoPedido()
        );

        if (registrado == 0) {

            log.info(
                    "Evento {} ja processado. Ignorando duplicata",
                    evento.eventId()
            );

            return;
        }

        Pedido pedido = pedidoRepository
                .buscarParaAtualizacao(evento.codigoPedido())
                .orElseThrow(() ->
                        new EventoInvalidoException(
                                "Pedido nao encontrado"
                        )
                );

        validarPagamento(pedido, evento);

        if (pedido.getPagamentoId() != null) {

            if (pedido.getPagamentoId()
                    .equals(evento.pagamentoId())
                    && pagamentoJaConfirmado(pedido)) {

                log.info(
                        "Pagamento {} ja associado ao pedido {}",
                        evento.pagamentoId(),
                        pedido.getCodigo()
                );

                return;
            }

            throw new EventoInvalidoException(
                    "Pedido possui pagamento diferente associado "
                            + "ou estado inconsistente"
            );
        }

        validarStatus(pedido);

        pedido.setPagamentoId(evento.pagamentoId());

        pedido.setStatus(StatusPedido.PAGO);

        pedidoRepository.saveAndFlush(pedido);

        log.info(
                "Pedido {} atualizado para PAGO. Pagamento: {}",
                pedido.getCodigo(),
                evento.pagamentoId()
        );
    }

    private void validarEvento(
            PagamentoAprovadoEvent evento
    ) {

        if (evento == null
                || evento.eventId() == null
                || evento.pagamentoId() == null
                || evento.codigoPedido() == null
                || evento.codigoCliente() == null
                || evento.codigoPedido() <= 0
                || evento.codigoCliente() <= 0
                || evento.valor() == null
                || evento.valor().signum() <= 0
                || evento.aprovadoEm() == null) {

            throw new EventoInvalidoException(
                    "Evento de pagamento incompleto ou invalido"
            );
        }

        if (!Objects.equals(evento.eventVersion(), 1)) {

            throw new EventoInvalidoException(
                    "Versao do evento nao suportada"
            );
        }

        if (!"BRL".equals(evento.moeda())) {

            throw new EventoInvalidoException(
                    "Moeda do pagamento nao suportada"
            );
        }

        if (!"JUNTOS_SE_FAZ".equals(evento.provedor())) {

            throw new EventoInvalidoException(
                    "Provedor de pagamento nao suportado"
            );
        }

        if (!"PIX".equals(evento.tipoPagamento())) {

            throw new EventoInvalidoException(
                    "Tipo de pagamento nao suportado"
            );
        }
    }

    private void validarPagamento(
            Pedido pedido,
            PagamentoAprovadoEvent evento
    ) {

        if (!Objects.equals(
                pedido.getCodigoCliente(),
                evento.codigoCliente()
        )) {

            throw new EventoInvalidoException(
                    "Cliente do pagamento difere do cliente do pedido"
            );
        }

        if (pedido.getTotal() == null
                || pedido.getTotal().compareTo(evento.valor()) != 0) {

            throw new EventoInvalidoException(
                    "Valor do pagamento difere do total do pedido"
            );
        }
    }

    private void validarStatus(Pedido pedido) {

        if (pedido.getStatus() != StatusPedido.REALIZADO
                && pedido.getStatus() != StatusPedido.ERRO_PAGAMENTO) {

            throw new EventoInvalidoException(
                    "Status do pedido nao permite confirmar pagamento"
            );
        }
    }

    private boolean pagamentoJaConfirmado(Pedido pedido) {

        return switch (pedido.getStatus()) {

            case PAGO,
                 FATURADO,
                 PREPARANDO_ENVIO,
                 ENVIADO -> true;

            default -> false;
        };
    }
}
