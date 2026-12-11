package com.futsalhub.dto;

import com.futsalhub.entity.BookingStatus;
import com.futsalhub.entity.BookingType;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import java.util.List;

import java.time.LocalDateTime;

public class BookingDtos {

    public record CreateBookingRequest(
            @NotNull Long fieldId,
            @NotNull @Future LocalDateTime startTime,
            @NotNull @Future LocalDateTime endTime,
            @NotNull BookingType type
            // opponentTeamId is only required when type == PRIVATE
    ) {}

    public record PrivateBookingRequest(
            @NotNull Long fieldId,
            @NotNull @Future LocalDateTime startTime,
            @NotNull @Future LocalDateTime endTime,
            @NotNull Long opponentTeamId
    ) {}

    public record BookingResponse(
            Long id,
            Long fieldId,
            String fieldName,
            Long hostTeamId,
            String hostTeamName,
            Long opponentTeamId,
            String opponentTeamName,
            LocalDateTime startTime,
            LocalDateTime endTime,
            BookingType type,
            BookingStatus status,
            int pendingRequestCount
    ) {}

    public record BookingSearchResult(List<BookingResponse> results, int count) {}
}
