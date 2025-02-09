package leesh.hufsbus.service;

import jakarta.annotation.PostConstruct;
import leesh.hufsbus.domain.BusArrivalInfo;
import leesh.hufsbus.domain.BusRoutesInfo;
import leesh.hufsbus.utils.PublicApiUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class BusManager {

    private final PublicApiUtil publicApiUtil;
    private final BusArrivalDownService busArrivalDownService;
    private final BusArrivalUpService busArrivalUpService;

    private final BusRoutesInfo busRoutesInfo;

    private String DOWN_STATION_ID;
    private String UP_STATION_ID;
    private String UP_STATION_FOR_REMAINED_ID;

    @PostConstruct
    public void init() {
        DOWN_STATION_ID = busRoutesInfo.getStations().get("up-station-arrival"); // 하행
        UP_STATION_ID = busRoutesInfo.getStations().get("down-station-arrival"); // 상행
        UP_STATION_FOR_REMAINED_ID = busRoutesInfo.getStations().get("up-station-remained"); // 상행 남은시간
    }

    /**
     * Scheduler가 5초마다 호출 -> 공공데이터 API 호출 -> 하행/상행 목록 갱신
     */
    public void updateBusDataFromApi() {
        try {
            // 하행
            List<BusArrivalInfo> downList = publicApiUtil.getPublicBusInfo(DOWN_STATION_ID);
            busArrivalDownService.saveDownList(downList);

            // 상행
            List<BusArrivalInfo> upList = publicApiUtil.getPublicBusInfo(UP_STATION_ID);
            busArrivalUpService.saveUpList(upList);

            // 상행 남은시간
            List<BusArrivalInfo> upListForTime = publicApiUtil.getPublicBusInfo(UP_STATION_FOR_REMAINED_ID);
            busArrivalUpService.saveUpForTimeList(upListForTime);

            // TODO : 추후 제거
            log.info("[BusManager] 버스정보 업데이트 완료 (down:{}, up:{})", downList.size(), upList.size());

        } catch (Exception e) {
            log.error("[BusManager] updateBusDataFromApi() 에러", e);
        }
    }

    /**
     * /stationInfo 응답
     */
    public Map<String,Object> getStationInfoResponse() {
        List<BusArrivalInfo> downList = busArrivalDownService.getDownList();
        List<BusArrivalInfo> upList   = busArrivalUpService.getUpList();

        return Map.of(
                "type", "stationInfo",
                "data", Map.of(
                        "down", downList,
                        "up",   upList
                )
        );
    }

    /**
     * /timeLeft 응답
     */
    public Map<String,Object> getTimeLeftResponse() {
        // 상행
        List<BusArrivalInfo> upTimeList = busArrivalUpService.getUpForTimeList();
        // 하행도 과거로그 등으로 예측 가능하면, 비슷하게 하행 처리 가능

        return Map.of(
                "type", "timeLeft",
                "data", Map.of(
                        "up", upTimeList
                        // "down" = ... (예시)
                )
        );
    }
}