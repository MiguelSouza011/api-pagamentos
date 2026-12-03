package com.miguelsouza.pagamentos.mapper;

import com.miguelsouza.pagamentos.dtos.PagamentoResponse;
import com.miguelsouza.pagamentos.model.Pagamento;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface PagamentoMapper {

    PagamentoResponse toResponse(Pagamento pagamento);

}