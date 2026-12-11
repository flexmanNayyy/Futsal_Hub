package com.futsalhub.controller;

import com.futsalhub.dto.FieldDtos.FieldCreateRequest;
import com.futsalhub.dto.FieldDtos.FieldResponse;
import com.futsalhub.dto.FieldDtos.FieldUpdateRequest;
import com.futsalhub.service.FieldService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/fields")
@RequiredArgsConstructor
public class FieldController {

    private final FieldService fieldService;

    @GetMapping
    public List<FieldResponse> getAll() {
        return fieldService.getAll();
    }

    /** Admin-only. Caller's team must have isAdmin=true or this returns 401. */
    @PostMapping
    public ResponseEntity<FieldResponse> create(@RequestHeader("X-Team-Id") Long teamId,
                                                 @Valid @RequestBody FieldCreateRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(fieldService.create(teamId, req));
    }

    /** Admin-only. Caller's team must have isAdmin=true or this returns 401. */
    @PutMapping("/{id}")
    public FieldResponse update(@RequestHeader("X-Team-Id") Long teamId,
                                 @PathVariable Long id,
                                 @Valid @RequestBody FieldUpdateRequest req) {
        return fieldService.update(teamId, id, req);
    }

    /** Admin-only. Caller's team must have isAdmin=true or this returns 401. */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@RequestHeader("X-Team-Id") Long teamId, @PathVariable Long id) {
        fieldService.delete(teamId, id);
        return ResponseEntity.noContent().build();
    }
}
