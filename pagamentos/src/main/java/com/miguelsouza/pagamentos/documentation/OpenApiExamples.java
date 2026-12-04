package com.miguelsouza.pagamentos.documentation;

public final class OpenApiExamples {

    private OpenApiExamples() {
    }

    public static final String PAGAMENTO_CANCELADO = """
        {
            "id": "550e8400-e29b-41d4-a716-446655440002",
            "codigoPedido": 13,
            "valor": 250.00,
            "moeda": "BRL",
            "status": "CANCELADO",
            "tipoPagamento": "PIX",
            "provedor": "JUNTOS_SE_FAZ",
            "idExterno": "payments_abcdef0123456789",
            "codigoPix": "SIMULATED_PIX_NOT_PAYABLE_payments_abcdef0123456789",
            "criadoEm": "2026-12-04T13:00:00Z",
            "atualizadoEm": "2026-12-04T13:05:00Z",
            "aprovadoEm": null
        }
        """;

    public static final String PAGAMENTO_RECUSADO = """
        {
            "id": "550e8400-e29b-41d4-a716-446655440001",
            "codigoPedido": 12,
            "valor": 150.00,
            "moeda": "BRL",
            "status": "RECUSADO",
            "tipoPagamento": "PIX",
            "provedor": "JUNTOS_SE_FAZ",
            "idExterno": "payments_0123456789abcdef",
            "codigoPix": "SIMULATED_PIX_NOT_PAYABLE_payments_0123456789abcdef",
            "criadoEm": "2026-12-04T12:00:00Z",
            "atualizadoEm": "2026-12-04T12:05:00Z",
            "aprovadoEm": null
        }
        """;

    public static final String CRIAR_PAGAMENTO = """
            {
                "codigoPedido": 11,
                "tipoPagamento": "PIX"
            }
            """;

    public static final String PAGAMENTO_PENDENTE = """
            {
                "id": "b9a0849c-9825-4520-bb52-2a7049fff390",
                "codigoPedido": 11,
                "valor": 150.00,
                "moeda": "BRL",
                "status": "PENDENTE",
                "tipoPagamento": "PIX",
                "provedor": "JUNTOS_SE_FAZ",
                "idExterno": "payments_e1e75aca056ddcdc",
                "codigoPix": "SIMULATED_PIX_NOT_PAYABLE_payments_e1e75aca056ddcdc",
                "criadoEm": "2026-12-04T14:00:00Z",
                "atualizadoEm": "2026-12-04T14:00:01Z",
                "aprovadoEm": null
            }
            """;

    public static final String PAGAMENTO_APROVADO = """
            {
                "id": "b9a0849c-9825-4520-bb52-2a7049fff390",
                "codigoPedido": 11,
                "valor": 150.00,
                "moeda": "BRL",
                "status": "APROVADO",
                "tipoPagamento": "PIX",
                "provedor": "JUNTOS_SE_FAZ",
                "idExterno": "payments_e1e75aca056ddcdc",
                "codigoPix": "SIMULATED_PIX_NOT_PAYABLE_payments_e1e75aca056ddcdc",
                "criadoEm": "2026-12-04T14:00:00Z",
                "atualizadoEm": "2026-12-04T14:05:00Z",
                "aprovadoEm": "2026-12-04T14:05:00Z"
            }
            """;

    public static final String ERRO_CONFLITO = """
            {
                "type": "about:blank",
                "title": "Conflito",
                "status": 409,
                "detail": "O pedido ja possui um pagamento ativo",
                "instance": "/pagamentos"
            }
            """;

    public static final String ERRO_NAO_ENCONTRADO = """
            {
                "type": "about:blank",
                "title": "Recurso nao encontrado",
                "status": 404,
                "detail": "Pagamento nao encontrado",
                "instance": "/pagamentos/b9a0849c-9825-4520-bb52-2a7049fff390"
            }
            """;

    public static final String ERRO_INTEGRACAO = """
            {
                "type": "about:blank",
                "title": "Falha de integracao",
                "status": 502,
                "detail": "Nao foi possivel confirmar a operacao externa",
                "instance": "/pagamentos"
            }
            """;
}
