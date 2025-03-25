package work.slhaf.config;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OcrConfig {
    private String accessKeyId = "";
    private String accessKeySecret = "";

    @Override
    public String toString() {
        return """
                OcrConfig:
                    accessKeyId: '%s'
                    accessKeySecret: '%s'
                """.formatted(accessKeyId, accessKeySecret);
    }
}
