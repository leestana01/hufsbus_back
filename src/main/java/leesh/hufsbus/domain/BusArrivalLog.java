package leesh.hufsbus.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name="bus_arrival_log")
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BusArrivalLog {
    @Id
    private LocalDateTime arrivalTime; // 도착 시각

    private String stationName; // 파란지붕, 외대 도서관 등
    private String routeNo;     // 버스 노선 번호
}