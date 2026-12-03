package com.miguelsouza.faturamento.service;

import com.miguelsouza.faturamento.bucket.BucketFile;
import com.miguelsouza.faturamento.bucket.BucketService;
import com.miguelsouza.faturamento.exceptions.FalhaGeracaoNotaFiscalException;
import com.miguelsouza.faturamento.model.Pedido;
import com.miguelsouza.faturamento.publisher.FaturamentoPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.util.Objects;

@Slf4j
@Component
@RequiredArgsConstructor
public class GeradorNotaFiscalService {

    private final NotaFiscalService notaFiscalService;
    private final BucketService bucketService;
    private final FaturamentoPublisher faturamentoPublisher;

    public void gerar(Pedido pedido) {
        Objects.requireNonNull(pedido, "O pedido não pode ser nulo");
        String etapa = "geração do PDF";
        try {
            log.info("Gerando nota fiscal para o pedido: {}", pedido.codigo());

            byte[] notaFiscal = notaFiscalService.gerarNota(pedido);

            if (notaFiscal == null || notaFiscal.length == 0) {
                throw new IllegalStateException("O PDF gerado está vazio");
            }

            etapa = "preparação do arquivo";

            String nomeArquivo = String.format("notafiscal_pedido_%d.pdf", pedido.codigo());

            var file = new BucketFile(nomeArquivo, new ByteArrayInputStream(notaFiscal), MediaType.APPLICATION_PDF, notaFiscal.length);

            etapa = "upload da nota fiscal";

            bucketService.upload(file);

            etapa = "obtenção da URL";
            String arquivo = bucketService.getUrl(nomeArquivo);

            if (arquivo == null || arquivo.isBlank()) {
                throw new IllegalStateException("A URL da nota fiscal não foi retornada");
            }

            etapa = "publicação do faturamento no Kafka";
            faturamentoPublisher.publicar(pedido, arquivo);

            log.info("Nota fiscal gerada e enviada para o bucket: {}", nomeArquivo);
        } catch (Exception e) {
            log.error("Falha na {}. Pedido: {}", etapa, pedido.codigo(), e);
            throw new FalhaGeracaoNotaFiscalException(
                    "Não foi possível concluir o processamento da nota fiscal do pedido: "
                            + pedido.codigo(), etapa, e );
        }
    }
}
