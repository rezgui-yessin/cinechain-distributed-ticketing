package com.cinechain.controller;

import com.cinechain.dto.booking.BookingDto;
import com.cinechain.dto.booking.BookingRequest;
import com.cinechain.entity.User;
import com.cinechain.enums.BookingStatus;
import com.cinechain.exception.UnauthorizedException;
import com.cinechain.service.BookingService;
import jakarta.validation.Valid;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    @PreAuthorize("hasRole('CUSTOMER')")
    @PostMapping("/api/bookings")
    public ResponseEntity<BookingDto> createBooking(
            @Valid @RequestBody BookingRequest request,
            @AuthenticationPrincipal User currentUser
    ) {
        return new ResponseEntity<>(bookingService.createBooking(request, currentUser.getId()), HttpStatus.CREATED);
    }

    @PreAuthorize("hasRole('CUSTOMER')")
    @GetMapping("/api/bookings/my")
    public ResponseEntity<List<BookingDto>> getMyBookings(@AuthenticationPrincipal User currentUser) {
        PageRequest pageRequest = PageRequest.of(0, 100, Sort.by(Sort.Direction.DESC, "createdAt"));
        return ResponseEntity.ok(bookingService.getBookingsByCustomer(currentUser.getId(), pageRequest).getContent());
    }

    @PreAuthorize("hasRole('CUSTOMER')")
    @GetMapping("/api/customer/bookings")
    public ResponseEntity<Page<BookingDto>> getCustomerBookings(
            @AuthenticationPrincipal User currentUser,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return ResponseEntity.ok(bookingService.getBookingsByCustomer(currentUser.getId(), pageRequest));
    }

    @PreAuthorize("hasAnyRole('ADMIN','CUSTOMER')")
    @GetMapping("/api/bookings/{id}")
    public ResponseEntity<BookingDto> getBookingById(
            @PathVariable Long id,
            @AuthenticationPrincipal User currentUser
    ) {
        BookingDto booking = bookingService.getBookingById(id);
        boolean isAdmin = currentUser.getRole().name().equals("ADMIN");
        if (!isAdmin && !booking.getCustomerId().equals(currentUser.getId())) {
            throw new UnauthorizedException("You are not authorized to view this booking");
        }
        return ResponseEntity.ok(booking);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/api/admin/bookings")
    public ResponseEntity<Page<BookingDto>> getAllBookings(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return ResponseEntity.ok(bookingService.getAllBookings(pageRequest));
    }

    @PreAuthorize("hasAnyRole('ADMIN','CUSTOMER')")
    @PostMapping("/api/bookings/{id}/cancel")
    public ResponseEntity<BookingDto> cancelBooking(
            @PathVariable Long id,
            @AuthenticationPrincipal User currentUser
    ) {
        boolean isAdmin = currentUser.getRole().name().equals("ADMIN");
        return ResponseEntity.ok(bookingService.cancelBooking(id, currentUser.getId(), isAdmin));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/api/admin/bookings/{id}")
    public ResponseEntity<BookingDto> updateBooking(
            @PathVariable Long id,
            @RequestBody AdminBookingUpdateRequest request
    ) {
        return ResponseEntity.ok(bookingService.updateBooking(id, request.getStatus(), request.getTotalAmount()));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/api/admin/bookings/{id}")
    public ResponseEntity<Void> deleteBooking(@PathVariable Long id) {
        bookingService.deleteBooking(id);
        return ResponseEntity.noContent().build();
    }

    @Data
    public static class AdminBookingUpdateRequest {
        private BookingStatus status;
        private BigDecimal totalAmount;
    }
}
