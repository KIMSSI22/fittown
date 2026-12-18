package com.fittown.backend.route.controller;

import com.fittown.backend.route.dto.RouteSearchRequest;
import com.fittown.backend.route.dto.RouteSearchResponse;
import com.fittown.backend.route.service.RouteService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/routes")
public class RouteController {

    private final RouteService routeService;

    public RouteController(RouteService routeService) {
        this.routeService = routeService;
    }

    // 도보 길찾기: 안전 우선, 거리 우선, 큰 길 우선 경로 3개
    @PostMapping("/walk")
    public RouteSearchResponse walk(@Valid @RequestBody RouteSearchRequest request) {
        return routeService.search(request);
    }
}