package com.bancodigital.notification;

import com.bancodigital.event.TransferCompletedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class LoggingNotificationService implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(LoggingNotificationService.class);

    @Override
    public void notifyTransferCompleted(TransferCompletedEvent event) {
        log.info("Notificação: transferência {} de {} para conta {} concluída (conta origem {} -> clientes notificados)",
                event.transactionId(), event.amount(), event.toAccountId(), event.fromAccountId());
    }
}
