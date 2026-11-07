package com.github.seecret1.transaction_service.kafka.consumer;

import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class TransactionDltConsumer {

    @KafkaListener(
            topics = "${app.kafka.dlt-topic}",
            groupId = "${app.kafka.dlt-group-id}",
            containerFactory = "dltKafkaListenerContainerFactory"
    )
    public void listen(ConsumerRecord<String, Object> record) {
        log.error("Transaction message moved to DLT: key={}, partition={}, offset={}, payload={}",
                record.key(), record.partition(), record.offset(), record.value());
    }
}
