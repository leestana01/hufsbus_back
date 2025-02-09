package leesh.hufsbus.service;

import leesh.hufsbus.domain.BusArrivalInfo;
import leesh.hufsbus.repository.RedisRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

/**
 * "하행" 버스 조회
 */
@Service
@RequiredArgsConstructor
public class BusArrivalDownService {

    private final RedisRepository redisRepository;

    // 조회 ----------------------------------------------

    /**
     * 하행 버스 목록 조회
     */
    public List<BusArrivalInfo> getDownList() {
        List<BusArrivalInfo> list = redisRepository.getArrivalInfoList("down");
        return list != null ? list : Collections.emptyList();
    }

    // 저장 ----------------------------------------------

    /**
     * 하행 버스 목록 저장
     */
    public void saveDownList(List<BusArrivalInfo> newDownList) {
        redisRepository.saveArrivalInfoList("down", newDownList);
        // TODO : 도착 로그 DB에 추가
    }
}