package com.telemedicine.patientservice;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
@RestController
@RequestMapping("/api/patients")
public class PatientController {
 private final PatientRepository repo;
 public PatientController(PatientRepository repo){this.repo=repo;}
 @GetMapping public List<Patient> all(){return repo.findAll();}
 @GetMapping("/me") public Patient me(@RequestHeader("X-Authenticated-User-Id") Long userId){return repo.findByUserId(userId).orElseThrow();}
 @PostMapping("/me") public ResponseEntity<Patient> createMe(@RequestHeader("X-Authenticated-User-Id") Long userId,@RequestBody Patient x){if(repo.findByUserId(userId).isPresent())return ResponseEntity.status(HttpStatus.CONFLICT).build();x.setId(null);x.setUserId(userId);return ResponseEntity.status(HttpStatus.CREATED).body(repo.save(x));}
 @PutMapping("/me") public Patient updateMe(@RequestHeader("X-Authenticated-User-Id") Long userId,@RequestBody Patient x){Patient current=repo.findByUserId(userId).orElseThrow();current.setName(x.getName());current.setAge(x.getAge());current.setGender(x.getGender());current.setPhone(x.getPhone());current.setAddress(x.getAddress());return repo.save(current);}
 @GetMapping("/user/{userId}") public Patient byUser(@PathVariable Long userId){return repo.findByUserId(userId).orElseThrow();}
 @GetMapping("/{id}") public Patient one(@PathVariable Long id){return repo.findById(id).orElseThrow();}
 @PostMapping public Patient create(@RequestBody Patient x){return repo.save(x);}
 @PutMapping("/{id}") public Patient update(@PathVariable Long id,@RequestBody Patient x){x.setId(id);return repo.save(x);}
 @DeleteMapping("/{id}") public void delete(@PathVariable Long id){repo.deleteById(id);}
}
