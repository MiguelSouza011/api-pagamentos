package com.miguelsouza.pedidos.model;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.miguelsouza.pedidos.client.representation.ClienteRepresentation;
import com.miguelsouza.pedidos.model.enums.StatusPedido;
import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "pedido")
@Data
@NoArgsConstructor
public class Pedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long codigo;

    @Column(name = "codigo_cliente", nullable = false)
    private Long codigoCliente;

    @Column(name = "data_pedido", nullable = false)
    private LocalDateTime dataPedido;

    @Column(name = "observacoes")
    private String observacoes;

    @Column(name = "pagamento_id", unique = true)
    private UUID pagamentoId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatusPedido status;

    @Column(nullable = false, precision = 16, scale = 2)
    private BigDecimal total;

    @Column(name = "codigo_rastreio")
    private String codigoRastreio;

    @Column(name = "url_nf", columnDefinition = "TEXT")
    private String urlNotaFiscal;

    @OneToMany(mappedBy = "pedido")
    @JsonManagedReference
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<ItemPedido> itens;

    @Transient
    private ClienteRepresentation dadosCliente;

    @Version
    private Long version;
}