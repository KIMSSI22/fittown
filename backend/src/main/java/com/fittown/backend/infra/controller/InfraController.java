// 요청을 받아서 서비스로 넘기고 결과 돌려줌 

package com.fittown.backend.infra.controller;

import com.fittown.backend.infra.dto.FacilityResponse;
import com.fittown.backend.infra.service.InfraService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/infra")
public class InfraController {

    private final InfraService infraService;

    public InfraController(InfraService infraService) {
        this.infraService = infraService;
    }

    @GetMapping("/facilities")
    public List<FacilityResponse> facilities(@RequestParam List<String> categories,
                                             @RequestParam double swLat,
                                             @RequestParam double swLng,
                                             @RequestParam double neLat,
                                             @RequestParam double neLng) {
        return infraService.findFacilities(categories, swLat, swLng, neLat, neLng);
    }
}