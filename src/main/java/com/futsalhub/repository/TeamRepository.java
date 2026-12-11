package com.futsalhub.repository;

import com.futsalhub.entity.Team;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TeamRepository extends JpaRepository<Team, Long> {
    Optional<Team> findByEmail(String email);
    boolean existsByEmail(String email);
    boolean existsByName(String name);
}
