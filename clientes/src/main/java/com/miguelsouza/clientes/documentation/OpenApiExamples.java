package com.miguelsouza.clientes.documentation;


public final class OpenApiExamples {

    private OpenApiExamples() {
    }

    public static final String LOGIN_REQUEST = """
            {
                "email": "avaliador@example.com",
                "senha": "Teste@123456"
            }
            """;

    public static final String REGISTER_REQUEST = """
            {
                "nome": "Usuario Avaliador",
                "cpf": "12345678909",
                "email": "avaliador@example.com",
                "senha": "Teste@123456",
                "telefone": "11999990000"
            }
            """;

    public static final String TOKEN_RESPONSE = """
            {
                "token": "JWT_EXEMPLO_NAO_UTILIZAVEL",
                "tipo": "Bearer",
                "expiraEmSegundos": 3600,
                "email": "avaliador@example.com",
                "role": "VENDEDOR"
            }
            """;

    public static final String CLIENTE_REQUEST = """
            {
                "nome": "Cliente Exemplo",
                "cpf": "12345678909",
                "logradouro": "Rua Exemplo",
                "numero": "100",
                "bairro": "Centro",
                "email": "cliente@example.com",
                "telefone": "11999990000"
            }
            """;

    public static final String CLIENTE_RESPONSE = """
            {
                "codigo": 1,
                "nome": "Cliente Exemplo",
                "cpf": "12345678909",
                "logradouro": "Rua Exemplo",
                "numero": "100",
                "bairro": "Centro",
                "email": "cliente@example.com",
                "telefone": "11999990000",
                "ativo": true
            }
            """;

    public static final String CLIENTES_RESPONSE =
            "[" + CLIENTE_RESPONSE + "]";

    public static final String UNAUTHORIZED = """
            {
                "status": 401,
                "error": "Unauthorized",
                "message": "Token ausente, invalido ou expirado"
            }
            """;

    public static final String FORBIDDEN = """
            {
                "status": 403,
                "error": "Forbidden",
                "message": "Voce nao tem permissao para acessar este recurso"
            }
            """;
}