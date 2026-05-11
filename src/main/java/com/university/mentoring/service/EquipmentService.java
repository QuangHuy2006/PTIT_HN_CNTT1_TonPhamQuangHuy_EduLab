package com.university.mentoring.service;


import com.university.mentoring.dto.BorrowingResponse;
import com.university.mentoring.dto.EquipmentResponse;
import com.university.mentoring.entity.BorrowingDetail;
import com.university.mentoring.entity.BorrowingRecord;
import com.university.mentoring.entity.Equipment;
import com.university.mentoring.enums.BorrowingStatus;
import com.university.mentoring.exception.BusinessException;
import com.university.mentoring.exception.InsufficientStockException;
import com.university.mentoring.exception.ResourceNotFoundException;
import com.university.mentoring.repository.BorrowingRecordRepository;
import com.university.mentoring.repository.EquipmentRepository;
import com.university.mentoring.repository.MentoringSessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;

@Service
@RequiredArgsConstructor
public class EquipmentService {

    private final EquipmentRepository equipmentRepository;
    private final BorrowingRecordRepository borrowingRecordRepository;
    private final MentoringSessionRepository mentoringSessionRepository;

    public List<EquipmentResponse> getAllEquipments() {
        return equipmentRepository.findAll().stream()
                .map(this::mapToResponse)
                .toList();
    }

    public Page<EquipmentResponse> getPaginatedEquipments(Pageable pageable) {
        return equipmentRepository.findAll(pageable).map(this::mapToResponse);
    }

    public EquipmentResponse getEquipmentById(Long id) {
        Equipment eq = equipmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Equipment not found: " + id));
        return mapToResponse(eq);
    }

    @Transactional
    public EquipmentResponse createEquipment(Equipment equipment) {
        Equipment saved = equipmentRepository.save(equipment);
        return mapToResponse(saved);
    }

    @Transactional
    public EquipmentResponse updateEquipment(Long id, Equipment request) {
        Equipment eq = equipmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Equipment not found: " + id));
        eq.setName(request.getName());
        eq.setDescription(request.getDescription());
        eq.setLocation(request.getLocation());
        eq.setTotalQuantity(request.getTotalQuantity());
        eq.setAvailableQuantity(request.getAvailableQuantity());
        return mapToResponse(equipmentRepository.save(eq));
    }

    @Transactional
    public void deleteEquipment(Long id) {
        if (!equipmentRepository.existsById(id)) {
            throw new ResourceNotFoundException("Equipment not found: " + id);
        }
        equipmentRepository.deleteById(id);
    }



    // ========== CORE-08: Xác nhận mượn thiết bị ==========

    /**
     * Logic:
     * 1. Kiểm tra tồn kho (available_quantity)
     * 2. Trừ lùi available_quantity
     */
    @Transactional
    public void confirmBorrowing(Long borrowId) {
        BorrowingRecord record = borrowingRecordRepository.findById(borrowId)
                .orElseThrow(() -> new ResourceNotFoundException("Borrowing record not found: " + borrowId));

        // Bước 1: Khóa dòng dữ liệu (Pessimistic Lock) và Kiểm tra tồn kho
        for (BorrowingDetail detail : record.getBorrowingDetails()) {
            Equipment equipment = equipmentRepository.findByIdForUpdate(detail.getEquipment().getEquipmentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Equipment not found: " + detail.getEquipment().getEquipmentId()));

            if (equipment.getAvailableQuantity() < detail.getQuantity()) {
                throw new InsufficientStockException(
                        "Insufficient stock for equipment '" + equipment.getName()
                        + "'. Available: " + equipment.getAvailableQuantity()
                        + ", Requested: " + detail.getQuantity()
                );
            }
            
            // Bước 2: Trừ lùi
            equipment.setAvailableQuantity(equipment.getAvailableQuantity() - detail.getQuantity());
            equipmentRepository.save(equipment);
        }

        record.setStatus(BorrowingStatus.BORROWED);
        borrowingRecordRepository.save(record);
    }

    @Transactional
    public void returnEquipment(Long borrowId) {
        BorrowingRecord record = borrowingRecordRepository.findById(borrowId)
                .orElseThrow(() -> new ResourceNotFoundException("Borrowing record not found: " + borrowId));

        if (record.getStatus() != BorrowingStatus.BORROWED && record.getStatus() != BorrowingStatus.LATE) {
            throw new BusinessException("Only BORROWED or LATE records can be returned. Current: " + record.getStatus());
        }

        for (BorrowingDetail detail : record.getBorrowingDetails()) {
            Equipment equipment = detail.getEquipment();
            equipment.setAvailableQuantity(equipment.getAvailableQuantity() + detail.getQuantity());
            equipmentRepository.save(equipment);
        }

        record.setStatus(BorrowingStatus.RETURNED);
        record.setReturnedDate(java.time.LocalDateTime.now());
        borrowingRecordRepository.save(record);
    }

    public List<BorrowingResponse> getPendingBorrowings() {
        return borrowingRecordRepository.findByStatus(BorrowingStatus.PENDING).stream()
                .map(this::mapToBorrowingResponse)
                .toList();
    }

    public List<BorrowingResponse> getActiveBorrowings() {
        return borrowingRecordRepository.findByStatusIn(List.of(BorrowingStatus.BORROWED, BorrowingStatus.LATE)).stream()
                .map(this::mapToBorrowingResponse)
                .toList();
    }

    public Page<BorrowingResponse> getPaginatedPendingBorrowings(Pageable pageable) {
        return borrowingRecordRepository.findByStatus(BorrowingStatus.PENDING, pageable)
                .map(this::mapToBorrowingResponse);
    }

    public Page<BorrowingResponse> getPaginatedActiveBorrowings(Pageable pageable) {
        return borrowingRecordRepository.findByStatusIn(List.of(BorrowingStatus.BORROWED, BorrowingStatus.LATE), pageable)
                .map(this::mapToBorrowingResponse);
    }

    public Page<BorrowingResponse> getPaginatedBorrowingHistory(Pageable pageable) {
        return borrowingRecordRepository.findAll(pageable)
                .map(this::mapToBorrowingResponse);
    }

    private BorrowingResponse mapToBorrowingResponse(BorrowingRecord record) {
        List<BorrowingResponse.BorrowingDetailResponse> details = record.getBorrowingDetails().stream()
                .map(d -> BorrowingResponse.BorrowingDetailResponse.builder()
                        .detailId(d.getDetailId())
                        .equipmentId(d.getEquipment().getEquipmentId())
                        .equipmentName(d.getEquipment().getName())
                        .quantity(d.getQuantity())
                        .returnedQuantity(d.getReturnedQuantity())
                        .build())
                .toList();

        return BorrowingResponse.builder()
                .borrowId(record.getBorrowId())
                .sessionId(record.getSession().getSessionId())
                .studentName(record.getSession().getStudent().getUsername())
                .borrowDate(record.getBorrowDate())
                .returnedDate(record.getReturnedDate())
                .status(record.getStatus())
                .issuedByName(record.getIssuedBy() != null ? record.getIssuedBy().getUsername() : null)
                .details(details)
                .build();
    }

    private EquipmentResponse mapToResponse(Equipment eq) {
        return EquipmentResponse.builder()
                .equipmentId(eq.getEquipmentId())
                .name(eq.getName())
                .description(eq.getDescription())
                .location(eq.getLocation())
                .totalQuantity(eq.getTotalQuantity())
                .availableQuantity(eq.getAvailableQuantity())
                .createdAt(eq.getCreatedAt())
                .updatedAt(eq.getUpdatedAt())
                .build();
    }
}
