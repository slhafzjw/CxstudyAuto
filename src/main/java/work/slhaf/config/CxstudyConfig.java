package work.slhaf.config;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CxstudyConfig {
    private String phone = "";
    private String password = "";
    private String target = "";

    @Override
    public String toString() {
        return """
                CxstudyConfig:
                    phone: '%s'
                    password: '%s'
                    target: '%s'
                """.formatted(phone, password, target);
    }
}
