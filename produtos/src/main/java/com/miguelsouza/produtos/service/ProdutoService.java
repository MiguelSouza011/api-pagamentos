package com.miguelsouza.produtos.service;

import com.miguelsouza.produtos.dto.ProdutoDTO;
import com.miguelsouza.produtos.dto.ProdutoResponseDTO;
import com.miguelsouza.produtos.exceptions.ResourceNotFoundException;
import com.miguelsouza.produtos.mapper.ProdutoMapper;
import com.miguelsouza.produtos.model.Produto;
import com.miguelsouza.produtos.repository.ProdutoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProdutoService {

    private final ProdutoRepository repository;
    private final ProdutoMapper mapper;

    @Transactional
    public ProdutoResponseDTO salvar(ProdutoDTO dto) {

        Produto produto = mapper.toEntity(dto);

        produto = repository.save(produto);

        log.info(
                "Produto cadastrado. codigo={}",
                produto.getCodigo()
        );

        return mapper.toDTO(produto);
    }

    public ProdutoResponseDTO obterPorCodigo(Long codigo) {

        Produto produto = buscarProdutoAtivo(codigo);

        return mapper.toDTO(produto);
    }

    public List<ProdutoResponseDTO> listarTodos() {

        return repository.findAllByAtivoTrue()
                .stream()
                .map(mapper::toDTO)
                .toList();
    }

    @Transactional
    public ProdutoResponseDTO update(
            Long codigo,
            ProdutoDTO dto
    ) {

        Produto produto = buscarProdutoAtivo(codigo);

        produto.setNome(dto.nome());
        produto.setValorUnitario(dto.valorUnitario());

        log.info(
                "Produto atualizado. codigo={}",
                codigo
        );

        return mapper.toDTO(produto);
    }

    @Transactional
    public void deletar(Long codigo) {

        Produto produto = buscarProdutoAtivo(codigo);

        produto.setAtivo(false);

        log.info(
                "Produto desativado. codigo={}",
                codigo
        );
    }

    private Produto buscarProdutoAtivo(Long codigo) {

        return repository.findByCodigoAndAtivoTrue(codigo)
                .orElseThrow(
                        () -> new ResourceNotFoundException(codigo)
                );
    }
}