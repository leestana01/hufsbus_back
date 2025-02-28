package leesh.hufsbus.repository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import leesh.hufsbus.domain.BusArrivalInfo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Repository;

@Slf4j
@Repository
@RequiredArgsConstructor
public class RedisRepository {

    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public void saveArrivalInfoList(String type, List<BusArrivalInfo> newList) {
        try {
            String json = objectMapper.writeValueAsString(newList);
            redisTemplate.opsForValue().set(type, json);
        } catch (JsonProcessingException e) {
            log.warn("Redis 도착정보 저장 실패");
        }
    }

    public void saveLastDownLocation(String routeNo, int location) {
        redisTemplate.opsForHash().put("lastDownLocations", routeNo, location);
    }

    public Integer getLastDownLocation(String routeNo) {
        Object obj = redisTemplate.opsForHash().get("lastDownLocations", routeNo);
        if (obj != null) {
            return objectMapper.convertValue(obj, Integer.class);
        }
        return null;
    }

    public void savePredictedDownTimes(String field, List<Map<String, Object>> value) {
        redisTemplate.opsForHash().put("predictedDownTimes", field, value);
    }
}