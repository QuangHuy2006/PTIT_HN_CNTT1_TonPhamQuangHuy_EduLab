package com.university.mentoring.controller;


import com.university.mentoring.dto.EquipmentResponse;
import com.university.mentoring.entity.Equipment;
import com.university.mentoring.service.EquipmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/equipments")
@RequiredArgsConstructor
public class EquipmentController {

    private final EquipmentService equipmentService;

    /**
     * CORE-04: Xem danh sách thiết bị.
     * GET /api/equipments
     */
    @GetMapping
    public ResponseEntity<?> getAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("equipmentId").descending());
        return ResponseEntity.ok(equipmentService.getPaginatedEquipments(pageable));
    }

    /**
     * CORE-04: Xem chi tiết thiết bị.
     * GET /api/equipments/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<EquipmentResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(equipmentService.getEquipmentById(id));
    }

    /**
     * CORE-04: Thêm thiết bị mới (Admin only).
     * POST /api/equipments
     */
    @PostMapping
    public ResponseEntity<EquipmentResponse> create(@Valid @RequestBody Equipment equipment) {
        EquipmentResponse response = equipmentService.createEquipment(equipment);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * CORE-04: Sửa thiết bị (Admin only).
     * PUT /api/equipments/{id}
     */
    @PutMapping("/{id}")
    public ResponseEntity<EquipmentResponse> update(@PathVariable Long id, @Valid @RequestBody Equipment equipment) {
        return ResponseEntity.ok(equipmentService.updateEquipment(id, equipment));
    }

    /**
     * CORE-04: Xóa thiết bị (Admin only).
     * DELETE /api/equipments/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        equipmentService.deleteEquipment(id);
        return ResponseEntity.noContent().build();
    }

}
