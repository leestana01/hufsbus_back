package leesh.hufsbus.controller;

import leesh.hufsbus.service.BusManager;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequiredArgsConstructor
public class BusController {

    private final BusManager busManager;

    /**
     * 정류장 도착 정보
     */
    @GetMapping("/api/bus/stationInfo")
    public Map<String,Object> getStationInfo() {
        return busManager.getStationInfoResponse();
    }

    /**
     * 남은 시간
     */
    @GetMapping("/api/bus/timeLeft")
    public Map<String,Object> getTimeLeft() {
        return busManager.getTimeLeftResponse();
    }

    /**
     * (테스트용) 수동으로 데이터 갱신
     */
    @GetMapping("/api/bus/update")
    public String updateBusData() {
        busManager.updateBusDataFromApi();
        return "UPDATED!";
    }
}