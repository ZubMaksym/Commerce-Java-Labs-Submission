package market.cosmocats.messaging;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration(proxyBeanMethods = false)
class OrderKafkaConfiguration {
    @Bean
    NewTopic orderPlacedTopic() {
        return TopicBuilder.name(OrderPlaced.TOPIC).partitions(1).replicas(1).build();
    }

    @Bean
    DefaultErrorHandler orderListenerErrors() {
        var handler = new DefaultErrorHandler(new FixedBackOff(1_000, 2));
        handler.addNotRetryableExceptions(IllegalArgumentException.class);
        return handler;
    }
}
