package com.fittown.backend.auth.repository;

import com.fittown.backend.ai.dto.Weights;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** 내 가중치 (user_weights). 사용자당 1행 */
@Repository
public class UserWeightsRepository {

    private final JdbcClient jdbc;

    public UserWeightsRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** 저장한 가중치. 저장한 적이 없으면 비어 있다 */
    public Optional<Weights> find(long userId) {
        return jdbc.sql("""
                SELECT w_convenience, w_bus_stop, w_hospital, w_park, w_restaurant, w_safety
                FROM user_weights
                WHERE user_id = :userId
                """)
                .param("userId", userId)
                .query((rs, rowNum) -> new Weights(
                        rs.getInt("w_convenience"),
                        rs.getInt("w_bus_stop"),
                        rs.getInt("w_hospital"),
                        rs.getInt("w_park"),
                        rs.getInt("w_restaurant"),
                        rs.getInt("w_safety")))
                .optional();
    }

    /** 저장한다. 이미 있으면 덮어쓴다 */
    public void save(long userId, Weights weights) {
        jdbc.sql("""
                INSERT INTO user_weights
                    (user_id, w_convenience, w_bus_stop, w_hospital, w_park, w_restaurant, w_safety, updated_at)
                VALUES
                    (:userId, :convenience, :busStop, :hospital, :park, :restaurant, :safety, now())
                ON CONFLICT (user_id) DO UPDATE SET
                    w_convenience = EXCLUDED.w_convenience,
                    w_bus_stop = EXCLUDED.w_bus_stop,
                    w_hospital = EXCLUDED.w_hospital,
                    w_park = EXCLUDED.w_park,
                    w_restaurant = EXCLUDED.w_restaurant,
                    w_safety = EXCLUDED.w_safety,
                    updated_at = now()
                """)
                .param("userId", userId)
                .param("convenience", weights.convenience())
                .param("busStop", weights.busStop())
                .param("hospital", weights.hospital())
                .param("park", weights.park())
                .param("restaurant", weights.restaurant())
                .param("safety", weights.safety())
                .update();
    }
}