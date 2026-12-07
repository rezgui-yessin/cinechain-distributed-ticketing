import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { BookingService } from '../../../core/services/booking.service';
import { TicketService } from '../../../core/services/ticket.service';
import { Booking } from '../../../core/models/booking.model';
import { Ticket } from '../../../core/models/ticket.model';

@Component({
  selector: 'app-booking-management',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './booking-management.component.html',
  styleUrls: []
})
export class BookingManagementComponent implements OnInit {
  activeTab: 'bookings' | 'tickets' = 'bookings';

  // Bookings state
  bookings: Booking[] = [];
  filteredBookings: Booking[] = [];
  selectedBooking: Booking | null = null;
  loading = true;
  searchTerm = '';
  selectedStatus = '';

  currentPage = 0;
  totalPages = 1;
  pageSize = 15;
  totalElements = 0;

  isDetailsModalOpen = false;
  cancelConfirmBooking: Booking | null = null;
  deleteConfirmBooking: Booking | null = null;
  editBookingTarget: Booking | null = null;
  editBookingStatus = 'CONFIRMED';
  editBookingAmount = 0;

  // Tickets state
  tickets: Ticket[] = [];
  filteredTickets: Ticket[] = [];
  loadingTickets = false;
  ticketSearchTerm = '';
  selectedTicketStatus = '';
  ticketPage = 0;
  ticketTotalPages = 1;
  ticketTotalElements = 0;

  editTicketTarget: { id: number; holderName: string; status: string } | null = null;
  deleteConfirmTicketId: number | null = null;
  actionLoading = false;

  successMessage = '';
  errorMessage = '';

  statuses = ['CONFIRMED', 'PENDING', 'CANCELLED'];
  ticketStatuses = ['ACTIVE', 'USED', 'CANCELLED', 'EXPIRED'];

  constructor(
    private bookingService: BookingService,
    private ticketService: TicketService
  ) {}

  ngOnInit(): void {
    this.loadBookings();
  }

  switchTab(tab: 'bookings' | 'tickets'): void {
    this.activeTab = tab;
    if (tab === 'tickets' && this.tickets.length === 0) {
      this.loadTickets(0);
    }
  }

  loadBookings(page = 0): void {
    this.loading = true;
    this.currentPage = page;
    this.bookingService.getAdminBookings(page, this.pageSize, this.selectedStatus || undefined).subscribe({
      next: (res) => {
        if (res && res.content) {
          this.bookings = res.content;
          this.totalPages = res.totalPages || 1;
          this.totalElements = res.totalElements || res.content.length;
        } else if (Array.isArray(res)) {
          this.bookings = res;
          this.totalPages = 1;
          this.totalElements = res.length;
        }
        this.applySearchFilter();
        this.loading = false;
      },
      error: (err) => {
        console.error('Error fetching bookings', err);
        this.loading = false;
      }
    });
  }

  loadTickets(page = 0): void {
    this.loadingTickets = true;
    this.ticketPage = page;
    this.ticketService.getAdminTickets(page, 20).subscribe({
      next: (res) => {
        if (res && res.content) {
          this.tickets = res.content;
          this.ticketTotalPages = res.totalPages || 1;
          this.ticketTotalElements = res.totalElements || res.content.length;
        } else if (Array.isArray(res)) {
          this.tickets = res;
          this.ticketTotalPages = 1;
          this.ticketTotalElements = res.length;
        }
        this.applyTicketFilter();
        this.loadingTickets = false;
      },
      error: (err) => {
        console.error('Error fetching tickets', err);
        this.loadingTickets = false;
      }
    });
  }

  applySearchFilter(): void {
    if (!this.searchTerm) {
      this.filteredBookings = [...this.bookings];
    } else {
      const term = this.searchTerm.toLowerCase();
      this.filteredBookings = this.bookings.filter(b =>
        b.bookingReference.toLowerCase().includes(term) ||
        (b.customerName && b.customerName.toLowerCase().includes(term)) ||
        (b.customerEmail && b.customerEmail.toLowerCase().includes(term)) ||
        (b.movieTitle && b.movieTitle.toLowerCase().includes(term))
      );
    }
  }

