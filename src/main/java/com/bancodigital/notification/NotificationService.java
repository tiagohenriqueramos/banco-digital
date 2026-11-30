package com.bancodigital.notification;

import com.bancodigital.event.TransferCompletedEvent;

public interface NotificationService {

    void notifyTransferCompleted(TransferCompletedEvent event);
}
