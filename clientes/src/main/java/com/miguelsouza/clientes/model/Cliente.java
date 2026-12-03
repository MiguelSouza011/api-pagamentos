package com.miguelsouza.clientes.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "clientes")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long codigo;

    @Column(nullable = false, length = 150)
    private String nome;

    @Column(nullable = false, length = 11, unique = true)
    private String cpf;

    @Column(length = 100)
    private String logradouro;

    @Column(length = 10)
    private String numero;

    @Column(length = 100)
    private String bairro;

    @Column(nullable = false, unique = true, length = 150)
    @Email(message = "Email inválido")
    private String email;

    @Column(length = 255)
    private String senha;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private Role role;

    @Column(length = 20)
    private String telefone;

    @Column(name = "ativo")
    private boolean ativo;

    @PrePersist
    public void prePersist() {
        if (!this.ativo) {
            this.ativo = true;
        }
        if (this.role == null) {
            this.role = Role.VENDEDOR;
        }
    }
}
