package com.cinechain.service;

import com.cinechain.dto.ticket.ValidationRequest;
import com.cinechain.entity.*;
import com.cinechain.enums.TicketStatus;
import com.cinechain.repository.TicketRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ValidationServiceTest {

    @Mock private TicketRepository ticketRepository;
    @Mock private BlockchainService blockchainService;
    @Mock private WebSocketPublisher wsPublisher;

    @InjectMocks private ValidationService validationService;

    private Ticket buildTicket(TicketStatus status, LocalDateTime endTime) {
        Cinema cinema = Cinema.builder().id(1L).name("CineChain Paris").build();
        Hall hall = Hall.builder().id(1L).name("Hall 1").cinema(cinema).build();
        Movie movie = Movie.builder().id(1L).title("Inception").build();
        Screening screening = Screening.builder()
                .id(1L).movie(movie).hall(hall)
                .startTime(endTime.minusHours(2)).endTime(endTime).build();
        User customer = User.builder().id(2L).email("cust@cinechain.com").firstName("John").lastName("Doe").build();
        Booking booking = Booking.builder().id(1L).bookingReference("BK-123").customer(customer).screening(screening).build();
        Seat seat = Seat.builder().id(1L).rowLabel("A").seatNumber(1).build();

        return Ticket.builder()
                .id(99L)
                .booking(booking)
                .seat(seat)
                .holderName("John Doe")
                .status(status)
                .qrCodeData("{\"ticketId\":99}")
                .build();
    }

    @Test
    void validateTicket_rejectsListedForResale() {
        Ticket ticket = buildTicket(TicketStatus.LISTED_FOR_RESALE, LocalDateTime.now().plusHours(2));
        when(ticketRepository.findByQrCodeData("{\"ticketId\":99}")).thenReturn(Optional.of(ticket));

        ValidationRequest req = new ValidationRequest();
        req.setQrCodeData("{\"ticketId\":99}");
        User admin = User.builder().id(1L).email("admin@cinechain.com").build();

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> validationService.validateTicket(req, admin));
        assertTrue(ex.getMessage().contains("listed for resale"));
        verify(ticketRepository, never()).save(any());
    }

    @Test
    void validateTicket_rejectsUsedTicket() {
        Ticket ticket = buildTicket(TicketStatus.USED, LocalDateTime.now().plusHours(2));
        when(ticketRepository.findByQrCodeData("{\"ticketId\":99}")).thenReturn(Optional.of(ticket));

        ValidationRequest req = new ValidationRequest();
        req.setQrCodeData("{\"ticketId\":99}");
        User admin = User.builder().id(1L).email("admin@cinechain.com").build();

        assertThrows(IllegalArgumentException.class, () -> validationService.validateTicket(req, admin));
    }

    @Test
    void validateTicket_marksActiveTicketAsUsed() {
        Ticket ticket = buildTicket(TicketStatus.ACTIVE, LocalDateTime.now().plusHours(2));
        when(ticketRepository.findByQrCodeData("{\"ticketId\":99}")).thenReturn(Optional.of(ticket));
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        ValidationRequest req = new ValidationRequest();
        req.setQrCodeData("{\"ticketId\":99}");
        User admin = User.builder().id(1L).email("admin@cinechain.com").build();

        var result = validationService.validateTicket(req, admin);
        assertEquals("USED", result.getStatus());
        verify(blockchainService).recordTransaction(eq(99L), eq(1L), any(), anyString());
    }
}
