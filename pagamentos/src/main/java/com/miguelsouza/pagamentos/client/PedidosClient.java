package com.miguelsouza.pagamentos.client;

import com.miguelsouza.pagamentos.client.representation.PedidoRepresentation;
import com.miguelsouza.pagamentos.config.FeignClientInterceptorConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(
        name = "pedidos",
        url = "${integrations.pedidos.url}",
        configuration = FeignClientInterceptorConfig.class
)
public interface PedidosClient {

    @GetMapping("/pedidos/{codigo}/pagamento")
    PedidoRepresentation consultarPedido(
            @PathVariable("codigo") Long codigo
    );
}
