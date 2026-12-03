package com.miguelsouza.clientes.service;

import com.miguelsouza.clientes.dto.ClienteRequestDTO;
import com.miguelsouza.clientes.dto.ClienteResponseDTO;
import com.miguelsouza.clientes.exceptions.CpfDuplicadoException;
import com.miguelsouza.clientes.exceptions.ResourceNotFoundException;
import com.miguelsouza.clientes.mapper.ClienteMapper;
import com.miguelsouza.clientes.model.Cliente;
import com.miguelsouza.clientes.repository.ClientRepository;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ClienteService {

    private final ClientRepository repository;
    private final ClienteMapper mapper;

    public ClienteResponseDTO salvar(ClienteRequestDTO dto) {
        String cpf = dto.cpf().replaceAll("\\D", "");

        if (repository.existsByCpf(cpf)) {
            throw new IllegalArgumentException("CPF jÃ¡ cadastrado");
        }

        Cliente cliente = mapper.toEntity(dto);
        cliente.setCpf(cpf);
        cliente = repository.save(cliente);
        return mapper.toDTO(cliente);
    }

    public ClienteResponseDTO obterPorCodigo(Long codigo){
        Cliente cliente = verSeClienteExiste(codigo);
        return mapper.toDTO(cliente);
    }

    private @NonNull Cliente verSeClienteExiste(Long codigo) {
        return repository.findByCodigoAndAtivoTrue(codigo)
                .orElseThrow(() -> new ResourceNotFoundException(codigo));
    }

    public List<ClienteResponseDTO> listarTodos() {
        return repository.findAllByAtivoTrue()
                .stream()
                .map(mapper::toDTO)
                .toList();
    }

    public void deletarPorCodigo(Long codigo) {
        Cliente cliente = verSeClienteExiste(codigo);
        cliente.setAtivo(false);
        repository.save(cliente);
    }

    public ClienteResponseDTO atualizar(
            Long codigo, ClienteRequestDTO dto) {

        Cliente cliente = verSeClienteExiste(codigo);

        String cpf = dto.cpf().replaceAll("\\D", "");

        if (!cliente.getCpf().equals(cpf)
                && repository.existsByCpf(cpf)) {
            throw new CpfDuplicadoException(
                    "CPF jÃ¡ cadastrado"
            );
        }

        mapper.atualizarEntidade(dto, cliente);
        cliente.setCpf(cpf);

        return mapper.toDTO(repository.save(cliente));
    }
}
