package leesh.hufsbus.repository;

import java.time.LocalDateTime;
import java.util.List;
import leesh.hufsbus.domain.BusArrivalLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BusArrivalLogRepository extends JpaRepository<BusArrivalLog, Long> {
    List<BusArrivalLog> findAllByRouteNoAndArrivalTimeBetween(String routeNo, LocalDateTime start, LocalDateTime end);
    void deleteByArrivalTimeBefore(LocalDateTime time);
}
