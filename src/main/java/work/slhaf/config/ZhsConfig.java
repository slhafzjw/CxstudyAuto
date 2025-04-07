package work.slhaf.config;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ZhsConfig {
    private String target = "";

    @Override
    public String toString() {
        return """
                ZshConfig:
                    target: %s
                """.formatted(target);
    }
}
