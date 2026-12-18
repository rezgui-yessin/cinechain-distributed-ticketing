package com.cinechain.controller;

import com.cinechain.dto.seat.SeatDto;
import com.cinechain.service.SeatHoldService;
import com.cinechain.service.SeatService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class SeatController {

    private final SeatService seatService;
    private final SeatHoldService seatHoldService;

    @GetMapping("/api/screenings/{screeningId}/seats")
    public ResponseEntity<List<SeatDto>> getSeatsForScreening(
            @PathVariable Long screeningId,
            @RequestParam(required = false) String sessionId
    ) {
        return ResponseEntity.ok(seatService.getAvailableSeats(screeningId, sessionId));
    }

    @PostMapping("/api/screenings/{screeningId}/seats/{seatId}/hold")
    public ResponseEntity<Map<String, String>> holdSeat(
            @PathVariable Long screeningId,
            @PathVariable Long seatId,
            @RequestParam String sessionId
    ) {
        seatHoldService.holdSeat(screeningId, seatId, sessionId);
        return ResponseEntity.ok(Map.of("status", "HELD"));
    }

    @DeleteMapping("/api/screenings/{screeningId}/seats/{seatId}/hold")
    public ResponseEntity<Map<String, String>> releaseSeat(
            @PathVariable Long screeningId,
            @PathVariable Long seatId,
            @RequestParam String sessionId
    ) {
        seatHoldService.releaseSeat(screeningId, seatId, sessionId);
        return ResponseEntity.ok(Map.of("status", "RELEASED"));
    }

    @GetMapping("/api/halls/{hallId}/seats")
    public ResponseEntity<List<SeatDto>> getSeatsForHall(@PathVariable Long hallId) {
        return ResponseEntity.ok(seatService.getByHallId(hallId));
    }
}
