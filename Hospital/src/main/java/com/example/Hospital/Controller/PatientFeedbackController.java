package com.example.Hospital.Controller;

import com.example.Hospital.DTO.request.CreatePatientFeedbackRequest;
import com.example.Hospital.DTO.response.PatientFeedbackResponse;
import com.example.Hospital.Service.PatientFeedbackService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/feedback")
@RequiredArgsConstructor
public class PatientFeedbackController {

    private final PatientFeedbackService patientFeedbackService;

    @PostMapping
    public ResponseEntity<PatientFeedbackResponse> create(
            @Valid @RequestBody CreatePatientFeedbackRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(patientFeedbackService.create(request));
    }

    @GetMapping("/my")
    public ResponseEntity<List<PatientFeedbackResponse>> getMyFeedback() {
        return ResponseEntity.ok(patientFeedbackService.getMyFeedback());
    }

    @GetMapping("/appointment/{appointmentId}")
    public ResponseEntity<PatientFeedbackResponse> getForAppointment(@PathVariable Long appointmentId) {
        return ResponseEntity.ok(patientFeedbackService.getForAppointment(appointmentId));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTION', 'SUB_ADMIN')")
    public ResponseEntity<Page<PatientFeedbackResponse>> getAll(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return ResponseEntity.ok(patientFeedbackService.getAll(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PatientFeedbackResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(patientFeedbackService.getById(id));
    }
}