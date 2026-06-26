package com.pharmacy.prescription.controller;

import com.pharmacy.prescription.dto.request.CreatePrescriptionRequest;
import com.pharmacy.prescription.dto.request.DispensePrescriptionRequest;
import com.pharmacy.prescription.dto.request.UpdateQuantitiesRequest;
import com.pharmacy.prescription.dto.response.PrescriptionResponse;
import com.pharmacy.prescription.model.Prescription.PrescriptionStatus;
import com.pharmacy.prescription.service.PrescriptionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/prescriptions")
@RequiredArgsConstructor
public class PrescriptionController {

    private final PrescriptionService prescriptionService;

    @PostMapping
    public ResponseEntity<PrescriptionResponse> create(@Valid @RequestBody CreatePrescriptionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(prescriptionService.create(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PrescriptionResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(prescriptionService.getById(id));
    }

    @GetMapping
    public ResponseEntity<Page<PrescriptionResponse>> getAll(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(prescriptionService.getAll(pageable));
    }

    @GetMapping("/patient/{patientId}")
    public ResponseEntity<Page<PrescriptionResponse>> getByPatient(
            @PathVariable Long patientId,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(prescriptionService.getByPatient(patientId, pageable));
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<Page<PrescriptionResponse>> getByStatus(
            @PathVariable PrescriptionStatus status,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(prescriptionService.getByStatus(status, pageable));
    }

    @GetMapping("/search")
    public ResponseEntity<Page<PrescriptionResponse>> search(
            @RequestParam String q,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(prescriptionService.search(q, pageable));
    }

    @PutMapping("/{id}/dispense")
    public ResponseEntity<PrescriptionResponse> dispense(
            @PathVariable Long id,
            @Valid @RequestBody DispensePrescriptionRequest request) {
        return ResponseEntity.ok(prescriptionService.dispense(id, request));
    }

    @PutMapping("/{id}/update-quantities")
    public ResponseEntity<PrescriptionResponse> updateDispensedQuantities(
            @PathVariable Long id,
            @Valid @RequestBody UpdateQuantitiesRequest request) {
        return ResponseEntity.ok(prescriptionService.updateDispensedQuantities(id, request));
    }

    @PutMapping("/{id}/cancel")
    public ResponseEntity<PrescriptionResponse> cancel(@PathVariable Long id) {
        return ResponseEntity.ok(prescriptionService.cancel(id));
    }
}
