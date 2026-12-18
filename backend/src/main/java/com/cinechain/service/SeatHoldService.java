package com.cinechain.service;

import com.cinechain.dto.websocket.SeatUpdatePayload;
import com.cinechain.entity.Seat;
import com.cinechain.exception.ResourceNotFoundException;
import com.cinechain.exception.SeatAlreadyBookedException;
import com.cinechain.repository.SeatRepository;
import com.cinechain.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class SeatHoldService {

    private static final long HOLD_TTL_SECONDS = 300; // 5 minutes

    private final SeatRepository seatRepository;
    private final TicketRepository ticketRepository;
    private final WebSocketPublisher wsPublisher;

    private record HoldEntry(String sessionId, Instant expiresAt) {}

    private final Map<String, HoldEntry> holds = new ConcurrentHashMap<>();

    private String key(Long screeningId, Long seatId) {
        return screeningId + ":" + seatId;
    }

    public boolean isHeldByOther(Long screeningId, Long seatId, String currentSessionId) {
        String k = key(screeningId, seatId);
        HoldEntry entry = holds.get(k);
        if (entry == null) return false;
        if (entry.expiresAt().isBefore(Instant.now())) {
            holds.remove(k, entry);
            return false;
        }
        return currentSessionId == null || !entry.sessionId().equals(currentSessionId);
    }

    public void holdSeat(Long screeningId, Long seatId, String sessionId) {
        if (ticketRepository.existsActiveByScreeningAndSeat(screeningId, seatId)) {
            throw new SeatAlreadyBookedException("Seat is already booked");
        }
        String k = key(screeningId, seatId);
        HoldEntry existing = holds.get(k);
        if (existing != null && !existing.expiresAt().isBefore(Instant.now()) && !existing.sessionId().equals(sessionId)) {
            throw new SeatAlreadyBookedException("Seat is currently selected by another user");
        }

        Seat seat = seatRepository.findById(seatId)
                .orElseThrow(() -> new ResourceNotFoundException("Seat not found: " + seatId));

        holds.put(k, new HoldEntry(sessionId, Instant.now().plusSeconds(HOLD_TTL_SECONDS)));

        wsPublisher.publishSeatBooked(SeatUpdatePayload.builder()
                .screeningId(screeningId)
                .seatId(seat.getId())
                .rowLabel(seat.getRowLabel())
                .seatNumber(seat.getSeatNumber())
                .seatType(seat.getSeatType() != null ? seat.getSeatType().name() : "STANDARD")
                .available(false)
                .build());
    }

    public void releaseSeat(Long screeningId, Long seatId, String sessionId) {
        String k = key(screeningId, seatId);
        HoldEntry existing = holds.get(k);
        if (existing == null || !existing.sessionId().equals(sessionId)) {
            return;
        }
        holds.remove(k, existing);

        if (!ticketRepository.existsActiveByScreeningAndSeat(screeningId, seatId)) {
            seatRepository.findById(seatId).ifPresent(seat ->
                    wsPublisher.publishSeatReleased(SeatUpdatePayload.builder()
                            .screeningId(screeningId)
                            .seatId(seat.getId())
                            .rowLabel(seat.getRowLabel())
                            .seatNumber(seat.getSeatNumber())
                            .seatType(seat.getSeatType() != null ? seat.getSeatType().name() : "STANDARD")
                            .available(true)
                            .build())
            );
        }
    }

    public void clearHoldOnBooked(Long screeningId, Long seatId) {
        holds.remove(key(screeningId, seatId));
    }
}
