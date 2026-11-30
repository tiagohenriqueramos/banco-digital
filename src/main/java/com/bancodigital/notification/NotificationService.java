package com.bancodigital.notification;

import com.bancodigital.event.TransferCompletedEvent;

/**
 * Canal de notificação ao cliente. A implementação atual apenas registra em log;
 * em produção poderia ser substituída por e-mail, SMS ou push.
 */
public interface NotificationService {

    void notifyTransferCompleted(TransferCompletedEvent event);
}
