package com.futsalhub.service;

import com.futsalhub.dto.BookingDtos.*;
import com.futsalhub.entity.*;
import com.futsalhub.exception.BadRequestException;
import com.futsalhub.exception.ResourceNotFoundException;
import com.futsalhub.repository.BookingRepository;
import com.futsalhub.repository.ChallengeRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookingRepository;
    private final ChallengeRequestRepository challengeRequestRepository;
    private final FieldService fieldService;
    private final TeamService teamService;

    /** Creates either a PRIVATE booking (confirmed immediately) or an OPEN_CHALLENGE (pending an opponent). */
    @Transactional
    public BookingResponse createBooking(Long hostTeamId, CreateBookingRequest req) {
        if (req.type() == BookingType.PRIVATE) {
            throw new BadRequestException("Use POST /api/bookings/private for a private booking (it needs an opponentTeamId)");
        }
        if (!req.endTime().isAfter(req.startTime())) {
            throw new BadRequestException("endTime must be after startTime");
        }
        Field field = fieldService.getByIdOrThrow(req.fieldId());
        Team host = teamService.getByIdOrThrow(hostTeamId);

        assertSlotFree(field.getId(), req.startTime(), req.endTime());

        Booking booking = Booking.builder()
                .field(field)
                .hostTeam(host)
                .startTime(req.startTime())
                .endTime(req.endTime())
                .type(req.type())
                .build(); // status defaults to PENDING, @PrePersist flips to CONFIRMED for PRIVATE

        booking = bookingRepository.save(booking);
        return toResponse(booking);
    }

    /** Convenience path for a private booking where the opponent is already known. */
    @Transactional
    public BookingResponse createPrivateBooking(Long hostTeamId, PrivateBookingRequest req) {
        if (!req.endTime().isAfter(req.startTime())) {
            throw new BadRequestException("endTime must be after startTime");
        }
        if (req.opponentTeamId().equals(hostTeamId)) {
            throw new BadRequestException("A team cannot book a match against itself");
        }
        Field field = fieldService.getByIdOrThrow(req.fieldId());
        Team host = teamService.getByIdOrThrow(hostTeamId);
        Team opponent = teamService.getByIdOrThrow(req.opponentTeamId());

        assertSlotFree(field.getId(), req.startTime(), req.endTime());

        Booking booking = Booking.builder()
                .field(field)
                .hostTeam(host)
                .opponentTeam(opponent)
                .startTime(req.startTime())
                .endTime(req.endTime())
                .type(BookingType.PRIVATE)
                .build();

        booking = bookingRepository.save(booking);
        return toResponse(booking);
    }

    public List<BookingResponse> getOpenChallenges() {
        return bookingRepository.findByStatus(BookingStatus.PENDING).stream()
                .filter(b -> b.getType() == BookingType.OPEN_CHALLENGE)
                .map(this::toResponse)
                .toList();
    }


    public List<BookingResponse> getTeamBookings(Long teamId) {
        return bookingRepository.findByHostTeamIdOrOpponentTeamId(teamId, teamId).stream()
                .map(this::toResponse)
                .toList();
    }

 public BookingSearchResult search(Long fieldId, BookingStatus status, BookingType type, LocalDate date) {
    LocalDateTime dayStart = (date != null) ? date.atStartOfDay() : null;
    LocalDateTime dayEnd = (date != null) ? date.plusDays(1).atStartOfDay() : null;

    List<BookingResponse> results = bookingRepository
            .search(fieldId, status, type, dayStart, dayEnd)
            .stream()
            .map(this::toResponse)
            .toList();

    return new BookingSearchResult(results, results.size());
}

    public BookingResponse getByIdOrThrow(Long id) {
        return toResponse(findEntity(id));
    }

    @Transactional
    public void cancelBooking(Long bookingId, Long requestingTeamId) {
        Booking booking = findEntity(bookingId);
        if (!booking.getHostTeam().getId().equals(requestingTeamId)) {
            throw new BadRequestException("Only the host team can cancel this booking");
        }
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BadRequestException("Booking is already cancelled");
        }
        booking.setStatus(BookingStatus.CANCELLED);
        // Any outstanding requests on a cancelled challenge become moot.
        challengeRequestRepository.findByBookingIdAndStatus(bookingId, RequestStatus.PENDING)
                .forEach(r -> r.setStatus(RequestStatus.DECLINED));
        bookingRepository.save(booking);
    }

    // ---- Challenge request lifecycle ----

    @Transactional
    public com.futsalhub.dto.ChallengeRequestDtos.ChallengeRequestResponse sendChallengeRequest(Long bookingId, Long requestingTeamId) {
        Booking booking = findEntity(bookingId);

        if (booking.getType() != BookingType.OPEN_CHALLENGE) {
            throw new BadRequestException("This booking is not an open challenge");
        }
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new BadRequestException("This challenge is no longer open (status: " + booking.getStatus() + ")");
        }
        if (booking.getHostTeam().getId().equals(requestingTeamId)) {
            throw new BadRequestException("You cannot challenge your own booking");
        }
        challengeRequestRepository.findByBookingIdAndRequestingTeamId(bookingId, requestingTeamId)
                .ifPresent(r -> {
                    throw new BadRequestException("You have already requested this match");
                });

        Team requester = teamService.getByIdOrThrow(requestingTeamId);
        ChallengeRequest request = ChallengeRequest.builder()
                .booking(booking)
                .requestingTeam(requester)
                .build();
        request = challengeRequestRepository.save(request);
        return toResponse(request);
    }

    /**
     * The core invariant of the whole system: accepting one request confirms the match
     * and atomically declines every other pending request on the same booking.
     * @Version on Booking guards against two concurrent accepts double-confirming the field.
     */
    @Transactional
    public BookingResponse acceptChallengeRequest(Long bookingId, Long requestId, Long hostTeamId) {
        Booking booking = findEntity(bookingId);

        if (!booking.getHostTeam().getId().equals(hostTeamId)) {
            throw new BadRequestException("Only the host team can accept a challenge request");
        }
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new BadRequestException("This challenge is no longer pending");
        }

        ChallengeRequest accepted = challengeRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Challenge request not found: " + requestId));

        if (!accepted.getBooking().getId().equals(bookingId)) {
            throw new BadRequestException("Request does not belong to this booking");
        }
        if (accepted.getStatus() != RequestStatus.PENDING) {
            throw new BadRequestException("This request has already been " + accepted.getStatus());
        }

        try {
            accepted.setStatus(RequestStatus.ACCEPTED);
            challengeRequestRepository.save(accepted);

            booking.setOpponentTeam(accepted.getRequestingTeam());
            booking.setStatus(BookingStatus.CONFIRMED);
            bookingRepository.saveAndFlush(booking); // flush now so a concurrent accept collides on @Version here

            // Auto-decline every other still-pending request on this booking.
            List<ChallengeRequest> others = challengeRequestRepository.findByBookingIdAndStatus(bookingId, RequestStatus.PENDING);
            for (ChallengeRequest r : others) {
                r.setStatus(RequestStatus.DECLINED);
            }
            challengeRequestRepository.saveAll(others);
        } catch (ObjectOptimisticLockingFailureException e) {
            throw new BadRequestException("This challenge was just confirmed by another request — please refresh");
        }

        return toResponse(booking);
    }

    @Transactional
    public void declineChallengeRequest(Long bookingId, Long requestId, Long hostTeamId) {
        Booking booking = findEntity(bookingId);
        if (!booking.getHostTeam().getId().equals(hostTeamId)) {
            throw new BadRequestException("Only the host team can decline a challenge request");
        }
        ChallengeRequest request = challengeRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Challenge request not found: " + requestId));
        if (request.getStatus() != RequestStatus.PENDING) {
            throw new BadRequestException("This request has already been " + request.getStatus());
        }
        request.setStatus(RequestStatus.DECLINED);
        challengeRequestRepository.save(request);
    }

    public List<com.futsalhub.dto.ChallengeRequestDtos.ChallengeRequestResponse> getRequestsForBooking(Long bookingId) {
        findEntity(bookingId); // 404 if missing
        return challengeRequestRepository.findByBookingId(bookingId).stream().map(this::toResponse).toList();
    }

    // ---- helpers ----

    private void assertSlotFree(Long fieldId, java.time.LocalDateTime start, java.time.LocalDateTime end) {
        List<Booking> overlaps = bookingRepository.findOverlapping(fieldId, start, end);
        if (!overlaps.isEmpty()) {
            throw new BadRequestException("This field is already booked or challenged for an overlapping time slot");
        }
    }

    private Booking findEntity(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + id));
    }

    private BookingResponse toResponse(Booking b) {
        int pendingCount = (b.getType() == BookingType.OPEN_CHALLENGE)
                ? challengeRequestRepository.findByBookingIdAndStatus(b.getId(), RequestStatus.PENDING).size()
                : 0;
        return new BookingResponse(
                b.getId(),
                b.getField().getId(),
                b.getField().getName(),
                b.getHostTeam().getId(),
                b.getHostTeam().getName(),
                b.getOpponentTeam() != null ? b.getOpponentTeam().getId() : null,
                b.getOpponentTeam() != null ? b.getOpponentTeam().getName() : null,
                b.getStartTime(),
                b.getEndTime(),
                b.getType(),
                b.getStatus(),
                pendingCount
        );
    }

    private com.futsalhub.dto.ChallengeRequestDtos.ChallengeRequestResponse toResponse(ChallengeRequest r) {
        return new com.futsalhub.dto.ChallengeRequestDtos.ChallengeRequestResponse(
                r.getId(),
                r.getBooking().getId(),
                r.getRequestingTeam().getId(),
                r.getRequestingTeam().getName(),
                r.getStatus(),
                r.getCreatedAt()
        );
    }
}
