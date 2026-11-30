package com.bancodigital.notification;

import com.bancodigital.event.TransferCompletedEvent;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
public class RabbitNotificationService implements NotificationService {

    private final RabbitTemplate rabbitTemplate;

    public RabbitNotificationService(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    public void notifyTransferCompleted(TransferCompletedEvent event) {
        rabbitTemplate.convertAndSend(NotificationQueueConfig.QUEUE_NAME, event);
    }
}
