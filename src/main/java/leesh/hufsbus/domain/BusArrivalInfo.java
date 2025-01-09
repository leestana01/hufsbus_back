package leesh.hufsbus.domain;

import lombok.*;

import java.io.Serializable;

@Getter
@AllArgsConstructor
@Builder
public class BusArrivalInfo {

    private String routeNo; // 버스 번호: 1117, 1303, 1005, 1150, 1500-2
    private int time; // 남은 예정 시간 (공공데이터의 predictTime1)
    private int location; // 몇 번째 전 정류장 (공공데이터의 locationNo1)
}
