package com.fittown.backend.region.controller;

import com.fittown.backend.region.dto.RecommendRequest;
import com.fittown.backend.region.dto.RecommendResponse;
import com.fittown.backend.region.dto.SidoResponse;
import com.fittown.backend.region.dto.SigunguResponse;
import com.fittown.backend.region.service.RegionRecommendFacade;
import com.fittown.backend.region.service.RegionService;
import com.fittown.backend.region.dto.DongResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/regions")
public class RegionController {

    private final RegionService regionService;
    private final RegionRecommendFacade recommendFacade;

    public RegionController(RegionService regionService, RegionRecommendFacade recommendFacade) {
        this.regionService = regionService;
        this.recommendFacade = recommendFacade;
    }

    @GetMapping("/sidos")
    public List<SidoResponse> getSidos() {
        return regionService.getSidos();
    }

    @GetMapping("/sigungus")
    public List<SigunguResponse> getSigungus(@RequestParam(required = false) String sidoCode) {
        return regionService.getSigungus(sidoCode);
    }

    @GetMapping("/dongs")
    public List<DongResponse> getDongs(@RequestParam(required = false) String sigunguCode) {
        return regionService.getDongs(sigunguCode);
    }

    @PostMapping("/recommend")
    public RecommendResponse recommend(@RequestBody(required = false) RecommendRequest request) {
        return recommendFacade.recommend(request);
    }
}