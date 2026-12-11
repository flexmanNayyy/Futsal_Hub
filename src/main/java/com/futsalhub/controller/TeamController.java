package com.futsalhub.controller;

import com.futsalhub.dto.TeamDtos.*;
import com.futsalhub.service.TeamService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/teams")
@RequiredArgsConstructor
public class TeamController {

    private final TeamService teamService;

    @PostMapping("/register")
    public ResponseEntity<TeamResponse> register(@Valid @RequestBody RegisterRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(teamService.register(req));
    }

    @PostMapping("/login")
    public ResponseEntity<TeamResponse> login(@Valid @RequestBody LoginRequest req) {
        return ResponseEntity.ok(teamService.login(req));
        // NOTE: this is a simplified auth flow suitable for coursework — it returns the
        // team's id, and the frontend sends that id back as the X-Team-Id header on
        // subsequent requests (see static/js/app.js). For a production system, replace
        // this with Spring Security + JWT or session-based auth.
    }
}
