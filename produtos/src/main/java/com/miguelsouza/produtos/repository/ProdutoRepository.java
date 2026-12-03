package com.miguelsouza.produtos.repository;

import com.miguelsouza.produtos.model.Produto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProdutoRepository extends JpaRepository<Produto, Long> {
    List<Produto> findAllByAtivoTrue();
    Optional<Produto> findByCodigoAndAtivoTrue(Long codigo);
}
