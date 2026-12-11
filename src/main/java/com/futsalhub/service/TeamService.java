package com.futsalhub.service;

import com.futsalhub.dto.TeamDtos.*;
import com.futsalhub.entity.Team;
import com.futsalhub.exception.BadRequestException;
import com.futsalhub.exception.ResourceNotFoundException;
import com.futsalhub.exception.UnauthorizedException;
import com.futsalhub.repository.TeamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TeamService {

    private final TeamRepository teamRepository;

    public TeamResponse register(RegisterRequest req) {
        if (teamRepository.existsByEmail(req.email())) {
            throw new BadRequestException("A team is already registered with this email");
        }
        if (teamRepository.existsByName(req.name())) {
            throw new BadRequestException("Team name is already taken");
        }
        Team team = Team.builder()
                .name(req.name())
                .email(req.email())
                .password(req.password())
                .contactPhone(req.contactPhone())
                .build();
        team = teamRepository.save(team);
        return toResponse(team);
    }

    public TeamResponse login(LoginRequest req) {
        Team team = teamRepository.findByEmail(req.email())
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));
        if (!team.getPassword().equals(req.password())) {
            throw new UnauthorizedException("Invalid email or password");
        }
        return toResponse(team);
    }

    public Team getByIdOrThrow(Long teamId) {
        return teamRepository.findById(teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Team not found: " + teamId));
    }

    /** Throws if the given team isn't an admin. Use at the top of any admin-only service method. */
    public Team requireAdmin(Long teamId) {
        Team team = getByIdOrThrow(teamId);
        if (!team.isAdmin()) {
            throw new UnauthorizedException("Admin access required");
        }
        return team;
    }

    public TeamResponse toResponse(Team team) {
        return new TeamResponse(team.getId(), team.getName(), team.getEmail(), team.getContactPhone(), team.isAdmin());
    }
}
