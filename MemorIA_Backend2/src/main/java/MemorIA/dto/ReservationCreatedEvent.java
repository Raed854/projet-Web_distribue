package MemorIA.dto;

import java.io.Serializable;
import java.time.LocalDateTime;

public record ReservationCreatedEvent(
        Long reservationId,
        Long seanceId,
        Long accompagnantId,
        Long soignantId,
        String activiteNom,
        LocalDateTime dateReservation
) implements Serializable {}
