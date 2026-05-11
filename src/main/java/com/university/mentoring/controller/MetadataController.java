package com.university.mentoring.controller;

import com.university.mentoring.repository.DepartmentRepository;
import com.university.mentoring.repository.LecturerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/metadata")
@RequiredArgsConstructor
public class MetadataController {

    private final DepartmentRepository departmentRepository;
    private final LecturerRepository lecturerRepository;

    @GetMapping("/departments")
    public ResponseEntity<?> getDepartments() {
        return ResponseEntity.ok(departmentRepository.findAll().stream()
                .map(d -> new Object() {
                    public final Long deptId = d.getDeptId();
                    public final String deptName = d.getDeptName();
                    public final String specializations = d.getSpecializations();
                })
                .collect(Collectors.toList()));
    }

    @GetMapping("/departments/{deptId}/lecturers")
    public ResponseEntity<?> getLecturersByDepartment(@PathVariable Long deptId) {
        return ResponseEntity.ok(lecturerRepository.findByDepartment_DeptId(deptId).stream()
                .map(l -> new Object() {
                    public final Long lecturerId = l.getLecturerId();
                    public final String name = l.getUser().getUsername();
                    public final String specialization = l.getSpecialization();
                })
                .collect(Collectors.toList()));
    }
}
