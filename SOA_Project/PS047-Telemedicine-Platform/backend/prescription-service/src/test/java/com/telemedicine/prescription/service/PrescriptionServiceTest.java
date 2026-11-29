package com.telemedicine.prescription.service;

import com.telemedicine.prescription.dto.PrescriptionRequest;
import com.telemedicine.prescription.entity.Prescription;
import com.telemedicine.prescription.repository.PrescriptionRepository;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PrescriptionServiceTest {
 @Test void createsPrescriptionWithItems(){PrescriptionRepository repo=mock(PrescriptionRepository.class);RemoteValidationClient remote=mock(RemoteValidationClient.class);when(remote.exists(anyString(),anyLong(),isNull())).thenReturn(true);when(repo.findByAppointmentId(3L)).thenReturn(Optional.empty());when(repo.save(any())).thenAnswer(i->{Prescription p=i.getArgument(0);p.setId(8L);return p;});var service=new PrescriptionService(repo,remote);var request=new PrescriptionRequest(3L,1L,2L,"Viral fever","Rest and hydrate",List.of(new PrescriptionRequest.Item("Paracetamol","500 mg","Twice daily","3 days",null)));var answer=service.create(request);assertEquals(8L,answer.id());assertEquals(1,answer.items().size());}

 @Test void deletesPrescriptionAndItsOwnedItems(){
  PrescriptionRepository repo=mock(PrescriptionRepository.class);
  RemoteValidationClient remote=mock(RemoteValidationClient.class);
  Prescription prescription=new Prescription();
  prescription.setId(4L);
  when(repo.findWithItemsById(4L)).thenReturn(Optional.of(prescription));

  new PrescriptionService(repo,remote).delete(4L);

  verify(repo).delete(prescription);
 }

 @Test void deniesPatientWhenPrescriptionProfileBelongsToAnotherEmail(){
  PrescriptionRepository repo=mock(PrescriptionRepository.class);
  RemoteValidationClient remote=mock(RemoteValidationClient.class);
  when(remote.profileEmail("patient-service",5L,"Bearer token")).thenReturn("other@example.com");
  var service=new PrescriptionService(repo,remote);

  var error=assertThrows(org.springframework.web.server.ResponseStatusException.class,
          ()->service.requireProfileOwner("patient-service",5L,"alice@example.com","Bearer token"));

  assertEquals(org.springframework.http.HttpStatus.FORBIDDEN,error.getStatusCode());
 }
}
