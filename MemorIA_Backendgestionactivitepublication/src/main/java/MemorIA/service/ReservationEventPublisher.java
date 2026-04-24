package MemorIA.service;

import MemorIA.config.RabbitConfig;
import MemorIA.dto.ReservationCreatedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
public class ReservationEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(ReservationEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public ReservationEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishReservationCreated(ReservationCreatedEvent event) {
        try {
            rabbitTemplate.convertAndSend(
                    RabbitConfig.EXCHANGE,
                    RabbitConfig.RESERVATION_CREATED_ROUTING_KEY,
                    event
            );
            log.info("[AMQP] Published reservation.created id={}", event.reservationId());
        } catch (AmqpException e) {
            log.error("[AMQP] Failed to publish reservation.created id={}: {}",
                    event.reservationId(), e.getMessage());
        }
    }
}
