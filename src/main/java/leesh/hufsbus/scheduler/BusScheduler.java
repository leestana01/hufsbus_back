package leesh.hufsbus.scheduler;

import leesh.hufsbus.service.BusArrivalDownService;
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
    private final BusArrivalDownService busArrivalDownService;

    // 5초마다 호출
    @Scheduled(fixedRate = 5000)
    public void fetchBusData() {
        try {
            busManager.updateBusDataFromApi();
        } catch (Exception e) {
            log.error("버스 정보 업데이트 실패", e);
        }
    }

    /**
     * 매일 자정(00시 00분)에 4주 이전 데이터를 삭제
     */
    @Scheduled(cron = "0 0 0 * * *")
    public void removeOldLogsAtMidnight() {
        try {
            busArrivalDownService.removeOldArrivalLogs();
        } catch (Exception e) {
            log.error("버스 도착 로그 삭제 중 오류 발생", e);
        }
    }

    /**
     * 매 정각마다 하행 버스 예상 출발 시간을 미리 계산해 Redis에 저장
     */
    @Scheduled(cron = "0 0 * * * *")
    public void updatePredictedDownTimes() {
        try {
            busArrivalDownService.updatePredictedDownTimesForToday();
        } catch (Exception e) {
            log.error("예측 출발 시간 업데이트 실패", e);
        }
    }
}