  applyTicketFilter(): void {
    let list = [...this.tickets];
    if (this.selectedTicketStatus) {
      list = list.filter(t => t.status === this.selectedTicketStatus);
    }
    if (this.ticketSearchTerm.trim()) {
      const term = this.ticketSearchTerm.toLowerCase().trim();
      list = list.filter(t =>
        (t.holderName && t.holderName.toLowerCase().includes(term)) ||
        (t.movieTitle && t.movieTitle.toLowerCase().includes(term)) ||
        (t.bookingReference && t.bookingReference.toLowerCase().includes(term)) ||
        t.id.toString().includes(term)
      );
    }
    this.filteredTickets = list;
  }

  onStatusChange(): void {
    this.loadBookings(0);
  }

  openDetailsModal(booking: Booking): void {
    this.selectedBooking = booking;
    this.isDetailsModalOpen = true;
    this.bookingService.getBooking(booking.id).subscribe({
      next: (fullBooking) => {
        this.selectedBooking = fullBooking;
      },
      error: () => {}
    });
  }

  closeDetailsModal(): void {
    this.selectedBooking = null;
    this.isDetailsModalOpen = false;
  }

  // Edit Booking
  openEditBookingModal(booking: Booking): void {
    this.editBookingTarget = booking;
    this.editBookingStatus = booking.status;
    this.editBookingAmount = booking.totalAmount;
    this.errorMessage = '';
  }

  closeEditBookingModal(): void {
    this.editBookingTarget = null;
  }

  saveBookingEdit(): void {
    if (!this.editBookingTarget) return;
    this.actionLoading = true;
    this.bookingService.updateAdminBooking(this.editBookingTarget.id, {
      status: this.editBookingStatus,
      totalAmount: this.editBookingAmount
    }).subscribe({
      next: () => {
        this.actionLoading = false;
        this.showSuccess(`Booking ${this.editBookingTarget?.bookingReference} updated.`);
        this.editBookingTarget = null;
        this.loadBookings(this.currentPage);
        if (this.activeTab === 'tickets') this.loadTickets(this.ticketPage);
      },
      error: (err) => {
        this.actionLoading = false;
        this.showError(err?.error?.message || 'Failed to update booking');
      }
    });
  }

  // Cancel Booking
  confirmCancelBooking(booking: Booking): void {
    this.cancelConfirmBooking = booking;
  }

  abortCancel(): void {
    this.cancelConfirmBooking = null;
  }

  executeCancelBooking(bookingId: number): void {
    this.bookingService.cancelBooking(bookingId).subscribe({
      next: () => {
        this.showSuccess('Booking successfully cancelled and tickets voided');
        this.cancelConfirmBooking = null;
        if (this.selectedBooking && this.selectedBooking.id === bookingId) {
          this.selectedBooking.status = 'CANCELLED';
        }
        this.loadBookings(this.currentPage);
        if (this.activeTab === 'tickets') this.loadTickets(this.ticketPage);
      },
      error: (err) => {
        this.showError(err.error?.message || 'Failed to cancel booking');
        this.cancelConfirmBooking = null;
      }
    });
  }

  // Delete Booking
  confirmDeleteBooking(booking: Booking): void {
    this.deleteConfirmBooking = booking;
  }

  abortDeleteBooking(): void {
    this.deleteConfirmBooking = null;
  }

  executeDeleteBooking(bookingId: number): void {
    this.actionLoading = true;
    this.bookingService.deleteAdminBooking(bookingId).subscribe({
      next: () => {
        this.actionLoading = false;
        this.showSuccess('Booking permanently deleted.');
        this.deleteConfirmBooking = null;
        if (this.selectedBooking?.id === bookingId) {
          this.closeDetailsModal();
        }
        this.loadBookings(this.currentPage);
        if (this.activeTab === 'tickets') this.loadTickets(this.ticketPage);
      },
      error: (err) => {
        this.actionLoading = false;
        this.deleteConfirmBooking = null;
        this.showError(err?.error?.message || 'Failed to delete booking');
      }
    });
  }

