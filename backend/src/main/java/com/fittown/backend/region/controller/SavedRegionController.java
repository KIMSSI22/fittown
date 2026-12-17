package com.fittown.backend.region.controller;

import com.fittown.backend.region.dto.SaveRegionRequest;
import com.fittown.backend.region.dto.SavedRegionResponse;
import com.fittown.backend.region.service.SavedRegionService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/saved-regions")
@SecurityRequirement(name = "bearerAuth") // Swagger에서 Authorize한 토큰을 이 API에 붙인다
public class SavedRegionController {

    private final SavedRegionService savedRegionService;

    public SavedRegionController(SavedRegionService savedRegionService) {
        this.savedRegionService = savedRegionService;
    }

    /** 내 저장 목록 (최근 저장 순) */
    @GetMapping
    public List<SavedRegionResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return savedRegionService.list(Long.valueOf(jwt.getSubject()));
    }

    /** 저장. 이미 저장했으면 409, 10개가 차 있으면 400, 없는 지역이면 404 */
    @PostMapping
    public ResponseEntity<Void> add(@AuthenticationPrincipal Jwt jwt,
                                    @RequestBody(required = false) SaveRegionRequest request) {
        String admCode = request == null ? null : request.admCode();
        savedRegionService.add(Long.valueOf(jwt.getSubject()), admCode);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    /** 저장 해제. 저장돼 있지 않아도 204 */
    @DeleteMapping("/{admCode}")
    public ResponseEntity<Void> remove(@AuthenticationPrincipal Jwt jwt, @PathVariable String admCode) {
        savedRegionService.remove(Long.valueOf(jwt.getSubject()), admCode);
        return ResponseEntity.noContent().build();
    }
}