package leesh.hufsbus.utils;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import leesh.hufsbus.domain.BusArrivalInfo;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.DefaultUriBuilderFactory;

import java.net.URI;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class PublicApiUtil {

    @Value("${public-data.encoded-key.main}")
    private String mainServiceKey;

    @Value("${public-data.encoded-key.sub}")
    private String subServiceKey;

    // 현재 사용중인 serviceKey (초기에는 main 사용)
    private String serviceKey;

    @Setter
    private RestTemplate restTemplate = new RestTemplate();

    @PostConstruct
    private void init() {
        serviceKey = mainServiceKey;
    }

    // 정류장의 버스 정도들(노선번호, 남은시간, 위치)을 가져옴
    public List<BusArrivalInfo> getPublicBusInfo(String stationId) {
        String json = callPublicApi(stationId);
        return parseJsonBusData(json);
    }

    // 공공 API 주소 획득
    private URI getPublicApiUri(String stationId){
        DefaultUriBuilderFactory builder = new DefaultUriBuilderFactory();
        builder.setEncodingMode(DefaultUriBuilderFactory.EncodingMode.VALUES_ONLY);

        String uriString = builder.builder()
                .scheme("http")
                .host("apis.data.go.kr")
                .path("/6410000/busarrivalservice/v2/getBusArrivalListv2")
                .queryParam("serviceKey", serviceKey)
                .queryParam("stationId", stationId)
                .build()
                .toString();
        return URI.create(uriString);
    }

    // 공공데이터 API 호출
    private String callPublicApi(String stationId) {
        URI publicApiUri = getPublicApiUri(stationId);
        try {
            ResponseEntity<String> resp = restTemplate.getForEntity(publicApiUri, String.class);
            String body = resp.getBody();
            if (body != null && body.contains("SERVICE ERROR")) {
                // 키 제한 에러인 경우
                if (body.contains("LIMITED_NUMBER_OF_SERVICE_REQUESTS_EXCEEDS_ERROR")) {
                    log.warn("[PublicApiUtil] 서비스 요청 제한 에러 발생. 현재 serviceKey: {}. 키를 전환 후 재시도합니다.", checkServiceKey(serviceKey));
                    switchServiceKey();
                    // 전환된 키로 URI 재생성 후 재시도
                    publicApiUri = getPublicApiUri(stationId);
                    resp = restTemplate.getForEntity(publicApiUri, String.class);
                    body = resp.getBody();
                } else if (body.contains("LIMITED_NUMBER_OF_SERVICE_REQUESTS_PER_SECOND_EXCEEDS_ERROR")) {
                    log.warn("[PublicApiUtil] 초당 서비스 요청 제한 에러 발생. 1초 대기 후 재시도합니다. stationId: {}", stationId);
                    Thread.sleep(1000);
                    resp = restTemplate.getForEntity(publicApiUri, String.class);
                    body = resp.getBody();
                } else {
                    throw new Exception("API SERVICE ERROR: " + publicApiUri);
                }
            }
            return body;
        } catch (Exception e) {
            log.warn("[PublicApiUtil] 공공데이터 API 호출 실패 - {}", e.getMessage());
            return "{\"response\":{\"msgBody\":{\"busArrivalList\":[]}}}";
        }
    }

    // JSON 파싱 -> BusArrivalInfo List 생성
    private List<BusArrivalInfo> parseJsonBusData(String json) {
        if (json == null || json.isBlank()) {
            log.warn("[PublicApiUtil] JSON 데이터가 비어있습니다.");
            return Collections.emptyList();
        }

        List<BusArrivalInfo> result = new ArrayList<>();
        ObjectMapper mapper = new ObjectMapper();
        try {
            JsonNode root = mapper.readTree(json);
            JsonNode busList = root.path("response").path("msgBody").path("busArrivalList");
            if (busList.isMissingNode() || !busList.isArray()) {
                log.warn("[PublicApiUtil] 버스 도착 정보 리스트가 존재하지 않습니다.");
                return result;
            }

            for (JsonNode node : busList) {
                String routeName = node.path("routeName").asText("").trim();
                String locationNo1 = node.path("locationNo1").asText("").trim();
                String predictTime1 = node.path("predictTime1").asText("").trim();

                if (routeName.isEmpty()) {
                    continue;
                }

                final int loc;
                final int time;
                try {
                    loc = Integer.parseInt(locationNo1);
                    time = Integer.parseInt(predictTime1);
                } catch (NumberFormatException e) {
                    continue;
                }

                BusArrivalInfo info = BusArrivalInfo.builder()
                        .routeNo(routeName)
                        .location(loc)
                        .time(time)
                        .build();
                result.add(info);
            }
        } catch (Exception e) {
            log.warn("[PublicApiUtil] JSON 파싱 중 에러 발생 - {}", e.getMessage());
            log.warn("[PublicApiUtil] JSON 데이터: {}", json);
        }
        return result;
    }

    private void switchServiceKey() {
        serviceKey = serviceKey.equals(mainServiceKey) ? subServiceKey : mainServiceKey;
        log.info("[PublicApiUtil] 새로운 serviceKey로 전환되었습니다: {}", checkServiceKey(serviceKey));
    }

    private String checkServiceKey(String serviceKey) {
        return serviceKey.equals(mainServiceKey) ? "main" : "sub";
    }
}