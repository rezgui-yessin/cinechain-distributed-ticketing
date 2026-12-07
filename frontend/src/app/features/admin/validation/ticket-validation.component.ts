import { Component, OnInit, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule, ReactiveFormsModule, FormBuilder, FormGroup, Validators } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { Subscription } from 'rxjs';
import jsQR from 'jsqr';
import { TicketService } from '../../../core/services/ticket.service';
import { WebSocketService } from '../../../core/services/websocket.service';

interface ValidationRecord {
  id: number;
  ticketId: number;
  holderName: string;
  movieTitle: string;
  screeningTime: string;
  seatInfo: string;
  validatedAt: string;
  validatedBy: string;
  status: 'SUCCESS' | 'FAILED';
  message?: string;
}

interface ValidationResult {
  success: boolean;
  message: string;
  ticket?: {
    id: number;
    holderName: string;
    movieTitle: string;
    screeningTime: string;
    seatInfo: string;
    status: string;
  };
}

@Component({
  selector: 'app-ticket-validation',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule, RouterModule],
  templateUrl: './ticket-validation.component.html',
})
export class TicketValidationComponent implements OnInit, OnDestroy {
  validationForm: FormGroup;
  validating = false;
  validationResult: ValidationResult | null = null;
  history: ValidationRecord[] = [];
  loadingHistory = false;
  decodingImage = false;
  isDragging = false;
  uploadedFileName: string | null = null;
  uploadedPreviewUrl: string | null = null;
  imageScanError: string | null = null;
  private wsSubscription?: Subscription;

  constructor(
    private fb: FormBuilder,
    private ticketService: TicketService,
    private wsService: WebSocketService
  ) {
    this.validationForm = this.fb.group({
      qrCodeData: ['', [Validators.required, Validators.minLength(10)]]
    });
  }

  ngOnInit(): void {
    this.loadHistory();
    this.listenToLiveValidations();
  }

  ngOnDestroy(): void {
    if (this.wsSubscription) {
      this.wsSubscription.unsubscribe();
    }
  }

  private listenToLiveValidations(): void {
    this.wsSubscription = this.wsService.validationEvents$.subscribe({
      next: (msg) => {
        if (!msg.payload) return;
        const ev = msg.payload;
        const newRecord: ValidationRecord = {
          id: Date.now(),
          ticketId: ev.ticketId,
          holderName: ev.holderName,
          movieTitle: ev.movieTitle,
          screeningTime: ev.screeningTime,
          seatInfo: ev.seatInfo,
          validatedAt: ev.validatedAt || new Date().toISOString(),
          validatedBy: ev.validatedBy,
          status: ev.success ? 'SUCCESS' : 'FAILED',
          message: ev.failureReason
        };
        // Prepend live validation to the list instantly
        this.history = [newRecord, ...this.history.slice(0, 19)];
      }
    });
  }

  loadHistory(): void {
    this.loadingHistory = true;
    this.ticketService.getValidationHistory().subscribe({
      next: (data: any) => {
        this.history = data || [];
        this.loadingHistory = false;
      },
      error: () => { this.loadingHistory = false; }
    });
  }

  validate(): void {
    if (this.validationForm.invalid) return;
    this.validating = true;
    this.validationResult = null;

    const qrCodeData = this.validationForm.value.qrCodeData.trim();
    this.ticketService.validateTicket(qrCodeData).subscribe({
      next: (result: any) => {
        this.validationResult = {
          success: true,
          message: 'Ticket validated successfully!',
          ticket: result
        };
        this.validating = false;
        this.validationForm.reset();
        this.loadHistory();
      },
      error: (err: any) => {
        this.validationResult = {
          success: false,
          message: err?.error?.message || 'Ticket validation failed. Invalid or already used ticket.'
        };
        this.validating = false;
      }
    });
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (file) {
      this.processQrImageFile(file);
    }
    input.value = '';
  }

