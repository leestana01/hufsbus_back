package leesh.hufsbus.utils;

import leesh.hufsbus.domain.BusArrivalInfo;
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
public class PublicApiUtil {
    @Value("${publicData.encodedKey}")
    private String serviceKey;
    private final Map<String,String> routeMap;

    @Setter
    RestTemplate restTemplate = new RestTemplate();

    public PublicApiUtil(
            @Value("${busRoute.mapping}") String routeMapping
    ){
        this.routeMap = new HashMap<>();
        String[] tokens = routeMapping.split(",");
        for (String token: tokens){
            String [] pair = token.split(":");
            String routeId = pair[0].trim();
            String routeNo = pair[1].trim();
            this.routeMap.put(routeId, routeNo);
        }
    }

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
                .path("/6410000/busarrivalservice/getBusArrivalList")
                .queryParam("serviceKey", serviceKey)
                .queryParam("stationId", stationId)
                .build()
                .toString();
        return URI.create(uriString);
    }

    // 공공데이터 api 호출
    private String callPublicApi(URI publicApiUri) {
        log.info(publicApiUri.toString());
        try {
            ResponseEntity<String> resp = restTemplate.getForEntity(publicApiUri, String.class);
            if (resp.getBody().contains("SERVICE ERROR")){
                throw new Exception(publicApiUri.toString());
            }
            return resp.getBody();
        } catch (Exception e) {
            log.warn("공공데이터 API 서비스 에러 - url={}", e.toString());
            return "<response><msgBody></msgBody></response>";
        }
    }

    // XML 파싱
    private List<BusArrivalInfo> parseBusData(String xml) {
        if (xml == null || xml.isBlank()) {
            log.warn("XML이 비어있습니다.");
            return Collections.emptyList();
        }

        List<BusArrivalInfo> result = new ArrayList<>();
        String[] blocks = xml.split("<busArrivalList>");
        for (int i = 1; i < blocks.length; i++) {
            String block = blocks[i];
            block = block.substring(0, block.indexOf("</busArrivalList>")).trim();

            String routeId      = findTagValue(block, "routeId");
            String locationNo1  = findTagValue(block, "locationNo1");
            String predictTime1 = findTagValue(block, "predictTime1");

            String routeNo = routeMap.get(routeId);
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

    // 주어진 태그의 값 추출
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
