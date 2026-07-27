package cn.byp.config;

import cn.byp.types.mq.UserBehaviorKafkaConstants;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    @Bean
    public NewTopic userBehaviorTopic() {
        return TopicBuilder.name(UserBehaviorKafkaConstants.TOPIC)
                .partitions(3)
                .replicas(1)
                .build();
    }

}
