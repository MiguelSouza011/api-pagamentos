package com.miguelsouza.clientes.controller;

import com.miguelsouza.clientes.documentation.ClienteApi;
import com.miguelsouza.clientes.dto.ClienteRequestDTO;
import com.miguelsouza.clientes.dto.ClienteResponseDTO;
import com.miguelsouza.clientes.service.ClienteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/clientes")
@RequiredArgsConstructor
public class ClienteController implements ClienteApi {

    private final ClienteService service;

    @Override
    @PostMapping
    public ResponseEntity<ClienteResponseDTO> salvar(
            @Valid @RequestBody ClienteRequestDTO dto) {
        return ResponseEntity.ok(service.salvar(dto));
    }

    @Override
    @GetMapping("/{codigo}")
    public ResponseEntity<ClienteResponseDTO> obterPorCodigo(
            @PathVariable Long codigo) {
        return ResponseEntity.ok(service.obterPorCodigo(codigo));
    }

    @Override
    @GetMapping
    public ResponseEntity<List<ClienteResponseDTO>> listarTodos() {
        return ResponseEntity.ok(service.listarTodos());
    }

    @Override
    @DeleteMapping("{codigo}")
    public ResponseEntity<Void> deletar(@PathVariable Long codigo) {
        service.deletarPorCodigo(codigo);
        return ResponseEntity.noContent().build();
    }

    @Override
    @PutMapping("{codigo}")
    public ResponseEntity<ClienteResponseDTO> atualizar(
            @PathVariable Long codigo,
            @RequestBody ClienteRequestDTO dto) {
        return ResponseEntity.ok(service.atualizar(codigo, dto));
    }
}
