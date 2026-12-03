package com.miguelsouza.pagamentos.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
public class KafkaConfig {

    public static final String PAGAMENTOS_APROVADOS =
            "pagamentos-aprovados";

    @Bean
    public NewTopic pagamentosAprovadosTopic() {

        return TopicBuilder
                .name(PAGAMENTOS_APROVADOS)
                .partitions(3)
                .replicas(1)
                .build();
    }
}
