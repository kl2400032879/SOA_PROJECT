package com.telemedicine.consultationservice;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ConsultationRepository extends JpaRepository<Consultation,Long>{}
