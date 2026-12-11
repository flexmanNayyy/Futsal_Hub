package com.futsalhub.repository;

import com.futsalhub.entity.Booking;
import com.futsalhub.entity.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import com.futsalhub.entity.BookingType;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByStatus(BookingStatus status);

    List<Booking> findByHostTeamIdOrOpponentTeamId(Long hostTeamId, Long opponentTeamId);

    List<Booking> findByFieldIdAndStatus(Long fieldId, BookingStatus status);

    boolean existsByFieldId(Long fieldId);

    // Any CONFIRMED or still-open PENDING booking on the same field that overlaps the requested slot.
    @Query("""
            SELECT b FROM Booking b
            WHERE b.field.id = :fieldId
              AND b.status <> com.futsalhub.entity.BookingStatus.CANCELLED
              AND b.startTime < :endTime
              AND b.endTime > :startTime
            """)
    List<Booking> findOverlapping(@Param("fieldId") Long fieldId,
                                   @Param("startTime") LocalDateTime startTime,
                                   @Param("endTime") LocalDateTime endTime
                                  
                                  );
                                  @Query("""
        SELECT b FROM Booking b
        WHERE (:fieldId IS NULL OR b.field.id = :fieldId)
          AND (:status IS NULL OR b.status = :status)
          AND (:type IS NULL OR b.type = :type)
          AND (:dayStart IS NULL OR b.startTime >= :dayStart)
          AND (:dayEnd IS NULL OR b.startTime < :dayEnd)
        ORDER BY b.startTime ASC
        """)
List<Booking> search(@Param("fieldId") Long fieldId,
                      @Param("status") BookingStatus status,
                      @Param("type") BookingType type,
                      @Param("dayStart") LocalDateTime dayStart,
                      @Param("dayEnd") LocalDateTime dayEnd);
}
