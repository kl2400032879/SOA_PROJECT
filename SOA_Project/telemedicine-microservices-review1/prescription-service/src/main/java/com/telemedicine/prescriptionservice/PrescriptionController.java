package com.telemedicine.prescriptionservice;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/prescriptions")
public class PrescriptionController {

    private final PrescriptionRepository repo;

    public PrescriptionController(PrescriptionRepository repo) {
        this.repo = repo;
    }

    // Get all prescriptions
    @GetMapping
    public List<Prescription> all() {
        return repo.findAll();
    }

    // Get prescription by ID
    @GetMapping("/{id}")
    public Prescription one(@PathVariable Long id) {
        return repo.findById(id).orElseThrow();
    }

    // Create prescription
    @PostMapping
    public Prescription create(@RequestBody Prescription x) {
        return repo.save(x);
    }

    // Update prescription
    @PutMapping("/{id}")
    public Prescription update(
            @PathVariable Long id,
            @RequestBody Prescription x) {

        x.setId(id);
        return repo.save(x);
    }

    // Delete prescription
    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        repo.deleteById(id);
    }
}