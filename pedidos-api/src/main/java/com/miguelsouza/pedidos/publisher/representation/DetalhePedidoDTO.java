package com.miguelsouza.pedidos.publisher.representation;

import com.miguelsouza.pedidos.model.enums.StatusPedido;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;

@Schema(description = "Representacao detalhada de um pedido")
public record DetalhePedidoDTO(

        @Schema(description = "Codigo do pedido", example = "11")
        Long codigo,

        @Schema(description = "Codigo do cliente", example = "7")
        Long codigoCliente,

        @Schema(description = "Nome do cliente", example = "Cliente Exemplo")
        String nome,

        @Schema(description = "CPF cadastrado", example = "12345678909")
        String cpf,

        @Schema(description = "Logradouro", example = "Rua Exemplo")
        String logradouro,

        @Schema(description = "Numero do endereco", example = "100")
        String numero,

        @Schema(description = "Bairro", example = "Centro")
        String bairro,

        @Schema(description = "E-mail", example = "cliente@example.com")
        String email,

        @Schema(description = "Telefone", example = "11999990000")
        String telefone,

        @Schema(
                description = "Data de criacao do pedido",
                example = "2026-12-04",
                format = "date"
        )
        String dataPedido,

        @Schema(
                description = "Valor total historico do pedido",
                example = "150.00"
        )
        BigDecimal total,

        @Schema(description = "Estado atual", example = "PAGO")
        StatusPedido status,

        @Schema(
                description = "URL da nota fiscal, quando disponivel",
                nullable = true
        )
        String urlNotaFiscal,

        @Schema(
                description = "Codigo de rastreamento, quando disponivel",
                nullable = true
        )
        String codigoRastreio,

        @Schema(description = "Itens associados ao pedido")
        List<DetalheItemPedidoDTO> itens

) {
}
