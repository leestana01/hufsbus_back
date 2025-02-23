package leesh.hufsbus.repository;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import leesh.hufsbus.domain.BusArrivalInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class RedisRepository {

    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public void saveArrivalInfoList(String type, List<BusArrivalInfo> newList) {
        List<BusArrivalInfo> finalList = new ArrayList<>(newList);
        redisTemplate.opsForValue().set(type, finalList);
    }

    public List<BusArrivalInfo> getArrivalInfoList(String type) {
        Object obj = redisTemplate.opsForValue().get(type);
        if (obj != null) {
            return objectMapper.convertValue(obj, new TypeReference<>() {});
        }
        return new ArrayList<>();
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

    public void savePredictedDownTimes(String field, List<?> value) {
        redisTemplate.opsForHash().put("predictedDownTimes", field, value);
    }

    public List<Map<String, Object>> getPredictedDownTimes(String field) {
        Object obj = redisTemplate.opsForHash().get("predictedDownTimes", field);
        if (obj != null) {
            return objectMapper.convertValue(obj, new TypeReference<>() {});
        }
        return new ArrayList<>();
    }
}