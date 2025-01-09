package leesh.hufsbus.utils;

import leesh.hufsbus.domain.BusArrivalInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.http.HttpMethod.GET;

@SpringBootTest
@ActiveProfiles("test")
class PublicApiUtilUnitTest {

    @Autowired
    private PublicApiUtil publicApiUtil;

    private final RestTemplate restTemplate = new RestTemplate();

    private MockRestServiceServer mockServer;

    @BeforeEach
    void setUp() {
        publicApiUtil.setRestTemplate(restTemplate);
        mockServer = MockRestServiceServer.createServer(restTemplate);
    }

    @Test
    @DisplayName("MockRestServiceServer를 사용하여 정류장 기반 정보 추출 테스트")
    void getPublicBusInfo_mockServerTest() {
        // Given
        String stationId = "12345";

        // XML 형식의 mock 응답
        String mockResponse = """
                <response><comMsgHeader/><msgHeader>
                <queryTime>2025-01-02 12:22:06.723</queryTime><resultCode>0</resultCode>
                <resultMessage>정상적으로 처리되었습니다.</resultMessage>
                </msgHeader><msgBody>
                <busArrivalList>
                    <flag>PASS</flag>
                    <locationNo1>6</locationNo1>
                    <predictTime1>8</predictTime1>
                    <routeId>200000120</routeId>
                </busArrivalList>
                <busArrivalList>
                    <flag>PASS</flag>
                    <locationNo1>5</locationNo1>
                    <predictTime1>6</predictTime1>
                    <routeId>200000104</routeId>
                </busArrivalList>
                </msgBody></response>
                """;

        mockServer.expect(once(),
                        requestTo("http://apis.data.go.kr/6410000/busarrivalservice/getBusArrivalList?serviceKey=mockServiceKey&stationId=12345"))
                .andExpect(method(GET))
                .andRespond(withSuccess(mockResponse, MediaType.APPLICATION_XML));

        // When
        List<BusArrivalInfo> busArrivalInfos = publicApiUtil.getPublicBusInfo(stationId);

        // Then
        assertThat(busArrivalInfos).isNotNull();
        assertThat(busArrivalInfos).hasSize(2);

        validateBusInfo(busArrivalInfos, "1117", 6, 8);
        validateBusInfo(busArrivalInfos, "1303", 5, 6);

        // mockServer 검증(기대한 호출이 모두 처리되었는지 확인)
        mockServer.verify();
    }

    private void validateBusInfo(List<BusArrivalInfo> busArrivalInfos, String routeNo, int expectedLocation, int expectedTime) {
        Optional<BusArrivalInfo> busInfo = busArrivalInfos.stream()
                .filter(info -> info.getRouteNo().equals(routeNo))
                .findFirst();
        assertThat(busInfo).isPresent();
        assertThat(busInfo.get().getLocation()).isEqualTo(expectedLocation);
        assertThat(busInfo.get().getTime()).isEqualTo(expectedTime);
    }
}