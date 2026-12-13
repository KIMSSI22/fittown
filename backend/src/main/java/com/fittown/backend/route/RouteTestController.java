package com.fittown.backend.route;

import com.fittown.backend.route.dto.LatLng;
import com.fittown.backend.route.dto.WalkOption;
import com.fittown.backend.route.dto.WalkRoute;
import com.fittown.backend.route.tmap.TmapClient;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * TMAP 클라이언트 확인용 임시 API. 길찾기 API를 만들면 지운다.
 * 예: GET /api/routes/test?startLat=36.3504&startLng=127.3845&endLat=36.3551&endLng=127.3786&option=NO_STAIRS
 */
@RestController
@RequestMapping("/api/routes")
public class RouteTestController {

    private final TmapClient tmapClient;

    public RouteTestController(TmapClient tmapClient) {
        this.tmapClient = tmapClient;
    }

    @GetMapping("/test")
    public Map<String, Object> test(
            @RequestParam double startLat, @RequestParam double startLng,
            @RequestParam double endLat, @RequestParam double endLng,
            @RequestParam(defaultValue = "RECOMMEND") WalkOption option) {
        WalkRoute route = tmapClient.walkRoute(
                new LatLng(startLat, startLng), new LatLng(endLat, endLng), option);
        return Map.of(
                "distanceM", route.distanceM(),
                "timeSec", route.timeSec(),
                "underpassCount", route.underpassCount(),
                "stairsCount", route.stairsCount(),
                "crosswalkCount", route.crosswalkCount(),
                "mainRoadM", route.mainRoadM(),
                "pathPointCount", route.path().size(),
                "remainingCalls", tmapClient.remainingCalls());
    }
}