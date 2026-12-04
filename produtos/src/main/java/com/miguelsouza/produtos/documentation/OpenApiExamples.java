package com.miguelsouza.produtos.documentation;

public final class OpenApiExamples {

    private OpenApiExamples() {
    }

    public static final String PRODUTO_REQUEST = """
            {
                "nome": "Teclado Mecanico",
                "valorUnitario": 150.00
            }
            """;

    public static final String PRODUTO_RESPONSE = """
            {
                "codigo": 1,
                "nome": "Teclado Mecanico",
                "valorUnitario": 150.00,
                "ativo": true
            }
            """;

    public static final String ATUALIZAR_PRODUTO_REQUEST = """
            {
                "nome": "Teclado Mecanico RGB",
                "valorUnitario": 199.90
            }
            """;

    public static final String PRODUTO_ATUALIZADO = """
            {
                "codigo": 1,
                "nome": "Teclado Mecanico RGB",
                "valorUnitario": 199.90,
                "ativo": true
            }
            """;

    public static final String PRODUTOS_RESPONSE = """
            [
                {
                    "codigo": 1,
                    "nome": "Teclado Mecanico",
                    "valorUnitario": 150.00,
                    "ativo": true
                },
                {
                    "codigo": 2,
                    "nome": "Mouse Gamer",
                    "valorUnitario": 89.90,
                    "ativo": true
                }
            ]
            """;

    public static final String PRODUTOS_VAZIOS = "[]";

    public static final String ERRO_VALIDACAO = """
        {
            "type": "about:blank",
            "title": "Erro de validacao",
            "status": 400,
            "detail": "Um ou mais campos possuem valores invalidos",
            "instance": "/produtos",
            "errors": {
                "valorUnitario": "Valor unitário deve ser maior que zero"
            }
        }
        """;

    public static final String PRODUTO_NAO_ENCONTRADO = """
        {
            "type": "about:blank",
            "title": "Produto nao encontrado",
            "status": 404,
            "detail": "Produto inexistente ou inativo",
            "instance": "/produtos/999999"
        }
        """;
}
