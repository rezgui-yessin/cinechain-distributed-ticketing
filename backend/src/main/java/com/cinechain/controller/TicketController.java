package com.cinechain.controller;

import com.cinechain.dto.ticket.HolderNameUpdateRequest;
import com.cinechain.dto.ticket.TicketDto;
import com.cinechain.dto.ticket.ValidationRequest;
import com.cinechain.entity.User;
import com.cinechain.enums.TicketStatus;
import com.cinechain.service.TicketService;
import com.cinechain.service.ValidationService;
import jakarta.validation.Valid;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;
    private final ValidationService validationService;

    @PreAuthorize("hasRole('CUSTOMER')")
    @GetMapping({"/api/customer/tickets", "/api/tickets/my"})
    public ResponseEntity<List<TicketDto>> getCustomerTickets(@AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ticketService.getMyTickets(currentUser.getId()));
    }

    @PreAuthorize("hasAnyRole('ADMIN','CUSTOMER')")
    @GetMapping("/api/tickets/{id}")
    public ResponseEntity<TicketDto> getTicketById(
            @PathVariable Long id,
            @AuthenticationPrincipal User currentUser
    ) {
        boolean isAdmin = currentUser.getRole().name().equals("ADMIN");
        return ResponseEntity.ok(ticketService.getTicketById(id, currentUser.getId(), isAdmin));
    }

    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    @PostMapping("/api/tickets/{id}/cancel")
    public ResponseEntity<TicketDto> cancelTicket(
            @PathVariable Long id,
            @AuthenticationPrincipal User currentUser
    ) {
        boolean isAdmin = currentUser.getRole().name().equals("ADMIN");
        return ResponseEntity.ok(ticketService.cancelTicket(id, currentUser.getId(), isAdmin));
    }

    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    @PutMapping({"/api/tickets/{id}/holder", "/api/tickets/{id}/holder-name"})
    public ResponseEntity<TicketDto> updateHolderName(
            @PathVariable Long id,
            @Valid @RequestBody HolderNameUpdateRequest request,
            @AuthenticationPrincipal User currentUser
    ) {
        boolean isAdmin = currentUser.getRole().name().equals("ADMIN");
        return ResponseEntity.ok(ticketService.changeHolderName(id, currentUser.getId(), request.getHolderName(), isAdmin));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/api/admin/tickets")
    public ResponseEntity<Page<TicketDto>> getAllTickets(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"));
        return ResponseEntity.ok(ticketService.getAllTickets(pageRequest));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/api/admin/tickets/{id}")
    public ResponseEntity<TicketDto> adminUpdateTicket(
            @PathVariable Long id,
            @RequestBody AdminTicketUpdateRequest request
    ) {
        return ResponseEntity.ok(ticketService.adminUpdateTicket(id, request.getHolderName(), request.getStatus()));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/api/admin/tickets/{id}")
    public ResponseEntity<Void> deleteTicket(@PathVariable Long id) {
        ticketService.deleteTicket(id);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/api/admin/tickets/{id}/verify")
    public ResponseEntity<TicketDto> verifyTicketById(
            @PathVariable Long id,
            @AuthenticationPrincipal User currentUser
    ) {
        TicketDto ticket = ticketService.getTicketById(id, currentUser.getId(), true);
        ValidationRequest req = new ValidationRequest();
        req.setQrCodeData(ticket.getQrCodeData());
        return ResponseEntity.ok(validationService.validateTicket(req, currentUser));
    }

    @Data
    public static class AdminTicketUpdateRequest {
        private String holderName;
        private TicketStatus status;
    }
}
