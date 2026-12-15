package com.fittown.backend.region.controller;

import com.fittown.backend.region.dto.SidoResponse;
import com.fittown.backend.region.dto.SigunguResponse;
import com.fittown.backend.region.service.RegionService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/regions")
public class RegionController {

    private final RegionService regionService;

    public RegionController(RegionService regionService) {
        this.regionService = regionService;
    }

    @GetMapping("/sidos")
    public List<SidoResponse> getSidos() {
        return regionService.getSidos();
    }

    @GetMapping("/sigungus")
    public List<SigunguResponse> getSigungus(@RequestParam(required = false) String sidoCode) {
        return regionService.getSigungus(sidoCode);
    }
}