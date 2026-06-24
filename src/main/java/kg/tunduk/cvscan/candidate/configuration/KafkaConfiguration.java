package kg.tunduk.cvscan.candidate.configuration;

import kg.tunduk.cvscan.candidate.application.exception.CandidateAlreadyExistsException;
import kg.tunduk.cvscan.candidate.application.exception.DuplicateEmailException;
import kg.tunduk.cvscan.candidate.application.exception.EventValidationException;
import kg.tunduk.cvscan.candidate.application.exception.NonRetryableKafkaEventException;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.Serializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.boot.autoconfigure.kafka.ConcurrentKafkaListenerContainerFactoryConfigurer;
import org.springframework.boot.autoconfigure.kafka.KafkaConnectionDetails;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.DelegatingByTypeSerializer;
import org.springframework.kafka.support.serializer.DeserializationException;
import org.springframework.kafka.support.serializer.JsonSerializer;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;

import java.util.LinkedHashMap;
import java.util.Map;

@Configuration
public class KafkaConfiguration {

    @Bean
    ProducerFactory<Object, Object> kafkaProducerFactory(
            org.springframework.boot.autoconfigure.kafka.KafkaProperties properties,
            KafkaConnectionDetails connectionDetails
    ) {
        JsonSerializer<Object> jsonSerializer = new JsonSerializer<>();

        Map<Class<?>, Serializer<?>> keySerializers = new LinkedHashMap<>();
        keySerializers.put(byte[].class, new ByteArraySerializer());
        keySerializers.put(String.class, new StringSerializer());

        Map<Class<?>, Serializer<?>> valueSerializers = new LinkedHashMap<>();
        valueSerializers.put(byte[].class, new ByteArraySerializer());
        valueSerializers.put(Object.class, jsonSerializer);

        Map<String, Object> producerProperties = properties.buildProducerProperties();
        producerProperties.put(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG,
                connectionDetails.getProducer().getBootstrapServers()
        );

        return new DefaultKafkaProducerFactory<>(
                producerProperties,
                new DelegatingByTypeSerializer(keySerializers, true),
                new DelegatingByTypeSerializer(valueSerializers, true)
        );
    }

    @Bean
    KafkaTemplate<Object, Object> kafkaTemplate(
            ProducerFactory<Object, Object> producerFactory
    ) {
        return new KafkaTemplate<>(producerFactory);
    }

    @Bean
    KafkaAdmin.NewTopics candidateTopics(KafkaProperties properties) {
        return new KafkaAdmin.NewTopics(
                TopicBuilder.name(properties.topics().cvParsed())
                        .partitions(properties.partitions())
                        .replicas(properties.replicas())
                        .build(),
                TopicBuilder.name(properties.topics().cvParsedDlt())
                        .partitions(properties.partitions())
                        .replicas(properties.replicas())
                        .build(),
                TopicBuilder.name(properties.topics().statusChanged())
                        .partitions(properties.partitions())
                        .replicas(properties.replicas())
                        .build()
        );
    }

    @Bean
    DefaultErrorHandler kafkaErrorHandler(
            KafkaTemplate<Object, Object> kafkaTemplate,
            KafkaProperties properties
    ) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                kafkaTemplate,
                (ConsumerRecord<?, ?> record, Exception exception) ->
                        new TopicPartition(
                                properties.topics().cvParsedDlt(),
                                record.partition()
                        )
        );
        recoverer.setFailIfSendResultIsError(true);

        KafkaProperties.Retry retry = properties.retry();
        ExponentialBackOffWithMaxRetries backOff =
                new ExponentialBackOffWithMaxRetries(Math.max(0, retry.maxAttempts() - 1));
        backOff.setInitialInterval(retry.initialInterval().toMillis());
        backOff.setMultiplier(retry.multiplier());
        backOff.setMaxInterval(retry.maxInterval().toMillis());

        DefaultErrorHandler errorHandler = new DefaultErrorHandler(recoverer, backOff);
        errorHandler.addNotRetryableExceptions(
                EventValidationException.class,
                NonRetryableKafkaEventException.class,
                DuplicateEmailException.class,
                CandidateAlreadyExistsException.class,
                DeserializationException.class
        );
        return errorHandler;
    }

    @Bean
    ConcurrentKafkaListenerContainerFactory<Object, Object> kafkaListenerContainerFactory(
            ConcurrentKafkaListenerContainerFactoryConfigurer configurer,
            ConsumerFactory<Object, Object> consumerFactory,
            DefaultErrorHandler kafkaErrorHandler,
            KafkaProperties properties
    ) {
        ConcurrentKafkaListenerContainerFactory<Object, Object> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        configurer.configure(factory, consumerFactory);
        factory.setCommonErrorHandler(kafkaErrorHandler);
        factory.setConcurrency(properties.consumerConcurrency());
        return factory;
    }
}
