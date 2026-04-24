package MemorIA.service;

import MemorIA.config.RabbitConfig;
import MemorIA.dto.ReservationCreatedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

@Component
public class ReservationEventListener {

    private static final Logger log = LoggerFactory.getLogger(ReservationEventListener.class);

    private final SimpMessagingTemplate messagingTemplate;

    public ReservationEventListener(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    @RabbitListener(queues = RabbitConfig.RESERVATION_CREATED_QUEUE)
    public void onReservationCreated(ReservationCreatedEvent event) {
        log.info("[AMQP] Received reservation.created id={} accompagnant={} soignant={}",
                event.reservationId(), event.accompagnantId(), event.soignantId());

        if (event.soignantId() != null) {
            messagingTemplate.convertAndSend(
                    "/topic/notifications/soignant/" + event.soignantId(),
                    event
            );
        }
        if (event.accompagnantId() != null) {
            messagingTemplate.convertAndSend(
                    "/topic/notifications/accompagnant/" + event.accompagnantId(),
                    event
            );
        }
    }
}
