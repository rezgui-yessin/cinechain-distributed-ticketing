package com.cinechain.service;

import com.cinechain.dto.resale.ResaleCreateRequest;
import com.cinechain.entity.*;
import com.cinechain.enums.TicketStatus;
import com.cinechain.exception.BadRequestException;
import com.cinechain.exception.UnauthorizedException;
import com.cinechain.repository.BookingRepository;
import com.cinechain.repository.ResaleListingRepository;
import com.cinechain.repository.TicketRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ResaleServiceTest {

    @Mock private ResaleListingRepository resaleListingRepository;
    @Mock private TicketRepository ticketRepository;
    @Mock private BookingRepository bookingRepository;
    @Mock private BlockchainService blockchainService;
    @Mock private QrCodeService qrCodeService;
    @Mock private ObjectMapper objectMapper;
    @Mock private WebSocketPublisher wsPublisher;

    @InjectMocks private ResaleService resaleService;

    private Ticket buildActiveTicket(Long ownerId, BigDecimal faceValue, LocalDateTime startTime) {
        User owner = User.builder().id(ownerId).email("owner@cinechain.com").firstName("A").lastName("B").build();
        Screening screening = Screening.builder()
                .id(1L).price(faceValue).startTime(startTime).endTime(startTime.plusHours(2)).build();
        Booking booking = Booking.builder().id(1L).customer(owner).screening(screening).build();
        return Ticket.builder().id(50L).booking(booking).status(TicketStatus.ACTIVE).build();
    }

    @Test
    void createListing_blocksOverFaceValueScalping() {
        Ticket ticket = buildActiveTicket(2L, BigDecimal.valueOf(15.00), LocalDateTime.now().plusHours(4));
        when(ticketRepository.findById(50L)).thenReturn(Optional.of(ticket));

        ResaleCreateRequest req = new ResaleCreateRequest();
        req.setTicketId(50L);
        req.setResalePrice(BigDecimal.valueOf(25.00));

        User owner = User.builder().id(2L).build();
        BadRequestException ex = assertThrows(BadRequestException.class, () -> resaleService.createListing(req, owner));
        assertTrue(ex.getMessage().contains("Anti-Scalping"));
    }

    @Test
    void createListing_blocksNonOwner() {
        Ticket ticket = buildActiveTicket(2L, BigDecimal.valueOf(15.00), LocalDateTime.now().plusHours(4));
        when(ticketRepository.findById(50L)).thenReturn(Optional.of(ticket));

        ResaleCreateRequest req = new ResaleCreateRequest();
        req.setTicketId(50L);
        req.setResalePrice(BigDecimal.valueOf(12.00));

        User stranger = User.builder().id(99L).build();
        assertThrows(UnauthorizedException.class, () -> resaleService.createListing(req, stranger));
    }
}
