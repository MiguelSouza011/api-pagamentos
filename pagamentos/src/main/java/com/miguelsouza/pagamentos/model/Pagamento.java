package com.miguelsouza.pagamentos.model;

import com.miguelsouza.pagamentos.model.enums.StatusPagamento;
import com.miguelsouza.pagamentos.model.enums.TipoPagamento;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "pagamentos")
@Getter
@Setter
@NoArgsConstructor
public class Pagamento {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private Long codigoPedido;

    @Column(nullable = false)
    private Long codigoCliente;

    @Column(nullable = false, precision = 16, scale = 2)
    private BigDecimal valor;

    @Column(nullable = false, length = 3)
    private String moeda = "BRL";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatusPagamento status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoPagamento tipoPagamento;

    @Column(nullable = false, length = 50)
    private String provedor = "JUNTOS_SE_FAZ";

    @Column(unique = true, length = 150)
    private String idExterno;

    @Column(nullable = false, unique = true, length = 100)
    private String chaveIdempotencia;

    @Column(nullable = false, length = 64)
    private String hashRequisicao;

    @Column(columnDefinition = "TEXT")
    private String codigoPix;

    @Column(length = 100)
    private String codigoErro;

    @Column(length = 500)
    private String mensagemErro;

    @Column(nullable = false, updatable = false)
    private Instant criadoEm;

    @Column(nullable = false)
    private Instant atualizadoEm;

    private Instant aprovadoEm;

    @Version
    private Long version;

    @PrePersist
    public void prePersist() {
        criadoEm = Instant.now();
        atualizadoEm = criadoEm;

        if (status == null) {
            status = StatusPagamento.CRIADO;
        }
    }

    @PreUpdate
    public void preUpdate() {
        atualizadoEm = Instant.now();
    }
}
