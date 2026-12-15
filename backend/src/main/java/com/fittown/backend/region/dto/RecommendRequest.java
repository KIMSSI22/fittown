// RecommendRequest.java
package com.fittown.backend.region.dto;

import com.fittown.backend.ai.dto.Weights;

public record RecommendRequest(String sidoCode, String sigunguCode, Weights weights) {}