package work.slhaf.config;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AiConfig {
    private String apikey = "";
    private String model = "";
    private String baseUrl = "";

    @Override
    public String toString() {
        return """
                AiConfig:
                    apikey: '%s'
                    model: '%s'
                """.formatted(apikey, model);
    }
}
