package com.miguelsouza.pedidos.controller;

import com.miguelsouza.pedidos.dto.NovoPedidoDTO;
import com.miguelsouza.pedidos.dto.PedidoPagamentoDTO;
import com.miguelsouza.pedidos.mapper.PedidoMapper;
import com.miguelsouza.pedidos.publisher.mapper.DetalhePedidoMapper;
import com.miguelsouza.pedidos.publisher.representation.DetalhePedidoDTO;
import com.miguelsouza.pedidos.service.PedidoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/pedidos")
@RequiredArgsConstructor
public class PedidoController {

    private final PedidoService service;
    private final PedidoMapper mapper;
    private final DetalhePedidoMapper pedidoMapper;

    @PostMapping
    public ResponseEntity<PedidoPagamentoDTO> create(
            @RequestBody @Valid NovoPedidoDTO dto
    ) {

        var pedido = mapper.map(dto);

        var novoPedido = service.save(pedido);

        var response = new PedidoPagamentoDTO(
                novoPedido.getCodigo(),
                novoPedido.getCodigoCliente(),
                novoPedido.getTotal(),
                novoPedido.getStatus()
        );

        var location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{codigo}")
                .buildAndExpand(novoPedido.getCodigo())
                .toUri();

        return ResponseEntity
                .created(location)
                .body(response);
    }

    @GetMapping("/{codigo}")
    public ResponseEntity<DetalhePedidoDTO> obterDetalhesPedido(
            @PathVariable Long codigo
    ) {

        return service.carregarDadosCompletosPedido(codigo)
                .map(pedidoMapper::map)
                .map(ResponseEntity::ok)
                .orElseGet(() ->
                        ResponseEntity.notFound().build()
                );
    }

    @GetMapping("/{codigo}/pagamento")
    public ResponseEntity<PedidoPagamentoDTO> consultarParaPagamento(
            @PathVariable Long codigo
    ) {

        return ResponseEntity.ok(
                service.consultarParaPagamento(codigo)
        );
    }
}