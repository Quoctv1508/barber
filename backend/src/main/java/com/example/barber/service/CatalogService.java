package com.example.barber.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.barber.dto.SalonServiceResponse;
import com.example.barber.exception.ResourceNotFoundException;
import com.example.barber.repository.SalonServiceRepository;

import lombok.RequiredArgsConstructor;

@Service 
@RequiredArgsConstructor 
public class CatalogService {
    private final SalonServiceRepository salonServiceRepository;

    @Transactional (readOnly = true)
    public List<SalonServiceResponse> getActiveServices(){
        return salonServiceRepository.findActiveWithCategory()
                .stream()
                .map(SalonServiceResponse::from).toList();
    }

 

    @Transactional(readOnly = true)
    public SalonServiceResponse getServiceById(Long id) {
        return salonServiceRepository.findById(id)
                .map(SalonServiceResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Service not found: " + id));
    }

    
    
}
