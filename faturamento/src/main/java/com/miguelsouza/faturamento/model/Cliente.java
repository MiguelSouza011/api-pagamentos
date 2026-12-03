package com.miguelsouza.faturamento.model;

public record Cliente(
        String nome,
        String cpf,
        String numero,
        String logradouro,
        String bairro,
        String email,
        String telefone
) {
}
