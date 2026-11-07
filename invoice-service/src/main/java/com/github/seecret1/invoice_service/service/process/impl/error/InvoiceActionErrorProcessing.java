package com.github.seecret1.invoice_service.service.process.impl.error;

import com.github.seecret1.invoice_service.config.kafka.properties.KafkaProperties;
import com.github.seecret1.invoice_service.kafka.producer.OrderMessageKafkaProducerService;
import com.github.seecret1.invoice_service.mapper.InvoiceMapper;
import com.github.seecret1.invoice_service.service.process.AbstractOrderErrorProcessing;
import org.springframework.stereotype.Service;

@Service
public class InvoiceActionErrorProcessing extends AbstractOrderErrorProcessing {

    private final KafkaProperties kafkaProperties;

    public InvoiceActionErrorProcessing(
            OrderMessageKafkaProducerService producerService,
            InvoiceMapper invoiceMapper,
            KafkaProperties kafkaProperties
    ) {
        super(producerService, invoiceMapper);
        this.kafkaProperties = kafkaProperties;
    }

    @Override
    protected String responseTopic() {
        return kafkaProperties.getInvoiceActionResults();
    }
}