  onDragOver(event: DragEvent): void {
    event.preventDefault();
    event.stopPropagation();
    this.isDragging = true;
  }

  onDragLeave(event: DragEvent): void {
    event.preventDefault();
    event.stopPropagation();
    this.isDragging = false;
  }

  onDrop(event: DragEvent): void {
    event.preventDefault();
    event.stopPropagation();
    this.isDragging = false;
    const file = event.dataTransfer?.files?.[0];
    if (file) {
      this.processQrImageFile(file);
    }
  }

  async processQrImageFile(file: File): Promise<void> {
    if (!file.type.startsWith('image/')) {
      this.imageScanError = 'Please select a valid image file (PNG, JPG, WEBP, etc.).';
      return;
    }

    this.decodingImage = true;
    this.imageScanError = null;
    this.validationResult = null;
    this.uploadedFileName = file.name;

    if (this.uploadedPreviewUrl) {
      URL.revokeObjectURL(this.uploadedPreviewUrl);
    }
    this.uploadedPreviewUrl = URL.createObjectURL(file);

    try {
      const qrText = await this.decodeQrFromImage(this.uploadedPreviewUrl);
      if (qrText) {
        this.validationForm.patchValue({ qrCodeData: qrText });
        this.validationForm.get('qrCodeData')?.markAsTouched();
        this.decodingImage = false;
        this.validate();
      } else {
        this.decodingImage = false;
        this.imageScanError = 'No readable QR code found in this image. Please try a clearer image or paste the QR code data manually.';
      }
    } catch {
      this.decodingImage = false;
      this.imageScanError = 'Failed to read the selected image file.';
    }
  }

  private decodeQrFromImage(imageUrl: string): Promise<string | null> {
    return new Promise((resolve) => {
      const img = new Image();
      img.onload = async () => {
        const trySizes = [
          { w: img.naturalWidth, h: img.naturalHeight },
          ...(Math.max(img.naturalWidth, img.naturalHeight) > 900
            ? [{
                w: Math.round(img.naturalWidth * (800 / Math.max(img.naturalWidth, img.naturalHeight))),
                h: Math.round(img.naturalHeight * (800 / Math.max(img.naturalWidth, img.naturalHeight)))
              }]
            : [])
        ];

        for (const size of trySizes) {
          const canvas = document.createElement('canvas');
          canvas.width = size.w;
          canvas.height = size.h;
          const ctx = canvas.getContext('2d');
          if (!ctx) continue;

          // White background ensures transparent PNG QR codes decode cleanly
          ctx.fillStyle = '#ffffff';
          ctx.fillRect(0, 0, canvas.width, canvas.height);
          ctx.drawImage(img, 0, 0, canvas.width, canvas.height);

          const imageData = ctx.getImageData(0, 0, canvas.width, canvas.height);
          const code = jsQR(imageData.data, imageData.width, imageData.height, {
            inversionAttempts: 'attemptBoth'
          });
          if (code?.data) {
            resolve(code.data.trim());
            return;
          }
        }

        // Fallback to native BarcodeDetector if available
        if (typeof (window as any).BarcodeDetector !== 'undefined') {
          try {
            const detector = new (window as any).BarcodeDetector({ formats: ['qr_code'] });
            const barcodes = await detector.detect(img);
            if (barcodes?.length && barcodes[0].rawValue) {
              resolve(barcodes[0].rawValue.trim());
              return;
            }
          } catch {
            // ignore
          }
        }

        resolve(null);
      };
      img.onerror = () => resolve(null);
      img.src = imageUrl;
    });
  }

  clearResult(): void {
    this.validationResult = null;
    this.imageScanError = null;
    this.uploadedFileName = null;
    if (this.uploadedPreviewUrl) {
      URL.revokeObjectURL(this.uploadedPreviewUrl);
      this.uploadedPreviewUrl = null;
    }
    this.validationForm.reset();
  }
}
