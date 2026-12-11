package com.futsalhub.repository;

import com.futsalhub.entity.ChallengeRequest;
import com.futsalhub.entity.RequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ChallengeRequestRepository extends JpaRepository<ChallengeRequest, Long> {

    List<ChallengeRequest> findByBookingId(Long bookingId);

    List<ChallengeRequest> findByBookingIdAndStatus(Long bookingId, RequestStatus status);

    List<ChallengeRequest> findByRequestingTeamId(Long teamId);

    Optional<ChallengeRequest> findByBookingIdAndRequestingTeamId(Long bookingId, Long teamId);
}
