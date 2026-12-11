package com.futsalhub.controller;

import com.futsalhub.dto.BookingDtos.*;
import com.futsalhub.service.BookingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.futsalhub.entity.BookingStatus;
import com.futsalhub.entity.BookingType;
import java.time.LocalDate;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    /** Create a booking. type=PRIVATE requires opponent to be set via /private instead, OR pass type=OPEN_CHALLENGE here. */
    @PostMapping
    public ResponseEntity<BookingResponse> create(@RequestHeader("X-Team-Id") Long hostTeamId,
                                                    @Valid @RequestBody CreateBookingRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bookingService.createBooking(hostTeamId, req));
    }

    /** Convenience endpoint when the opponent is already known up front. */
    @PostMapping("/private")
    public ResponseEntity<BookingResponse> createPrivate(@RequestHeader("X-Team-Id") Long hostTeamId,
                                                           @Valid @RequestBody PrivateBookingRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bookingService.createPrivateBooking(hostTeamId, req));
    }

    @GetMapping("/open-challenges")
    public List<BookingResponse> openChallenges() {
        return bookingService.getOpenChallenges();
    }

    @GetMapping("/search")
public BookingSearchResult search(@RequestParam(required = false) Long fieldId,
                                   @RequestParam(required = false) BookingStatus status,
                                   @RequestParam(required = false) BookingType type,
                                   @RequestParam(required = false) LocalDate date) {
    return bookingService.search(fieldId, status, type, date);
}

    @GetMapping("/mine")
    public List<BookingResponse> myBookings(@RequestHeader("X-Team-Id") Long teamId) {
        return bookingService.getTeamBookings(teamId);
    }

    @GetMapping("/{id}")
    public BookingResponse getOne(@PathVariable Long id) {
        return bookingService.getByIdOrThrow(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancel(@PathVariable Long id, @RequestHeader("X-Team-Id") Long teamId) {
        bookingService.cancelBooking(id, teamId);
        return ResponseEntity.noContent().build();
    }
}
