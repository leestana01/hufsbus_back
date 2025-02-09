package leesh.hufsbus.domain;

import java.util.List;
import java.util.Map;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "bus-route")
public class BusRoutesInfo {
    private List<String> buses;
    private Map<String, String> mapping;
    private Map<String, String> stations;
}