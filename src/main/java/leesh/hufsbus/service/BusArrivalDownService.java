package leesh.hufsbus.service;

import leesh.hufsbus.domain.BusArrivalInfo;
import leesh.hufsbus.domain.BusArrivalLog;
import leesh.hufsbus.domain.BusRoutesInfo;
import leesh.hufsbus.repository.RedisRepository;
import leesh.hufsbus.repository.BusArrivalLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class BusArrivalDownService {

    private final RedisRepository redisRepository;
    private final BusArrivalLogRepository busArrivalLogRepository;
    private final BusRoutesInfo busRoutesInfo;

    // 조회 ----------------------------------------------

    /**
     * 하행 버스 목록 조회
     */
    public List<BusArrivalInfo> getDownList() {
        List<BusArrivalInfo> list = redisRepository.getArrivalInfoList("down");
        return list != null ? list : Collections.emptyList();
    }

    /**
     * 하행 버스 예측출발 시간 조회
     */
    public List<Map<String, Object>> getDownTimeLeftData() {
        List<Map<String, Object>> downRoutes = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();

        for (String routeNo : busRoutesInfo.getBuses()) {
            LocalDateTime dayBefore = findClosestLogTime(routeNo, now.minusDays(1), 20); // 어제 도착 시간
            LocalDateTime weekBefore = findClosestLogTime(routeNo, now.minusDays(7), 20); // 일주일 전
            LocalDateTime twoWeeksBefore = findClosestLogTime(routeNo, now.minusDays(14), 20); // 2주 전
            // 추정시간 = (일주일 전과 2주 전의 평균)
            LocalDateTime estimateTime = calcAverageTime(weekBefore, twoWeeksBefore);

            Map<String, String> dataMap = new HashMap<>();
            dataMap.put("dayBefore", dayBefore == null ? "" : dayBefore.toString());
            dataMap.put("weekBefore", weekBefore == null ? "" : weekBefore.toString());
            dataMap.put("estimate", estimateTime == null ? "" : estimateTime.toString());

            downRoutes.add(Map.of(
                    "routeNo", routeNo,
                    "data", dataMap
            ));
        }
        return downRoutes;
    }

    // 저장 ----------------------------------------------

    /**
     * 하행 버스 목록 저장
     */
    public void saveDownList(List<BusArrivalInfo> newDownList) {
        redisRepository.saveArrivalInfoList("down", newDownList);
        checkDownArrival(newDownList); // 버스 출발 여부 체크 후, DB에 출발 시간 저장
    }

    /**
     * 하행 버스 출발 시간을 체크한 뒤, DB에 저장
     */
    private void checkDownArrival(List<BusArrivalInfo> downList) {
        for (BusArrivalInfo info : downList) {
            int currentLoc = info.getLocation();
            String routeNo = info.getRouteNo();

            Integer prevLoc = redisRepository.getLastDownLocation(routeNo);
            if (prevLoc == null) {
                prevLoc = -1;
            }

            // 위치가 변경되었을 때만 처리
            if (prevLoc != currentLoc && (currentLoc == 3 || currentLoc == 4) ) {
                BusArrivalLog logEntity = BusArrivalLog.builder()
                        .routeNo(routeNo)
                        .stationName(currentLoc == 3 ? "외대 도서관" : "파란지붕")
                        .arrivalTime(LocalDateTime.now())
                        .build();
                busArrivalLogRepository.save(logEntity);
            }
            // 마지막 위치를 Redis에 갱신
            redisRepository.saveLastDownLocation(routeNo, currentLoc);
        }
    }

    // 삭제 ----------------------------------------------
    /**
     * 4주 이전의 버스 도착 로그를 삭제 -> 스케줄러로 호출
     */
    public void removeOldArrivalLogs() {
        LocalDateTime boundary = LocalDateTime.now().minusDays(28); // 현재 기준 4주 이전
        busArrivalLogRepository.deleteByArrivalTimeBefore(boundary); // 4주 이전(arrivalTime < boundary)을 모두 삭제

        log.info("[BusArrivalDownService] 4주 이전의 버스 도착 로그를 모두 삭제했습니다. 기준 시간: {}", boundary);
    }

    // private 메서드 ----------------------------------------------

    /**
     * refTime ± minuteRange 범위 내에서 refTime에 가장 가까운 시간을 반환
     */
    private LocalDateTime findClosestLogTime(String routeNo, LocalDateTime refTime, int minuteRange) {
        LocalDateTime start = refTime.minusMinutes(minuteRange);
        LocalDateTime end = refTime.plusMinutes(minuteRange);
        List<BusArrivalLog> logs = busArrivalLogRepository.findAllByRouteNoAndArrivalTimeBetween(routeNo, start, end);
        if (logs.isEmpty()) {
            return null;
        }
        logs.sort(Comparator.comparingLong(
                l -> Math.abs(l.getArrivalTime().until(refTime, ChronoUnit.MINUTES))
        ));
        return logs.get(0).getArrivalTime();
    }

    /**
     * 두 시각의 평균(중간값)을 계산하여 반환.
     * 둘 중 하나라도 null이면 null을 반환.
     */
    private LocalDateTime calcAverageTime(LocalDateTime t1, LocalDateTime t2) {
        if (t1 == null || t2 == null) {
            return null;
        }
        long epoch1 = t1.toEpochSecond(ZoneOffset.UTC);
        long epoch2 = t2.toEpochSecond(ZoneOffset.UTC);
        long avg = (epoch1 + epoch2) / 2;
        return LocalDateTime.ofEpochSecond(avg, 0, ZoneOffset.UTC);
    }
}