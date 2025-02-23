package leesh.hufsbus.controller;

import leesh.hufsbus.scheduler.BusScheduler;
import leesh.hufsbus.service.BusManager;
import leesh.hufsbus.service.BusArrivalDownService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequiredArgsConstructor
public class BusController {

    private final BusManager busManager;
    private final BusScheduler busScheduler;
    private final BusArrivalDownService busArrivalDownService;

    /**
     * 정류장 도착 정보
     */
    @GetMapping("/api/bus/stationInfo")
    public Map<String, Object> getStationInfo() {
        return busManager.getStationInfoResponse();
    }

    /**
     * 남은 시간
     */
    @GetMapping("/api/bus/timeLeft")
    public Map<String, Object> getTimeLeft() {
        return busManager.getTimeLeftResponse();
    }

    /**
     * (테스트용) 수동으로 데이터 갱신
     */
    @GetMapping("/api/bus/update")
    public String updateBusData() {
        busManager.updateBusDataFromApi();
        return "업데이트 완료!";
    }

    /**
     * (테스트용) 수동으로 redis 갱신
     */
    @GetMapping("/api/bus/update/redis")
    public String updateRedis() {
        busScheduler.updatePredictedDownTimes();
        return "업데이트 완료!";
    }

    /**
     * 모든 버스의 출발 예상 시간을 모두 반환
     */
    @GetMapping("/api/bus/predicted/all")
    public Map<String, Object> getAllPredictedDownTimes() {
        return Map.of("predictedDownTimes", busArrivalDownService.getAllPredictedDownTimes());
    }

    /**
     * 특정 버스의 출발 예상 시간을 모두 반환
     */
    @GetMapping("/api/bus/predicted/{routeNo}")
    public Map<String, Object> getPredictedDownTimesByRoute(@PathVariable("routeNo") String routeNo) {
        return Map.of("routeNo", routeNo, "predictedDownTimes", busArrivalDownService.getPredictedDownTimesByRoute(routeNo));
    }
}