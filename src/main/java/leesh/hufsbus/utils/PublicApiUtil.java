package leesh.hufsbus.utils;

import leesh.hufsbus.domain.BusArrivalInfo;
import leesh.hufsbus.domain.BusRoutesInfo;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.DefaultUriBuilderFactory;

import java.net.URI;
import java.util.*;

@Slf4j
@Component
@RequiredArgsConstructor
public class PublicApiUtil {

    @Value("${public-data.encoded-key}")
    private String serviceKey;

    private final BusRoutesInfo busRoutesInfo;

    @Setter
    private RestTemplate restTemplate = new RestTemplate();

    // 정류장의 버스 정도들(노선번호, 남은시간, 위치)을 가져옴
    public List<BusArrivalInfo> getPublicBusInfo(String stationId){
        URI publicApiUri = getPublicApiUri(stationId);
        String xml = callPublicApi(publicApiUri);
        return parseBusData(xml);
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
                .queryParam("format", "xml")
                .build()
                .toString();
        return URI.create(uriString);
    }

    // 공공데이터 API 호출
    private String callPublicApi(URI publicApiUri) {
//        log.info("API 호출: {}", publicApiUri);
        try {
            ResponseEntity<String> resp = restTemplate.getForEntity(publicApiUri, String.class);
            if (resp.getBody() != null && resp.getBody().contains("SERVICE ERROR")){
                throw new Exception("공공데이터 API SERVICE ERROR: " + publicApiUri);
            }
            return resp.getBody();
        } catch (Exception e) {
            log.warn("공공데이터 API 실패 - {}", e.getMessage());
            return "<response><msgBody></msgBody></response>";
        }
    }

    // XML 파싱 -> BusArrivalInfo List
    private List<BusArrivalInfo> parseBusData(String xml) {
        if (xml == null || xml.isBlank()) {
            log.warn("XML이 비어있습니다.");
            return Collections.emptyList();
        }

        List<BusArrivalInfo> result = new ArrayList<>();
        String[] blocks = xml.split("<busArrivalList>");
        for (int i = 1; i < blocks.length; i++) {
            String block = blocks[i];
            if (!block.contains("</busArrivalList>")) {
                continue;
            }
            block = block.substring(0, block.indexOf("</busArrivalList>")).trim();

            String routeId      = findTagValue(block, "routeId");
            String locationNo1  = findTagValue(block, "locationNo1");
            String predictTime1 = findTagValue(block, "predictTime1");

            // routeId -> routeNo
            String routeNo = busRoutesInfo.getMapping().get(routeId);
            if (routeNo == null) {
                continue;
            }

            int loc = parseIntSafe(locationNo1);
            int time = parseIntSafe(predictTime1);

            BusArrivalInfo info = BusArrivalInfo.builder()
                    .routeNo(routeNo)
                    .location(loc)
                    .time(time)
                    .build();
            result.add(info);
        }
        return result;
    }

    // 특정 태그 값 찾기
    private String findTagValue(String block, String tagName) {
        String open = "<" + tagName + ">";
        String close = "</" + tagName + ">";
        if (block.contains(open) && block.contains(close)) {
            return block.substring(block.indexOf(open) + open.length(), block.indexOf(close)).trim();
        }
        return "";
    }

    private int parseIntSafe(String val) {
        try {
            return Integer.parseInt(val);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}