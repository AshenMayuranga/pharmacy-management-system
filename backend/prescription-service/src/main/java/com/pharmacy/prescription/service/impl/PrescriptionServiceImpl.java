package com.pharmacy.prescription.service.impl;

import com.pharmacy.prescription.client.InventoryClient;
import com.pharmacy.prescription.client.MedicineClient;
import com.pharmacy.prescription.client.PatientClient;
import com.pharmacy.prescription.dto.request.CreatePrescriptionRequest;
import com.pharmacy.prescription.dto.request.DeductStockRequest;
import com.pharmacy.prescription.dto.request.DispenseItemRequest;
import com.pharmacy.prescription.dto.request.DispensePrescriptionRequest;
import com.pharmacy.prescription.dto.request.UpdateQuantitiesRequest;
import com.pharmacy.prescription.dto.request.UpdateQuantityItem;
import com.pharmacy.prescription.dto.response.MedicineResponse;
import com.pharmacy.prescription.dto.response.PatientResponse;
import com.pharmacy.prescription.dto.response.PrescriptionItemResponse;
import com.pharmacy.prescription.dto.response.PrescriptionResponse;
import com.pharmacy.prescription.exception.PrescriptionException;
import com.pharmacy.prescription.exception.ResourceNotFoundException;
import com.pharmacy.prescription.model.Prescription;
import com.pharmacy.prescription.model.Prescription.PrescriptionStatus;
import com.pharmacy.prescription.model.PrescriptionItem;
import com.pharmacy.prescription.repository.PrescriptionItemRepository;
import com.pharmacy.prescription.repository.PrescriptionRepository;
import com.pharmacy.prescription.service.PrescriptionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PrescriptionServiceImpl implements PrescriptionService {

    private final PrescriptionRepository prescriptionRepository;
    private final PrescriptionItemRepository itemRepository;
    private final PatientClient patientClient;
    private final MedicineClient medicineClient;
    private final InventoryClient inventoryClient;

    @Override
    @Transactional
    public PrescriptionResponse create(CreatePrescriptionRequest request) {
        PatientResponse patient = patientClient.getPatientById(request.getPatientId());

        Prescription prescription = Prescription.builder()
                .patientId(request.getPatientId())
                .doctorName(request.getDoctorName())
                .doctorLicense(request.getDoctorLicense())
                .issueDate(request.getIssueDate())
                .expiryDate(request.getExpiryDate())
                .status(PrescriptionStatus.PENDING)
                .notes(request.getNotes())
                .build();

        Prescription saved = prescriptionRepository.save(prescription);

        List<PrescriptionItem> items = request.getItems().stream().map(itemReq -> {
            MedicineResponse medicine = medicineClient.getMedicineById(itemReq.getMedicineId());
            return PrescriptionItem.builder()
                    .prescription(saved)
                    .medicineId(itemReq.getMedicineId())
                    .quantityPrescribed(itemReq.getQuantityPrescribed())
                    .quantityDispensed(0)
                    .dosageInstructions(itemReq.getDosageInstructions())
                    .durationDays(itemReq.getDurationDays())
                    .build();
        }).collect(Collectors.toList());

        itemRepository.saveAll(items);
        saved.setItems(items);

        return toResponse(saved, patient);
    }

    @Override
    @Transactional(readOnly = true)
    public PrescriptionResponse getById(Long id) {
        Prescription prescription = findById(id);
        PatientResponse patient = patientClient.getPatientById(prescription.getPatientId());
        return toResponse(prescription, patient);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PrescriptionResponse> getAll(Pageable pageable) {
        return prescriptionRepository.findAll(pageable)
                .map(p -> toResponse(p, patientClient.getPatientById(p.getPatientId())));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PrescriptionResponse> getByPatient(Long patientId, Pageable pageable) {
        PatientResponse patient = patientClient.getPatientById(patientId);
        return prescriptionRepository.findByPatientId(patientId, pageable)
                .map(p -> toResponse(p, patient));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PrescriptionResponse> getByStatus(PrescriptionStatus status, Pageable pageable) {
        return prescriptionRepository.findByStatus(status, pageable)
                .map(p -> toResponse(p, patientClient.getPatientById(p.getPatientId())));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PrescriptionResponse> search(String keyword, Pageable pageable) {
        return prescriptionRepository.search(keyword, pageable)
                .map(p -> toResponse(p, patientClient.getPatientById(p.getPatientId())));
    }

    @Override
    @Transactional
    public PrescriptionResponse dispense(Long id, DispensePrescriptionRequest request) {
        Prescription prescription = findById(id);

        if (prescription.getStatus() == PrescriptionStatus.DISPENSED) {
            throw new PrescriptionException("Prescription is already fully dispensed");
        }
        if (prescription.getStatus() == PrescriptionStatus.CANCELLED) {
            throw new PrescriptionException("Cannot dispense a cancelled prescription");
        }
        if (prescription.getStatus() == PrescriptionStatus.EXPIRED) {
            throw new PrescriptionException("Cannot dispense an expired prescription");
        }
        if (prescription.getExpiryDate() != null && prescription.getExpiryDate().isBefore(LocalDate.now())) {
            prescription.setStatus(PrescriptionStatus.EXPIRED);
            prescriptionRepository.save(prescription);
            throw new PrescriptionException("Prescription has expired on " + prescription.getExpiryDate());
        }

        Map<Long, PrescriptionItem> itemsByMedicineId = prescription.getItems().stream()
                .collect(Collectors.toMap(PrescriptionItem::getMedicineId, Function.identity()));

        for (DispenseItemRequest dispenseItem : request.getItems()) {
            PrescriptionItem item = itemsByMedicineId.get(dispenseItem.getMedicineId());
            if (item == null) {
                throw new PrescriptionException("Medicine ID " + dispenseItem.getMedicineId()
                        + " is not in this prescription");
            }

            int remaining = item.getQuantityPrescribed() - item.getQuantityDispensed();
            if (dispenseItem.getQuantityToDispense() > remaining) {
                throw new PrescriptionException("Cannot dispense " + dispenseItem.getQuantityToDispense()
                        + " units. Only " + remaining + " remaining for medicine ID "
                        + dispenseItem.getMedicineId());
            }

            item.setQuantityDispensed(item.getQuantityDispensed() + dispenseItem.getQuantityToDispense());
            itemRepository.save(item);
        }

        boolean allDispensed = prescription.getItems().stream()
                .allMatch(i -> i.getQuantityDispensed().equals(i.getQuantityPrescribed()));

        prescription.setStatus(allDispensed
                ? PrescriptionStatus.DISPENSED
                : PrescriptionStatus.PARTIALLY_DISPENSED);

        Prescription saved = prescriptionRepository.save(prescription);

        // Deduct stock from inventory for each dispensed item (best-effort)
        for (DispenseItemRequest dispenseItem : request.getItems()) {
            try {
                inventoryClient.deductStock(DeductStockRequest.builder()
                        .medicineId(dispenseItem.getMedicineId())
                        .quantity(dispenseItem.getQuantityToDispense())
                        .prescriptionId(id)
                        .reason("Direct prescription dispense")
                        .build());
            } catch (Exception e) {
                log.warn("Failed to deduct stock for medicine {} (prescription {}): {}",
                        dispenseItem.getMedicineId(), id, e.getMessage());
            }
        }

        PatientResponse patient = patientClient.getPatientById(saved.getPatientId());
        return toResponse(saved, patient);
    }

    @Override
    @Transactional
    public PrescriptionResponse updateDispensedQuantities(Long id, UpdateQuantitiesRequest request) {
        Prescription prescription = findById(id);

        Map<Long, PrescriptionItem> itemsByMedicineId = prescription.getItems().stream()
                .collect(Collectors.toMap(PrescriptionItem::getMedicineId, Function.identity()));

        for (UpdateQuantityItem update : request.getItems()) {
            PrescriptionItem item = itemsByMedicineId.get(update.getMedicineId());
            if (item == null) {
                log.warn("Medicine {} not found in prescription {} — skipping", update.getMedicineId(), id);
                continue;
            }
            int remaining = item.getQuantityPrescribed() - item.getQuantityDispensed();
            int toAdd = Math.min(update.getQuantityToAdd(), remaining);
            if (toAdd < update.getQuantityToAdd()) {
                log.warn("Capping dispense for medicine {} in prescription {}: requested {}, remaining {}",
                        update.getMedicineId(), id, update.getQuantityToAdd(), remaining);
            }
            if (toAdd > 0) {
                item.setQuantityDispensed(item.getQuantityDispensed() + toAdd);
                itemRepository.save(item);
            }
        }

        boolean allDispensed = prescription.getItems().stream()
                .allMatch(i -> i.getQuantityDispensed().equals(i.getQuantityPrescribed()));
        boolean anyDispensed = prescription.getItems().stream()
                .anyMatch(i -> i.getQuantityDispensed() > 0);

        if (allDispensed) {
            prescription.setStatus(PrescriptionStatus.DISPENSED);
        } else if (anyDispensed) {
            prescription.setStatus(PrescriptionStatus.PARTIALLY_DISPENSED);
        }

        Prescription saved = prescriptionRepository.save(prescription);
        PatientResponse patient = patientClient.getPatientById(saved.getPatientId());
        return toResponse(saved, patient);
    }

    @Override
    @Transactional
    public PrescriptionResponse cancel(Long id) {
        Prescription prescription = findById(id);

        if (prescription.getStatus() == PrescriptionStatus.DISPENSED) {
            throw new PrescriptionException("Cannot cancel a fully dispensed prescription");
        }

        prescription.setStatus(PrescriptionStatus.CANCELLED);
        Prescription saved = prescriptionRepository.save(prescription);
        PatientResponse patient = patientClient.getPatientById(saved.getPatientId());
        return toResponse(saved, patient);
    }

    @Override
    @Transactional
    public void expireOldPrescriptions() {
        List<Prescription> expired = prescriptionRepository.findExpiredPrescriptions(LocalDate.now());
        expired.forEach(p -> p.setStatus(PrescriptionStatus.EXPIRED));
        prescriptionRepository.saveAll(expired);
        log.info("Marked {} prescriptions as expired", expired.size());
    }

    private Prescription findById(Long id) {
        return prescriptionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Prescription not found with id: " + id));
    }

    private PrescriptionResponse toResponse(Prescription p, PatientResponse patient) {
        boolean isExpired = p.getExpiryDate() != null && p.getExpiryDate().isBefore(LocalDate.now());

        List<PrescriptionItemResponse> itemResponses = p.getItems() == null
                ? new ArrayList<>()
                : p.getItems().stream().map(this::toItemResponse).toList();

        return PrescriptionResponse.builder()
                .id(p.getId())
                .patientId(p.getPatientId())
                .patientName(patient != null ? patient.getFullName() : "Unknown")
                .patientPhone(patient != null ? patient.getPhone() : null)
                .patientAllergies(patient != null ? patient.getAllergies() : null)
                .doctorName(p.getDoctorName())
                .doctorLicense(p.getDoctorLicense())
                .issueDate(p.getIssueDate())
                .expiryDate(p.getExpiryDate())
                .expired(isExpired)
                .status(p.getStatus())
                .items(itemResponses)
                .notes(p.getNotes())
                .createdAt(p.getCreatedAt())
                .build();
    }

    private PrescriptionItemResponse toItemResponse(PrescriptionItem item) {
        MedicineResponse medicine = null;
        try {
            medicine = medicineClient.getMedicineById(item.getMedicineId());
        } catch (Exception e) {
            log.warn("Could not fetch medicine details for id: {}", item.getMedicineId());
        }

        int remaining = item.getQuantityPrescribed() - item.getQuantityDispensed();

        return PrescriptionItemResponse.builder()
                .id(item.getId())
                .medicineId(item.getMedicineId())
                .medicineName(medicine != null ? medicine.getName() : "Unknown")
                .genericName(medicine != null ? medicine.getGenericName() : null)
                .dosageForm(medicine != null ? medicine.getDosageForm() : null)
                .strength(medicine != null ? medicine.getStrength() : null)
                .quantityPrescribed(item.getQuantityPrescribed())
                .quantityDispensed(item.getQuantityDispensed())
                .quantityRemaining(remaining)
                .fullyDispensed(remaining == 0)
                .dosageInstructions(item.getDosageInstructions())
                .durationDays(item.getDurationDays())
                .build();
    }
}
