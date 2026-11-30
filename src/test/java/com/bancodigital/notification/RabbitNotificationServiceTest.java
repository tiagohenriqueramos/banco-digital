package com.bancodigital.notification;

import com.bancodigital.event.TransferCompletedEvent;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.MessageConverter;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class RabbitNotificationServiceTest {

    @Test
    void publishesCompletedTransferToNotificationQueue() {
        RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
        RabbitNotificationService service = new RabbitNotificationService(rabbitTemplate);
        TransferCompletedEvent event = new TransferCompletedEvent(10L, 1L, 2L, new BigDecimal("30.00"));

        service.notifyTransferCompleted(event);

        verify(rabbitTemplate).convertAndSend(NotificationQueueConfig.QUEUE_NAME, event);
    }

    @Test
    void notificationMessageRoundTripsAsJson() {
        MessageConverter converter = new NotificationQueueConfig().notificationMessageConverter();
        TransferCompletedEvent event = new TransferCompletedEvent(10L, 1L, 2L, new BigDecimal("30.00"));

        var message = converter.toMessage(event, new MessageProperties());

        assertThat(message.getMessageProperties().getContentType()).isEqualTo("application/json");
        assertThat(converter.fromMessage(message)).isEqualTo(event);
    }
}
