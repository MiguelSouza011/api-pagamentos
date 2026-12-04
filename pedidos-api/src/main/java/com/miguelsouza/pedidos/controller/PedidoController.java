package com.miguelsouza.pedidos.controller;

import com.miguelsouza.pedidos.documentation.PedidoApi;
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
public class PedidoController implements PedidoApi {

    private final PedidoService service;
    private final PedidoMapper mapper;
    private final DetalhePedidoMapper detalhePedidoMapper;

    @Override
    @PostMapping
    public ResponseEntity<PedidoPagamentoDTO> create(
            @Valid @RequestBody NovoPedidoDTO dto
    ) {

        var pedido = mapper.map(dto);

        var pedidoSalvo = service.save(pedido);

        var response = new PedidoPagamentoDTO(
                pedidoSalvo.getCodigo(),
                pedidoSalvo.getCodigoCliente(),
                pedidoSalvo.getTotal(),
                pedidoSalvo.getStatus()
        );

        var location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{codigo}")
                .buildAndExpand(pedidoSalvo.getCodigo())
                .toUri();

        return ResponseEntity
                .created(location)
                .body(response);
    }

    @Override
    @GetMapping("/{codigo}")
    public ResponseEntity<DetalhePedidoDTO> obterDetalhesPedido(
            @PathVariable("codigo") Long codigo
    ) {

        return service.carregarDadosCompletosPedido(codigo)
                .map(detalhePedidoMapper::map)
                .map(ResponseEntity::ok)
                .orElseGet(() ->
                        ResponseEntity.notFound().build()
                );
    }

    @Override
    @GetMapping("/{codigo}/pagamento")
    public ResponseEntity<PedidoPagamentoDTO> consultarParaPagamento(
            @PathVariable("codigo") Long codigo
    ) {

        return ResponseEntity.ok(
                service.consultarParaPagamento(codigo)
        );
    }
}