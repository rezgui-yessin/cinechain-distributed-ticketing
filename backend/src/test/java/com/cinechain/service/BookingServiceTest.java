package com.cinechain.service;

import com.cinechain.dto.booking.BookingRequest;
import com.cinechain.entity.*;
import com.cinechain.enums.SeatType;
import com.cinechain.exception.SeatAlreadyBookedException;
import com.cinechain.repository.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock private BookingRepository bookingRepository;
    @Mock private ScreeningRepository screeningRepository;
    @Mock private SeatRepository seatRepository;
    @Mock private TicketRepository ticketRepository;
    @Mock private UserRepository userRepository;
    @Mock private ResaleListingRepository resaleListingRepository;
    @Mock private TicketNftStubRepository ticketNftStubRepository;
    @Mock private QrCodeService qrCodeService;
    @Mock private BlockchainService blockchainService;
    @Mock private ObjectMapper objectMapper;
    @Mock private WebSocketPublisher wsPublisher;
    @Mock private SeatHoldService seatHoldService;

    @InjectMocks private BookingService bookingService;

    @Test
    void createBooking_throwsConflictWhenSeatAlreadyBooked() {
        User customer = User.builder().id(2L).firstName("John").lastName("Doe").build();
        Hall hall = Hall.builder().id(10L).name("Hall 1").build();
        Screening screening = Screening.builder()
                .id(5L).hall(hall).price(BigDecimal.TEN)
                .startTime(LocalDateTime.now().plusDays(1)).build();
        Seat seat = Seat.builder().id(100L).hall(hall).rowLabel("A").seatNumber(1).seatType(SeatType.STANDARD).build();

        when(userRepository.findById(2L)).thenReturn(Optional.of(customer));
        when(screeningRepository.findById(5L)).thenReturn(Optional.of(screening));
        when(seatRepository.findByIdWithLock(100L)).thenReturn(Optional.of(seat));
        when(ticketRepository.existsActiveByScreeningAndSeat(5L, 100L)).thenReturn(true);

        BookingRequest req = new BookingRequest();
        req.setScreeningId(5L);
        req.setSeatIds(List.of(100L));

        assertThrows(SeatAlreadyBookedException.class, () -> bookingService.createBooking(req, 2L));
        verify(bookingRepository, never()).save(any());
    }
}
