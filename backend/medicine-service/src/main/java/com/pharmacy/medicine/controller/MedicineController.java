package com.pharmacy.medicine.controller;

import com.pharmacy.medicine.dto.request.CreateMedicineRequest;
import com.pharmacy.medicine.dto.request.UpdateMedicineRequest;
import com.pharmacy.medicine.dto.response.MedicineResponse;
import com.pharmacy.medicine.service.MedicineService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/medicines")
@RequiredArgsConstructor
public class MedicineController {

    private final MedicineService medicineService;

    @PostMapping
    public ResponseEntity<MedicineResponse> create(@Valid @RequestBody CreateMedicineRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(medicineService.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<MedicineResponse> update(@PathVariable Long id,
                                                   @Valid @RequestBody UpdateMedicineRequest request) {
        return ResponseEntity.ok(medicineService.update(id, request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<MedicineResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(medicineService.getById(id));
    }

    @GetMapping
    public ResponseEntity<Page<MedicineResponse>> getAll(
            @PageableDefault(size = 20, sort = "name", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(medicineService.getAll(pageable));
    }

    @GetMapping("/search")
    public ResponseEntity<Page<MedicineResponse>> search(
            @RequestParam String q,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(medicineService.search(q, pageable));
    }

    @GetMapping("/category/{category}")
    public ResponseEntity<Page<MedicineResponse>> getByCategory(
            @PathVariable String category,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(medicineService.getByCategory(category, pageable));
    }

    @GetMapping("/prescription-required")
    public ResponseEntity<Page<MedicineResponse>> getByPrescriptionRequired(
            @RequestParam(defaultValue = "true") boolean required,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(medicineService.getByPrescriptionRequired(required, pageable));
    }

    @GetMapping("/categories")
    public ResponseEntity<List<String>> getAllCategories() {
        return ResponseEntity.ok(medicineService.getAllCategories());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        medicineService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
