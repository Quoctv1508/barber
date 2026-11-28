package com.example.barber.controller;

import java.util.List;


import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import org.springframework.web.bind.annotation.RestController;

import com.example.barber.dto.SalonServiceResponse;
import com.example.barber.service.CatalogService;

import lombok.RequiredArgsConstructor;

@RestController 
@RequestMapping("/api/services")
@RequiredArgsConstructor 
public class SalonServiceController {
    private final CatalogService catalogService;

    @GetMapping
    public List<SalonServiceResponse> getAll() {
        return catalogService.getActiveServices();
    }

    @GetMapping("/{id}")
    public SalonServiceResponse getById(@PathVariable Long id) {
        return catalogService.getServiceById(id);
    }
}
