package leesh.hufsbus.service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import leesh.hufsbus.domain.BusArrivalInfo;
import leesh.hufsbus.utils.PublicApiUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class BusService {

    // 정류장 ID
    @Value("${busStation.downStationId}")
    private String DOWN_STATION_ID;
    @Value("${busStation.upStationId}")
    private String UP_STATION_ID;
    @Value("${busStation.upArrivalId}")
    private String UP_ARRIVAL_ID;

    private final PublicApiUtil publicApiUtil;

    // 하행 노선 위치 추적용 (마지막 위치)
    private static final List<String> ALL_ROUTE_NOS = Arrays.asList("1117", "1303", "1005", "1150");
    private final Map<String, Integer> lastDownLocations = new ConcurrentHashMap<>();

    // TODO : 추후 K8s 환경에서 Redis로 대체
    List<BusArrivalInfo> upList   = new ArrayList<>();
    List<BusArrivalInfo> downList = new ArrayList<>();


    /**
     * 버스의 현재 위치를 반환한다
     */
    public Map<String, Object> getStationInfo() {
        List<Map<String, Object>> upRoutes = getStationFromInfos(upList);
        List<Map<String, Object>> downRoutes = getStationFromInfos(downList);

        Map<String, Object> upObj   = Map.of("type", "up",   "routes", upRoutes);
        Map<String, Object> downObj = Map.of("type", "down", "routes", downRoutes);

        Map<String, Object> result = new HashMap<>();
        result.put("type", "stationInfo");
        result.put("data", List.of(upObj, downObj));
        return result;
    }

    /**
     * 버스 정보를 업데이트한다 -> 추후 스케줄러를 만들어 호출 -> K8s 도입 시 MSA화 하여 redis에 저장
     */
    public void updateBusInfo() {
        try {
            downList = publicApiUtil.getPublicBusInfo(DOWN_STATION_ID);
            upList = publicApiUtil.getPublicBusInfo(UP_STATION_ID);
        } catch (Exception e) {
            log.error("updateBusInfo() 예외 발생", e);
        }
    }

    // 버스 위치 관련 -----------------------------------------------------
    private List<Map<String, Object>> getStationFromInfos(List<BusArrivalInfo> busArrivalInfoList) {
        List<Map<String, Object>> upRoutes = new ArrayList<>();
        if (busArrivalInfoList != null) {
            for (BusArrivalInfo info : busArrivalInfoList) {
                Map<String, Object> map = new HashMap<>();
                map.put("routeNo",  info.getRouteNo());
                map.put("location", info.getLocation());
                upRoutes.add(map);
            }
        }
        return upRoutes;
    }
}
