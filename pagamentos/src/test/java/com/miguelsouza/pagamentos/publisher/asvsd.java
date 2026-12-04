package com.miguelsouza.pagamentos.publisher;

import com.miguelsouza.pagamentos.service.OutboxDispatchService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Processamento agendado do Outbox")
class OutboxPublisherTest {

    @Mock
    private OutboxDispatchService dispatchService;

    @InjectMocks
    private OutboxPublisher publisher;

    @BeforeEach
    void configurar() {

        ReflectionTestUtils.setField(
                publisher,
                "batchSize",
                10
        );
    }

    @Test
    @DisplayName("Deve encerrar quando nao existem eventos")
    void deveEncerrarSemEventos() {

        when(dispatchService.publicarProximoEvento())
                .thenReturn(false);

        publisher.publicarEventos();

        verify(dispatchService, times(1))
                .publicarProximoEvento();
    }

    @Test
    @DisplayName("Deve respeitar tamanho maximo do lote")
    void deveRespeitarTamanhoDoLote() {

        when(dispatchService.publicarProximoEvento())
                .thenReturn(true);

        publisher.publicarEventos();

        verify(dispatchService, times(10))
                .publicarProximoEvento();
    }

    @Test
    @DisplayName("Deve encerrar quando eventos acabarem")
    void deveEncerrarQuandoEventosAcabarem() {

        when(dispatchService.publicarProximoEvento())
                .thenReturn(
                        true,
                        true,
                        true,
                        false
                );

        publisher.publicarEventos();

        verify(dispatchService, times(4))
                .publicarProximoEvento();
    }

    @Test
    @DisplayName("Deve tratar falha inesperada do dispatcher")
    void deveTratarFalhaInesperada() {

        when(dispatchService.publicarProximoEvento())
                .thenThrow(
                        new IllegalStateException(
                                "Falha inesperada"
                        )
                );

        assertThatCode(
                publisher::publicarEventos
        ).doesNotThrowAnyException();

        verify(dispatchService, times(1))
                .publicarProximoEvento();
    }

    @Test
    @DisplayName("Deve respeitar lote configurado")
    void deveRespeitarLoteConfigurado() {

        ReflectionTestUtils.setField(
                publisher,
                "batchSize",
                3
        );

        when(dispatchService.publicarProximoEvento())
                .thenReturn(true);

        publisher.publicarEventos();

        verify(dispatchService, times(3))
                .publicarProximoEvento();
    }
}