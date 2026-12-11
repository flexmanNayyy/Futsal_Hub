package com.futsalhub.dto;

import com.futsalhub.entity.RequestStatus;

import java.time.LocalDateTime;

public class ChallengeRequestDtos {

    public record ChallengeRequestResponse(
            Long id,
            Long bookingId,
            Long requestingTeamId,
            String requestingTeamName,
            RequestStatus status,
            LocalDateTime createdAt
    ) {}
}
