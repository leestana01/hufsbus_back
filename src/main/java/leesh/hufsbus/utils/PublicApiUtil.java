package leesh.hufsbus.utils;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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

    @Value("${public-data.encoded-key}")
    private String serviceKey;

    @Setter
    private RestTemplate restTemplate = new RestTemplate();

    // 정류장의 버스 정도들(노선번호, 남은시간, 위치)을 가져옴
    public List<BusArrivalInfo> getPublicBusInfo(String stationId){
        URI publicApiUri = getPublicApiUri(stationId);
        String json = callPublicApi(publicApiUri);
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
    private String callPublicApi(URI publicApiUri) {
        try {
            ResponseEntity<String> resp = restTemplate.getForEntity(publicApiUri, String.class);
            if (resp.getBody() != null && resp.getBody().contains("SERVICE ERROR")){
                throw new Exception("공공데이터 API SERVICE ERROR: " + publicApiUri);
            }
            return resp.getBody();
        } catch (Exception e) {
            log.warn("공공데이터 API 실패 - {}", e.getMessage());
            return "{\"response\":{\"msgBody\":{\"busArrivalList\":[]}}}";
        }
    }

    // JSON 파싱 -> BusArrivalInfo List 생성
    private List<BusArrivalInfo> parseJsonBusData(String json) {
        if (json == null || json.isBlank()) {
            log.warn("JSON 데이터가 비어있습니다.");
            return Collections.emptyList();
        }

        List<BusArrivalInfo> result = new ArrayList<>();
        ObjectMapper mapper = new ObjectMapper();
        try {
            JsonNode root = mapper.readTree(json);
            JsonNode busList = root.path("response").path("msgBody").path("busArrivalList");
            if (busList.isMissingNode() || !busList.isArray()) {
                log.warn("버스 도착 정보 리스트가 존재하지 않습니다.");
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
            log.warn("JSON 파싱 중 에러 발생 - {}", e.getMessage());
        }
        return result;
    }
}