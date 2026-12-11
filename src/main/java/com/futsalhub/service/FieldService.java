package com.futsalhub.service;

import com.futsalhub.dto.FieldDtos.FieldCreateRequest;
import com.futsalhub.dto.FieldDtos.FieldResponse;
import com.futsalhub.dto.FieldDtos.FieldUpdateRequest;
import com.futsalhub.entity.Field;
import com.futsalhub.exception.ResourceNotFoundException;
import com.futsalhub.repository.FieldRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com.futsalhub.exception.BadRequestException;
import com.futsalhub.repository.BookingRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FieldService {

  private final FieldRepository fieldRepository;
private final BookingRepository bookingRepository;
private final TeamService teamService;

    public List<FieldResponse> getAll() {
        return fieldRepository.findAll().stream().map(this::toResponse).toList();
    }

    public Field getByIdOrThrow(Long id) {
        return fieldRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Field not found: " + id));
    }

    /** Admin-only: add a new field to the hub. */
    public FieldResponse create(Long requestingTeamId, FieldCreateRequest req) {
        teamService.requireAdmin(requestingTeamId);
        Field field = Field.builder()
                .name(req.name())
                .location(req.location())
                .pricePerHour(req.pricePerHour())
                .build();
        return toResponse(fieldRepository.save(field));
    }

    /** Admin-only: edit an existing field's details. */
    public FieldResponse update(Long requestingTeamId, Long fieldId, FieldUpdateRequest req) {
        teamService.requireAdmin(requestingTeamId);
        Field field = getByIdOrThrow(fieldId);
        field.setName(req.name());
        field.setLocation(req.location());
        field.setPricePerHour(req.pricePerHour());
        return toResponse(fieldRepository.save(field));
    }

    /** Admin-only: remove a field from the hub. */
    public void delete(Long requestingTeamId, Long fieldId) {
    teamService.requireAdmin(requestingTeamId);
    Field field = getByIdOrThrow(fieldId);
    if (bookingRepository.existsByFieldId(fieldId)) {
        throw new BadRequestException(
                "Can't delete \"" + field.getName() + "\" — it has existing bookings. " +
                "Cancel or reassign those bookings first.");
    }
    fieldRepository.delete(field);
}

    private FieldResponse toResponse(Field f) {
        return new FieldResponse(f.getId(), f.getName(), f.getLocation(), f.getPricePerHour());
    }
}
