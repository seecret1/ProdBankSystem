package com.github.seecret1.transaction_service.service.process;

import com.github.seecret1.transaction_service.dto.message.TransactionMessage;
import com.github.seecret1.transaction_service.service.TransactionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionMessageProcessing { //TODO: добавить логгирование сообщений

    private final TransactionService transactionService;

    public void processingRequest(List<ConsumerRecord<String, TransactionMessage>> records) {
        transactionService.processRequest(getTransactionMessagesList(records));
    }

    public void processingResponse(List<ConsumerRecord<String, TransactionMessage>> records) {
        transactionService.processResponse(getTransactionMessagesList(records));
    }

    private List<TransactionMessage> getTransactionMessagesList(List<ConsumerRecord<String, TransactionMessage>> records) {
        return records.stream()
                .map(ConsumerRecord::value) //TODO: логгировать
                .toList();
    }
}
