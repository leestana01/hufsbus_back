package leesh.hufsbus.scheduler;

import leesh.hufsbus.service.BusManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class BusScheduler {

    private final BusManager busManager;

    // 5초마다 호출
    @Scheduled(fixedRate = 5000)
    public void fetchBusData() {
        try {
            busManager.updateBusDataFromApi();
        } catch (Exception e) {
            log.error("버스 정보 업데이트 실패", e);
        }
    }
}