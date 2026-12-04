package com.miguelsouza.pedidos.documentation;

public final class OpenApiExamples {

    private OpenApiExamples() {
    }

    public static final String NOVO_PEDIDO = """
            {
                "itens": [
                    {
                        "codigoProduto": 1,
                        "quantidade": 2
                    }
                ]
            }
            """;

    public static final String PEDIDO_REALIZADO = """
            {
                "codigoPedido": 11,
                "codigoCliente": 7,
                "total": 150.00,
                "status": "REALIZADO"
            }
            """;

    public static final String PEDIDO_PAGO = """
            {
                "codigoPedido": 11,
                "codigoCliente": 7,
                "total": 150.00,
                "status": "PAGO"
            }
            """;

    public static final String ERRO_VALIDACAO = """
            {
                "type": "urn:problem:validacao",
                "title": "Dados inválidos",
                "status": 400,
                "detail": "Um ou mais campos são inválidos",
                "instance": "/pedidos",
                "errors": {
                    "itens[0].quantidade": "Quantidade deve ser positiva"
                }
            }
            """;

    public static final String ERRO_REGRA_NEGOCIO = """
            {
                "type": "urn:problem:validacao",
                "title": "Dados inválidos",
                "status": 400,
                "detail": "Produto com preço inválido",
                "instance": "/pedidos",
                "field": "codigoProduto"
            }
            """;

    public static final String ERRO_NAO_ENCONTRADO = """
            {
                "type": "urn:problem:item-nao-encontrado",
                "title": "Item não encontrado",
                "status": 404,
                "detail": "Pedido não encontrado",
                "instance": "/pedidos/999999"
            }
            """;

    public static final String ERRO_INTEGRACAO = """
            {
                "type": "about:blank",
                "title": "Falha de integração",
                "status": 502,
                "detail": "Erro na comunicação com serviço dependente",
                "instance": "/pedidos"
            }
            """;

    public static final String SERVICO_INDISPONIVEL = """
            {
                "type": "urn:problem:servico-indisponivel",
                "title": "Serviço indisponível",
                "status": 503,
                "detail": "Serviço dependente temporariamente indisponível",
                "instance": "/pedidos"
            }
            """;

    public static final String ERRO_INTERNO = """
            {
                "type": "about:blank",
                "title": "Erro interno",
                "status": 500,
                "detail": "Erro interno. Tente novamente mais tarde",
                "instance": "/pedidos"
            }
            """;

    public static final String PEDIDO_DETALHADO = """
        {
            "codigo": 11,
            "codigoCliente": 7,
            "nome": "Cliente Exemplo",
            "cpf": "12345678909",
            "logradouro": "Rua Exemplo",
            "numero": "100",
            "bairro": "Centro",
            "email": "cliente@example.com",
            "telefone": "11999990000",
            "dataPedido": "2026-12-04",
            "total": 150.00,
            "status": "PAGO",
            "urlNotaFiscal": null,
            "codigoRastreio": null,
            "itens": [
                {
                    "codigoProduto": 1,
                    "nome": "Produto Exemplo",
                    "quantidade": 2,
                    "valorUnitario": 75.00,
                    "total": 150.00
                }
            ]
        }
        """;
}
