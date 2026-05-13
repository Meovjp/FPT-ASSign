package com.devteria.profile.configuration;

import com.devteria.profile.notification.dto.WorkflowNotificationEvent;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.ConsumerFactory;

@Configuration
@EnableKafka
public class KafkaConfig {

    @Value("${app.kafka.topics.workflow-notifications:workflow.notifications}")
    private String workflowNotificationsTopic;

    @Bean
    public NewTopic workflowNotificationsTopic() {
        return TopicBuilder.name(workflowNotificationsTopic)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, WorkflowNotificationEvent> kafkaListenerContainerFactory(
            ConsumerFactory<String, WorkflowNotificationEvent> consumerFactory) {
        ConcurrentKafkaListenerContainerFactory<String, WorkflowNotificationEvent> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory);
        return factory;
    }


}