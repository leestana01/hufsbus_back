package leesh.hufsbus.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

import leesh.hufsbus.domain.BusArrivalInfo;
import leesh.hufsbus.domain.BusArrivalLog;
import leesh.hufsbus.domain.BusRoutesInfo;
import leesh.hufsbus.repository.RedisRepository;
import leesh.hufsbus.repository.BusArrivalLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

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
            LocalDateTime dayBefore = findClosestLogTime(routeNo, now.minusDays(1), 20);
            LocalDateTime weekBefore = findClosestLogTime(routeNo, now.minusDays(7), 20);

            // Redis에 저장했던 출발 예상 시간 조회
            List<Map<String, Object>> predictions = redisRepository.getPredictedDownTimes(routeNo);
            String estimate = "";
            for (Map<String, Object> pred : predictions) {
                String estimateStr = (String) pred.get("estimatedTime");
                if (estimateStr == null || estimateStr.isEmpty()) continue;
                LocalDateTime predictTime = LocalDateTime.parse(estimateStr);
                // 시간 오차범위 3분
                if (predictTime.isAfter(now) || ChronoUnit.MINUTES.between(predictTime, now) <= 3) {
                    estimate = estimateStr;
                    break;
                }
            }

            Map<String, String> dataMap = new HashMap<>();
            dataMap.put("dayBefore", dayBefore == null ? "" : dayBefore.toString());
            dataMap.put("weekBefore", weekBefore == null ? "" : weekBefore.toString());
            dataMap.put("estimate", estimate);

            downRoutes.add(Map.of(
                    "routeNo", routeNo,
                    "data", dataMap
            ));
        }
        return downRoutes;
    }

    /**
     * 모든 버스의 출발 예상 시간 조회
     */
    public Map<String, List<String>> getAllPredictedDownTimes() {
        Map<String, List<String>> allPredictions = new HashMap<>();
        for (String routeNo : busRoutesInfo.getBuses()) {
            List<String> times = getPredictedDownTimesByRoute(routeNo);
            allPredictions.put(routeNo, times);
        }
        return allPredictions;
    }

    /**
     * 특정 버스의 출발 예상 시간 조회
     */
    public List<String> getPredictedDownTimesByRoute(String routeNo) {
        List<Map<String, Object>> predictions = redisRepository.getPredictedDownTimes(routeNo);
        List<String> times = new ArrayList<>();
        for (Map<String, Object> pred : predictions) {
            String estimatedTime = (String) pred.get("estimatedTime");
            if (estimatedTime != null && !estimatedTime.isEmpty()) {
                times.add(estimatedTime);
            }
        }
        return times;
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
            if (prevLoc != currentLoc && (currentLoc == 3 || currentLoc == 4)) {
                BusArrivalLog logEntity = BusArrivalLog.builder()
                        .routeNo(routeNo)
                        .stationName(currentLoc == 3 ? "외대 도서관" : "파란지붕")
                        .arrivalTime(LocalDateTime.now())
                        .build();
                busArrivalLogRepository.save(logEntity);
            }
            redisRepository.saveLastDownLocation(routeNo, currentLoc);
        }
    }

    /**
     * 스케줄러로 모든 버스 출발 예상시간 미리 계산한 뒤, Redis에 저장
     */
    public void updatePredictedDownTimesForToday() {
        LocalDate today = LocalDate.now();
        int intervalMinutes = 10;

        LocalDateTime startOfDay = LocalDateTime.of(today, LocalTime.MIDNIGHT); // 당일 자정부터
        LocalDateTime endOfDay = LocalDateTime.of(today, LocalTime.of(23, 59));

        for (String routeNo : busRoutesInfo.getBuses()) {
            // TODO: List<Map>이 아니라 List<LocalDateTime>으로 변경
            List<Map<String, Object>> predictionsForRoute = new ArrayList<>();
            LocalDateTime targetTime = startOfDay;
            String lastEstimatedTimeStr = null;

            while (!targetTime.isAfter(endOfDay)) {
                LocalDateTime weekBefore = findClosestLogTime(routeNo, targetTime.minusDays(7), 10);
                LocalDateTime twoWeeksBefore = findClosestLogTime(routeNo, targetTime.minusDays(14), 10);

                LocalDateTime estimatedTime = calcAverageTime(weekBefore, twoWeeksBefore);
                String currentEstimatedTimeStr = estimatedTime != null ? estimatedTime.toString() : "";
                // 중복 저장 방지
                if (lastEstimatedTimeStr == null || !lastEstimatedTimeStr.equals(currentEstimatedTimeStr)) {
                    predictionsForRoute.add(Map.of(
                            "targetTime", targetTime.toString(), // 디버깅때문에 추가 -> 나중에 빼야 함
                            "estimatedTime", currentEstimatedTimeStr
                    ));
                    lastEstimatedTimeStr = currentEstimatedTimeStr;
                }
                targetTime = targetTime.plusMinutes(intervalMinutes);
            }
            redisRepository.savePredictedDownTimes(routeNo, predictionsForRoute);
        }
        log.info("[BusArrivalDownService] 예상 출발 시간 업데이트 완료. 날짜 : {}", today);
    }

    // 삭제 ----------------------------------------------

    /**
     * 4주 이전의 버스 도착 로그를 삭제 -> 스케줄러에서 호출
     */
    public void removeOldArrivalLogs() {
        LocalDateTime boundary = LocalDateTime.now().minusDays(28);
        busArrivalLogRepository.deleteByArrivalTimeBefore(boundary);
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
        // LocalDateTime 그냥 나누니깐 값이 이상함 -> LocalTime만 추출 -> 초 단위로 변환
        LocalTime time1 = t1.toLocalTime();
        LocalTime time2 = t2.toLocalTime();
        int seconds1 = time1.toSecondOfDay();
        int seconds2 = time2.toSecondOfDay();
        int avgSeconds = (seconds1 + seconds2) / 2;
        LocalTime avgTime = LocalTime.ofSecondOfDay(avgSeconds);
        // 오늘 날짜와 결합하여 반환 (날짜는 오늘로 고정)
        return LocalDateTime.of(LocalDate.now(), avgTime);
    }
}