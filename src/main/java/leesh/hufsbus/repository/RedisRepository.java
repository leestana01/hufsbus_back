package leesh.hufsbus.repository;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import leesh.hufsbus.domain.BusArrivalInfo;
import leesh.hufsbus.domain.BusRoutesInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class RedisRepository {

    private final RedisTemplate<String, Object> redisTemplate;
    private final BusRoutesInfo busRoutesInfo;

    public void saveArrivalInfoList(String type, List<BusArrivalInfo> newList) {
        List<BusArrivalInfo> finalList = new ArrayList<>(newList);

        for (String routeNo : busRoutesInfo.getBuses()) {
            boolean exists = finalList.stream()
                    .anyMatch(x -> x.getRouteNo().equals(routeNo));
            if (!exists) {
                finalList.add(
                        BusArrivalInfo.builder()
                                .routeNo(routeNo)
                                .time(0)
                                .location(999)
                                .build()
                );
            }
        }
        redisTemplate.opsForValue().set(type, finalList);
    }

    public List<BusArrivalInfo> getArrivalInfoList(String type) {
        Object obj = redisTemplate.opsForValue().get(type);
        if (obj != null) {
            ObjectMapper objectMapper = new ObjectMapper();
            return objectMapper.convertValue(obj, new TypeReference<>() {});
        }
        return new ArrayList<>();
    }
}