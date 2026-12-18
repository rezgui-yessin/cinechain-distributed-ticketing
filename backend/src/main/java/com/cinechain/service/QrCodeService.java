package com.cinechain.service;

import com.cinechain.entity.Booking;
import com.cinechain.entity.Screening;
import com.cinechain.entity.Ticket;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class QrCodeService {

    private final ObjectMapper objectMapper;

    public String generateQrCode(String data) {
        try {
            QRCodeWriter qrCodeWriter = new QRCodeWriter();
            BitMatrix bitMatrix = qrCodeWriter.encode(data, BarcodeFormat.QR_CODE, 300, 300);

            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(bitMatrix, "PNG", outputStream);
            byte[] pngData = outputStream.toByteArray();

            return "data:image/png;base64," + Base64.getEncoder().encodeToString(pngData);
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate QR Code", e);
        }
    }

    public String attachTicketQr(Ticket ticket, Map<String, Object> extraFields) {
        try {
            Booking booking = ticket.getBooking();
            Screening screening = booking.getScreening();

            Map<String, Object> qrMap = new HashMap<>();
            qrMap.put("ticketId", ticket.getId());
            qrMap.put("bookingRef", booking.getBookingReference());
            qrMap.put("movie", screening.getMovie().getTitle());
            qrMap.put("screening", screening.getStartTime().toString());
            qrMap.put("seat", ticket.getSeat().getRowLabel() + ticket.getSeat().getSeatNumber());
            qrMap.put("holder", ticket.getHolderName());
            if (extraFields != null) {
                qrMap.putAll(extraFields);
            }

            String qrData = objectMapper.writeValueAsString(qrMap);
            String qrCodeBase64 = generateQrCode(qrData);
            ticket.setQrCodeData(qrData);
            ticket.setQrCode(qrCodeBase64);
            return qrData;
        } catch (Exception e) {
            throw new RuntimeException("Failed to build ticket QR payload", e);
        }
    }
}
