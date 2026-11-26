package com.eventsphere.service;

import com.eventsphere.domain.BookingStatus;
import com.eventsphere.domain.Ticket;
import com.eventsphere.dto.Dtos.CheckInResponse;
import com.eventsphere.repo.TicketRepository;
import com.eventsphere.security.AuthUser;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import java.io.ByteArrayOutputStream;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TicketService {
    private final TicketRepository tickets;
    public TicketService(TicketRepository tickets) { this.tickets = tickets; }

    @Transactional(readOnly = true)
    public byte[] qrPng(AuthUser au, String code) {
        Ticket t = tickets.findByCode(code).orElseThrow(TicketService::notFound);
        if (!t.getBooking().getUser().getId().equals(au.id())) throw notFound();
        try {
            BitMatrix m = new QRCodeWriter().encode(t.getCode(), BarcodeFormat.QR_CODE, 320, 320);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(m, "PNG", out);
            return out.toByteArray();
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Couldn't generate the QR code.");
        }
    }

    /** Locks the ticket row so two door scanners can't both admit the same code. */
    @Transactional
    public CheckInResponse checkIn(AuthUser au, String code) {
        Ticket t = tickets.findByCodeForUpdate(code.trim().toUpperCase()).orElseThrow(TicketService::notFound);
        var event = t.getBooking().getEvent();
        if (!au.isAdmin() && !event.getOrganizer().getId().equals(au.id()))
            throw new ApiException(HttpStatus.FORBIDDEN, "This ticket is for another organizer's event.");
        if (t.getBooking().getStatus() != BookingStatus.CONFIRMED)
            throw new ApiException(HttpStatus.CONFLICT, "This ticket was cancelled.");
        if (t.getCheckedInAt() != null)
            throw new ApiException(HttpStatus.CONFLICT, "Already used at " + t.getCheckedInAt() + ".");
        t.setCheckedInAt(Instant.now());
        return new CheckInResponse(event.getTitle(), t.getBooking().getTier().getName(),
                t.getBooking().getUser().getName(), t.getCheckedInAt());
    }

    private static ApiException notFound() { return new ApiException(HttpStatus.NOT_FOUND, "Ticket not found."); }
}
