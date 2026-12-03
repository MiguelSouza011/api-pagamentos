package com.miguelsouza.faturamento.service;

import com.miguelsouza.faturamento.dto.ItemNotaDTO;
import com.miguelsouza.faturamento.exceptions.FalhaGeracaoDocumentoException;
import com.miguelsouza.faturamento.mapper.ItemNotaMapper;
import com.miguelsouza.faturamento.model.Pedido;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotaFiscalService {

    @Value("classpath:reports/nota-fiscal.jrxml")
    private Resource notaFiscal;
    @Value("classpath:reports/ICompras NF-e Logo with Orange Swoosh.png")
    private Resource logo;
    private final ItemNotaMapper mapper;

    public byte[] gerarNota(Pedido pedido) {
        Objects.requireNonNull(pedido, "O pedido não pode ser nulo");
        String etapa = "leitura dos arquivos do relatório";
        try (InputStream inputStream = notaFiscal.getInputStream()) {

            Map<String, Object> parameters = new HashMap<>();

            etapa = "preenchimento dos dados do cliente";

            parameters.put("NOME", pedido.cliente().nome());
            parameters.put("CPF", pedido.cliente().cpf());
            parameters.put("LOGRADOURO", pedido.cliente().logradouro());
            parameters.put("NUMERO", pedido.cliente().numero());
            parameters.put("BAIRRO", pedido.cliente().bairro());
            parameters.put("EMAIL", pedido.cliente().email());
            parameters.put("TELEFONE", pedido.cliente().telefone());

            etapa = "preenchimento dos dados do pedido";

            parameters.put("DATA_PEDIDO", pedido.data());
            parameters.put("TOTAL_PEDIDO", pedido.total());

            parameters.put("LOGO", logo.getFile().getAbsolutePath());

            etapa = "mapeamento dos itens da nota fiscal";

            List<ItemNotaDTO> itens = pedido.itens().stream()
                    .map(item -> new ItemNotaDTO(
                            item.codigo(),
                            item.descricao(),
                            item.quantidade(),
                            item.valorUnitario(),
                            item.getValorTotal()))
                    .toList();

            JRBeanCollectionDataSource dataSource = new JRBeanCollectionDataSource(mapper.toDto(pedido.itens()));

            etapa = "compilação do relatório Jasper";
            JasperReport jasperReport = JasperCompileManager.compileReport(inputStream);
            etapa = "preenchimento do relatório Jasper";
            JasperPrint jasperPrint = JasperFillManager.fillReport(jasperReport, parameters, dataSource);

            etapa = "exportação do PDF";

            log.info("Nota fiscal gerada com sucesso. Pedido: {}", pedido.codigo());
            return JasperExportManager.exportReportToPdf(jasperPrint);

        } catch (IOException | JRException | RuntimeException e) {
            log.error("Falha na etapa: {}. Pedido: {}", etapa, pedido.codigo(), e);
            throw new FalhaGeracaoDocumentoException("Erro ao gerar documento da nota fiscal do pedido: "
                    + pedido.codigo(), etapa, e );
        }
    }
}
