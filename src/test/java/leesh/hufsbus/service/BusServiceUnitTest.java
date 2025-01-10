package leesh.hufsbus.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import leesh.hufsbus.domain.BusArrivalInfo;
import leesh.hufsbus.utils.PublicApiUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
public class BusServiceUnitTest {

    @Autowired
    private BusService busService;
    @MockitoBean
    private PublicApiUtil publicApiUtil;

    @Value("${busStation.downStationId}")
    private String DOWN_STATION_ID;
    @Value("${busStation.upStationId}")
    private String UP_STATION_ID;

    @Test
    @DisplayName("정류장 정보를 반환")
    void getStationInfoResponseTest() {
        // Given
        // 가짜 데이터 준비
        List<BusArrivalInfo> mockDownList = List.of(
                new BusArrivalInfo("1005", 1, 3),
                new BusArrivalInfo("1117", 2, 10)
        );
        List<BusArrivalInfo> mockUpList = List.of(
                new BusArrivalInfo("1303", 3, 2),
                new BusArrivalInfo("1150", 4, 8)
        );

        when(publicApiUtil.getPublicBusInfo(DOWN_STATION_ID)).thenReturn(mockDownList);
        when(publicApiUtil.getPublicBusInfo(UP_STATION_ID)).thenReturn(mockUpList);
        busService.updateBusInfo();

        // When
        Map<String, Object> result = busService.getStationInfo();

        // Then
//        result의 구조
//        {
//            "type" : "stationInfo",
//            "data" : [
//                { "type": "down", "routes": [...] },
//                { "type": "up",   "routes": [...] }
//            ]
//        }
        assertThat(result).isNotNull();
        assertThat(result.get("type")).isEqualTo("stationInfo");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> data = (List<Map<String, Object>>) result.get("data");

        assertThat(data).hasSize(2);

        validateRoutesStation(data, "down", List.of(
                Map.of("routeNo", "1005", "location", 3),
                Map.of("routeNo", "1117", "location", 10)
        ));


        validateRoutesStation(data, "up", List.of(
                Map.of("routeNo", "1303", "location", 2),
                Map.of("routeNo", "1150", "location", 8)
        ));


    }

    private void validateRoutesStation(List<Map<String, Object>> data, String type, List<Map<String, Object>> routes) {
        Map<String, Object> down = data.stream()
                .filter(m -> m.get("type").equals(type))
                .findFirst()
                .orElseGet(null);

        assertThat(down).isNotNull();
        assertThat(down.get("type")).isEqualTo(type);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> downRoutes = (List<Map<String, Object>>) down.get("routes");
        assertThat(downRoutes).containsAll(routes);
    }
}
