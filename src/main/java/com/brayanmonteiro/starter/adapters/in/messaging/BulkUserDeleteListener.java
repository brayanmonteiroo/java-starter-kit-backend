package com.brayanmonteiro.starter.adapters.in.messaging;

import com.brayanmonteiro.starter.adapters.out.messaging.RabbitConfig;
import com.brayanmonteiro.starter.application.admin.ProcessBulkUserDeleteUseCase;
import com.brayanmonteiro.starter.domain.bulk.BulkUserDeleteMessage;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class BulkUserDeleteListener {
    private final ProcessBulkUserDeleteUseCase processBulkUserDeleteUseCase;

    public BulkUserDeleteListener(ProcessBulkUserDeleteUseCase processBulkUserDeleteUseCase) {
        this.processBulkUserDeleteUseCase = processBulkUserDeleteUseCase;
    }

    @RabbitListener(queues = RabbitConfig.BULK_DELETE_QUEUE)
    public void onMessage(BulkUserDeleteMessage message) {
        processBulkUserDeleteUseCase.execute(message.jobId());
    }
}
