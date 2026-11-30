package com.bancodigital.notification;

import com.bancodigital.event.TransferCompletedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class TransferNotificationConsumer {

    private static final Logger log = LoggerFactory.getLogger(TransferNotificationConsumer.class);

    @RabbitListener(queues = NotificationQueueConfig.QUEUE_NAME)
    public void consume(TransferCompletedEvent event) {
        log.info("Notificação simulada: transferência {} de {} da conta {} para a conta {} concluída",
                event.transactionId(), event.amount(), event.fromAccountId(), event.toAccountId());
    }
}
