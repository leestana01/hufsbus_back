package leesh.hufsbus.service;

import jakarta.annotation.PostConstruct;
import leesh.hufsbus.domain.BusArrivalInfo;
import leesh.hufsbus.domain.BusRoutesInfo;
import leesh.hufsbus.utils.PublicApiUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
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
        DOWN_STATION_ID = busRoutesInfo.getStations().get("down-station-arrival"); // 하행
        UP_STATION_ID = busRoutesInfo.getStations().get("up-station-arrival"); // 상행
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
            Thread.sleep(1500);

            // 상행
            List<BusArrivalInfo> upList = publicApiUtil.getPublicBusInfo(UP_STATION_ID);
            busArrivalUpService.saveUpList(upList);
            Thread.sleep(1500);

            // 상행 남은시간
            List<BusArrivalInfo> upListForTime = publicApiUtil.getPublicBusInfo(UP_STATION_FOR_REMAINED_ID);
            busArrivalUpService.saveUpForTimeList(upListForTime);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt(); // 인터럽트 상태 복구
            log.error("[BusManager] updateBusDataFromApi() 인터럽트 에러", ie);
        } catch (Exception e) {
            log.error("[BusManager] updateBusDataFromApi() 에러", e);
        }
    }
}