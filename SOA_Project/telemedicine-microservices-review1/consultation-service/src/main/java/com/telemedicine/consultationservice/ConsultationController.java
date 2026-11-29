package com.telemedicine.consultationservice;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController
@RequestMapping("/api/consultations")
public class ConsultationController {
 private final ConsultationRepository repo;
 public ConsultationController(ConsultationRepository repo){this.repo=repo;}
 @GetMapping public List<Consultation> all(){return repo.findAll();}
 @GetMapping("/{id}") public Consultation one(@PathVariable Long id){return repo.findById(id).orElseThrow();}
 @PostMapping public Consultation create(@RequestBody Consultation x){return repo.save(x);}
 @PutMapping("/{id}") public Consultation update(@PathVariable Long id,@RequestBody Consultation x){x.setId(id);return repo.save(x);}
 @DeleteMapping("/{id}") public void delete(@PathVariable Long id){repo.deleteById(id);}
}
