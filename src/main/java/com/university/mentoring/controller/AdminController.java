package com.university.mentoring.controller;

import com.university.mentoring.dto.BorrowingResponse;
import com.university.mentoring.dto.BorrowingConfirmRequest;
import com.university.mentoring.repository.DepartmentRepository;
import com.university.mentoring.repository.LecturerRepository;
import com.university.mentoring.service.EquipmentService;
import com.university.mentoring.entity.User;
import com.university.mentoring.entity.UserProfile;
import com.university.mentoring.enums.Role;
import com.university.mentoring.service.AuthService;
import com.university.mentoring.service.UserProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final EquipmentService equipmentService;
    private final DepartmentRepository departmentRepository;
    private final LecturerRepository lecturerRepository;
    private final com.university.mentoring.repository.UserRepository userRepository;
    private final com.university.mentoring.repository.UserProfileRepository userProfileRepository;
    private final PasswordEncoder passwordEncoder;

    @PostMapping("/borrowings/confirm")
    public ResponseEntity<Map<String, String>> confirmBorrowing(@Valid @RequestBody BorrowingConfirmRequest request) {
        equipmentService.confirmBorrowing(request.getRecordId());
        return ResponseEntity.ok(Map.of("message", "Borrowing confirmed successfully"));
    }

    @GetMapping("/borrowings/pending")
    public ResponseEntity<?> getPendingBorrowings(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("borrowId").descending());
        return ResponseEntity.ok(equipmentService.getPaginatedPendingBorrowings(pageable));
    }

    @GetMapping("/borrowings/active")
    public ResponseEntity<?> getActiveBorrowings(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("borrowId").descending());
        return ResponseEntity.ok(equipmentService.getPaginatedActiveBorrowings(pageable));
    }

    @GetMapping("/borrowings/history")
    public ResponseEntity<?> getBorrowingHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("borrowId").descending());
        return ResponseEntity.ok(equipmentService.getPaginatedBorrowingHistory(pageable));
    }

    @PostMapping("/borrowings/{id}/return")
    public ResponseEntity<Map<String, String>> returnEquipment(@PathVariable Long id) {
        equipmentService.returnEquipment(id);
        return ResponseEntity.ok(Map.of("message", "Equipment returned successfully"));
    }

    @GetMapping("/departments")
    public ResponseEntity<?> getDepartments() {
        return ResponseEntity.ok(departmentRepository.findAll());
    }

    @PostMapping("/departments")
    public ResponseEntity<?> addDepartment(@RequestBody com.university.mentoring.entity.Department dept) {
        return ResponseEntity.ok(departmentRepository.save(dept));
    }

    @PutMapping("/departments/{id}")
    public ResponseEntity<?> updateDepartment(@PathVariable Long id, @RequestBody com.university.mentoring.entity.Department deptDetails) {
        com.university.mentoring.entity.Department dept = departmentRepository.findById(id)
                .orElseThrow(() -> new com.university.mentoring.exception.ResourceNotFoundException("Department not found"));
        dept.setDeptName(deptDetails.getDeptName());
        dept.setDescription(deptDetails.getDescription());
        dept.setSpecializations(deptDetails.getSpecializations());
        return ResponseEntity.ok(departmentRepository.save(dept));
    }

    @DeleteMapping("/departments/{id}")
    public ResponseEntity<?> deleteDepartment(@PathVariable Long id) {
        departmentRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Department deleted successfully"));
    }

    @GetMapping("/users")
    public ResponseEntity<?> getAllUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("userId").descending());
        Page<com.university.mentoring.entity.User> userPage = userRepository.findAll(pageable);
        
        Page<Map<String, Object>> resultPage = userPage.map(u -> {
            Map<String, Object> m = new java.util.HashMap<>();
            m.put("userId", u.getUserId());
            m.put("username", u.getUsername());
            m.put("role", u.getRole());
            m.put("email", u.getEmail());
            userProfileRepository.findByUser_UserId(u.getUserId()).ifPresent(p -> {
                m.put("fullName", p.getFullName());
                m.put("profileEmail", p.getEmail());
            });
            return m;
        });
        
        return ResponseEntity.ok(resultPage);
    }

    @PutMapping("/users/{id}/role")
    public ResponseEntity<Map<String, String>> updateUserRole(@PathVariable Long id, @RequestBody Map<String, String> request) {
        com.university.mentoring.entity.User user = userRepository.findById(id)
                .orElseThrow(() -> new com.university.mentoring.exception.ResourceNotFoundException("User not found"));
        Role newRole = Role.valueOf(request.get("role").toUpperCase());
        user.setRole(newRole);
        userRepository.save(user);

        if (newRole == Role.LECTURER && !lecturerRepository.existsByUser_UserId(user.getUserId())) {
            com.university.mentoring.entity.Lecturer lecturer = new com.university.mentoring.entity.Lecturer();
            lecturer.setUser(user);
            lecturer.setDepartment(departmentRepository.findAll().get(0)); // Default to first dept
            lecturerRepository.save(lecturer);
        }
        
        return ResponseEntity.ok(Map.of("message", "User role updated successfully"));
    }

    @PostMapping("/users")
    @org.springframework.transaction.annotation.Transactional
    public ResponseEntity<?> addUser(@RequestBody Map<String, String> request) {
        String username = request.get("username");
        String password = request.get("password");
        Role role = Role.valueOf(request.get("role").toUpperCase());
        String fullName = request.get("fullName");
        String email = request.get("email");

        if (userRepository.existsByUsername(username)) {
            return ResponseEntity.badRequest().body(Map.of("message", "Username already exists"));
        }
        
        if (userProfileRepository.existsByEmail(email) || userRepository.existsByEmail(email)) {
            return ResponseEntity.badRequest().body(Map.of("message", "Email already exists"));
        }

        User user = new User();
        user.setUsername(username);
        user.setPasswordHashed(passwordEncoder.encode(password));
        user.setRole(role);
        user.setEmail(email);
        user = userRepository.save(user);

        UserProfile profile = new UserProfile();
        profile.setUser(user);
        profile.setFullName(fullName);
        profile.setEmail(email);
        userProfileRepository.save(profile);

        if (role == Role.LECTURER) {
            com.university.mentoring.entity.Lecturer lecturer = new com.university.mentoring.entity.Lecturer();
            lecturer.setUser(user);
            
            String deptIdStr = request.get("deptId");
            Long deptId = (deptIdStr != null && !deptIdStr.isEmpty()) ? Long.parseLong(deptIdStr) : null;
            
            if (deptId == null) {
                // Fallback to first department to avoid null constraint violation
                deptId = departmentRepository.findAll().stream()
                        .findFirst()
                        .map(com.university.mentoring.entity.Department::getDeptId)
                        .orElse(1L);
            }
            
            lecturer.setDepartment(departmentRepository.findById(deptId).orElse(null));
            lecturer.setSpecialization(request.get("specialization") != null ? request.get("specialization") : "");
            lecturer.setOfficeHours(request.get("officeHours") != null ? request.get("officeHours") : "");
            lecturerRepository.save(lecturer);
        }

        return ResponseEntity.ok(Map.of("message", "User created successfully"));
    }

    @GetMapping("/users/{id}/profile")
    public ResponseEntity<?> getUserProfile(@PathVariable Long id) {
        return ResponseEntity.ok(userProfileRepository.findByUser_UserId(id)
                .orElseThrow(() -> new com.university.mentoring.exception.ResourceNotFoundException("Profile not found")));
    }

    @PutMapping("/users/{id}/profile")
    public ResponseEntity<?> updateUserProfile(@PathVariable Long id, @RequestBody Map<String, String> request) {
        UserProfile profile = userProfileRepository.findByUser_UserId(id)
                .orElseThrow(() -> new com.university.mentoring.exception.ResourceNotFoundException("Profile not found"));
        
        profile.setFullName(request.get("fullName"));
        profile.setEmail(request.get("email"));
        profile.setPhone(request.get("phone"));
        profile.setAddress(request.get("address"));
        userProfileRepository.save(profile);
        
        return ResponseEntity.ok(Map.of("message", "User profile updated successfully"));
    }

    @GetMapping("/users/{id}/lecturer-info")
    public ResponseEntity<?> getLecturerInfo(@PathVariable Long id) {
        return ResponseEntity.ok(lecturerRepository.findByUser_UserId(id)
                .orElseThrow(() -> new com.university.mentoring.exception.ResourceNotFoundException("Lecturer info not found")));
    }

    @PutMapping("/users/{id}/lecturer-info")
    public ResponseEntity<?> updateLecturerInfo(@PathVariable Long id, @RequestBody Map<String, String> request) {
        com.university.mentoring.entity.Lecturer lecturer = lecturerRepository.findByUser_UserId(id)
                .orElseThrow(() -> new com.university.mentoring.exception.ResourceNotFoundException("Lecturer info not found"));
        
        if (request.containsKey("deptId")) {
            Long deptId = Long.parseLong(request.get("deptId"));
            lecturer.setDepartment(departmentRepository.findById(deptId).orElse(lecturer.getDepartment()));
        }
        lecturer.setSpecialization(request.get("specialization"));
        lecturer.setOfficeHours(request.get("officeHours"));
        lecturerRepository.save(lecturer);
        
        return ResponseEntity.ok(Map.of("message", "Lecturer info updated successfully"));
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<Map<String, String>> deleteUser(@PathVariable Long id) {
        userRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "User deleted successfully"));
    }
}