  // Ticket Actions (Verify, Edit, Cancel, Delete)
  verifyTicket(ticketId: number): void {
    this.actionLoading = true;
    this.ticketService.verifyAdminTicket(ticketId).subscribe({
      next: () => {
        this.actionLoading = false;
        this.showSuccess(`Ticket #${ticketId} verified & marked as USED.`);
        if (this.selectedBooking) {
          this.openDetailsModal(this.selectedBooking);
        }
        this.loadBookings(this.currentPage);
        if (this.activeTab === 'tickets') this.loadTickets(this.ticketPage);
      },
      error: (err) => {
        this.actionLoading = false;
        this.showError(err?.error?.message || `Ticket #${ticketId} verification failed.`);
      }
    });
  }

  openEditTicketModal(t: { id: number; holderName: string; status: string }): void {
    this.editTicketTarget = { id: t.id, holderName: t.holderName, status: t.status };
    this.errorMessage = '';
  }

  closeEditTicketModal(): void {
    this.editTicketTarget = null;
  }

  saveTicketEdit(): void {
    if (!this.editTicketTarget) return;
    this.actionLoading = true;
    this.ticketService.updateAdminTicket(this.editTicketTarget.id, {
      holderName: this.editTicketTarget.holderName,
      status: this.editTicketTarget.status
    }).subscribe({
      next: () => {
        this.actionLoading = false;
        this.showSuccess(`Ticket #${this.editTicketTarget?.id} updated.`);
        this.editTicketTarget = null;
        if (this.selectedBooking) {
          this.openDetailsModal(this.selectedBooking);
        }
        if (this.activeTab === 'tickets') this.loadTickets(this.ticketPage);
      },
      error: (err) => {
        this.actionLoading = false;
        this.showError(err?.error?.message || 'Failed to update ticket');
      }
    });
  }

  cancelTicket(ticketId: number): void {
    this.actionLoading = true;
    this.ticketService.cancelTicket(ticketId).subscribe({
      next: () => {
        this.actionLoading = false;
        this.showSuccess(`Ticket #${ticketId} cancelled.`);
        if (this.selectedBooking) {
          this.openDetailsModal(this.selectedBooking);
        }
        this.loadBookings(this.currentPage);
        if (this.activeTab === 'tickets') this.loadTickets(this.ticketPage);
      },
      error: (err) => {
        this.actionLoading = false;
        this.showError(err?.error?.message || 'Failed to cancel ticket');
      }
    });
  }

  confirmDeleteTicket(ticketId: number): void {
    this.deleteConfirmTicketId = ticketId;
  }

  abortDeleteTicket(): void {
    this.deleteConfirmTicketId = null;
  }

  executeDeleteTicket(): void {
    if (!this.deleteConfirmTicketId) return;
    const id = this.deleteConfirmTicketId;
    this.actionLoading = true;
    this.ticketService.deleteAdminTicket(id).subscribe({
      next: () => {
        this.actionLoading = false;
        this.deleteConfirmTicketId = null;
        this.showSuccess(`Ticket #${id} permanently deleted.`);
        if (this.selectedBooking) {
          this.openDetailsModal(this.selectedBooking);
        }
        this.loadBookings(this.currentPage);
        if (this.activeTab === 'tickets') this.loadTickets(this.ticketPage);
      },
      error: (err) => {
        this.actionLoading = false;
        this.deleteConfirmTicketId = null;
        this.showError(err?.error?.message || 'Failed to delete ticket');
      }
    });
  }

  showSuccess(msg: string): void {
    this.errorMessage = '';
    this.successMessage = msg;
    setTimeout(() => this.successMessage = '', 4500);
  }

  showError(msg: string): void {
    this.successMessage = '';
    this.errorMessage = msg;
    setTimeout(() => this.errorMessage = '', 5000);
  }

  getStatusBadgeClass(status: string): string {
    switch (status) {
      case 'CONFIRMED':
      case 'ACTIVE':
        return 'bg-emerald-500/10 text-emerald-400 border border-emerald-500/30';
      case 'PENDING':
      case 'USED':
        return 'bg-amber-500/10 text-amber-400 border border-amber-500/30';
      case 'CANCELLED':
      case 'EXPIRED':
        return 'bg-rose-500/10 text-rose-400 border border-rose-500/30';
      default:
        return 'bg-slate-700/50 text-slate-300';
    }
  }
}
