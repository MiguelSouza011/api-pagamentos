package com.miguelsouza.pagamentos.publisher;

import com.miguelsouza.pagamentos.service.OutboxDispatchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "outbox",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class OutboxPublisher {

    private final OutboxDispatchService dispatchService;

    @Value("${outbox.batch-size:10}")
    private int batchSize;

    @Scheduled(
            fixedDelayString = "${outbox.fixed-delay:3000}"
    )
    public void publicarEventos() {

        for (int i = 0; i < batchSize; i++) {

            try {

                boolean processado =
                        dispatchService.publicarProximoEvento();

                if (!processado) {
                    break;
                }

            } catch (RuntimeException exception) {

                log.error(
                        "Erro no processamento do outbox: {}",
                        exception.getClass().getSimpleName()
                );

                break;
            }
        }
    }
}
