// RecommendResponse.java
package com.fittown.backend.region.dto;

import java.util.List;

public record RecommendResponse(List<RecommendedRegion> regions) {}