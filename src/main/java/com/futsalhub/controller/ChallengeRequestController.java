package com.futsalhub.controller;

import com.futsalhub.dto.BookingDtos.BookingResponse;
import com.futsalhub.dto.ChallengeRequestDtos.ChallengeRequestResponse;
import com.futsalhub.service.BookingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookings/{bookingId}/requests")
@RequiredArgsConstructor
public class ChallengeRequestController {

    private final BookingService bookingService;

    @GetMapping
    public List<ChallengeRequestResponse> list(@PathVariable Long bookingId) {
        return bookingService.getRequestsForBooking(bookingId);
    }

    @PostMapping
    public ResponseEntity<ChallengeRequestResponse> send(@PathVariable Long bookingId,
                                                           @RequestHeader("X-Team-Id") Long requestingTeamId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(bookingService.sendChallengeRequest(bookingId, requestingTeamId));
    }

    @PutMapping("/{requestId}/accept")
    public BookingResponse accept(@PathVariable Long bookingId,
                                   @PathVariable Long requestId,
                                   @RequestHeader("X-Team-Id") Long hostTeamId) {
        return bookingService.acceptChallengeRequest(bookingId, requestId, hostTeamId);
    }

    @PutMapping("/{requestId}/decline")
    public ResponseEntity<Void> decline(@PathVariable Long bookingId,
                                         @PathVariable Long requestId,
                                         @RequestHeader("X-Team-Id") Long hostTeamId) {
        bookingService.declineChallengeRequest(bookingId, requestId, hostTeamId);
        return ResponseEntity.noContent().build();
    }
}
