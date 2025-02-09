package leesh.hufsbus.service;

import leesh.hufsbus.domain.BusArrivalInfo;
import leesh.hufsbus.domain.BusRoutesInfo;
import leesh.hufsbus.repository.RedisRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * "상행" 버스 조회
 */
@Service
@RequiredArgsConstructor
public class BusArrivalUpService {

    private final RedisRepository redisRepository;


    // 조회 ----------------------------------------------

    /**
     * 상행 버스 목록 조회
     */
    public List<BusArrivalInfo> getUpList() {
        List<BusArrivalInfo> list = redisRepository.getArrivalInfoList("up");
        return list != null ? list : Collections.emptyList();
    }

    /**
     * 상행 버스 남은시간 목록 조회
     */
    public List<BusArrivalInfo> getUpForTimeList() {
        List<BusArrivalInfo> list = redisRepository.getArrivalInfoList("up_for_time");
        return list != null ? list : Collections.emptyList();
    }

    // 저장 ----------------------------------------------

    /**
     * 상행 버스 목록 저장
     */
    public void saveUpList(List<BusArrivalInfo> newUpList) {
        redisRepository.saveArrivalInfoList("up", newUpList);
    }

    /**
     * 상행 버스 남은시간 목록 저장
     */
    public void saveUpForTimeList(List<BusArrivalInfo> newUpForTimeList) {
        redisRepository.saveArrivalInfoList("up_for_time", newUpForTimeList);
    }
}