package com.fittown.backend.location.controller;

import com.fittown.backend.location.dto.LocationAnalyzeRequest;
import com.fittown.backend.location.dto.LocationAnalyzeResponse;
import com.fittown.backend.location.service.LocationAnalysisService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/locations")
public class LocationController {

    private final LocationAnalysisService locationAnalysisService;

    public LocationController(LocationAnalysisService locationAnalysisService) {
        this.locationAnalysisService = locationAnalysisService;
    }

    @PostMapping("/analyze")
    public LocationAnalyzeResponse analyze(@Valid @RequestBody LocationAnalyzeRequest request) {
        return locationAnalysisService.analyze(request);
    }
}
