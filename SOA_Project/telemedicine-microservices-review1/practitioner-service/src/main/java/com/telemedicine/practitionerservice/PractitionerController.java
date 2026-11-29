package com.telemedicine.practitionerservice;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController
@RequestMapping("/api/practitioners")
public class PractitionerController {
 private final PractitionerRepository repo;
 private final PractitionerAvailabilityService availability;
 public PractitionerController(PractitionerRepository repo,PractitionerAvailabilityService availability){this.repo=repo;this.availability=availability;}
 @GetMapping public List<Practitioner> all(){return repo.findAll();}
 @GetMapping("/me") public Practitioner me(@RequestHeader("X-Authenticated-User-Id") Long userId){return repo.findByUserId(userId).orElseThrow();}
 @PutMapping("/me") public Practitioner updateMe(@RequestHeader("X-Authenticated-User-Id") Long userId,@RequestBody Practitioner x){Practitioner current=repo.findByUserId(userId).orElseThrow();current.setName(x.getName());current.setSpecialization(x.getSpecialization());current.setExperienceYears(x.getExperienceYears());current.setAvailability(x.getAvailability());return repo.save(current);}
 @GetMapping("/me/availability") public java.util.List<AvailabilitySlot> myAvailability(@RequestHeader("X-Authenticated-User-Id") Long userId){Practitioner p=repo.findByUserId(userId).orElseThrow();return availability.get(p.getId());}
 @PutMapping("/me/availability") public java.util.List<AvailabilitySlot> updateAvailability(@RequestHeader("X-Authenticated-User-Id") Long userId,@jakarta.validation.Valid @RequestBody AvailabilityRequest request){return availability.update(userId,request);}
 @GetMapping("/{id}/availability") public AvailabilityForDateResponse availabilityOnDate(@PathVariable Long id,@RequestParam java.time.LocalDate date){return availability.forDate(id,date);}
 @GetMapping("/user/{userId}") public Practitioner byUser(@PathVariable Long userId){return repo.findByUserId(userId).orElseThrow();}
 @GetMapping("/{id}") public Practitioner one(@PathVariable Long id){return repo.findById(id).orElseThrow();}
 @PostMapping public Practitioner create(@RequestBody Practitioner x){return repo.save(x);}
 @PutMapping("/{id}") public Practitioner update(@PathVariable Long id,@RequestBody Practitioner x){x.setId(id);return repo.save(x);}
 @DeleteMapping("/{id}") public void delete(@PathVariable Long id){repo.deleteById(id);}
}
