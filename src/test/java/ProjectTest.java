import org.junit.Test;
import work.slhaf.config.Config;

import java.io.IOException;

public class ProjectTest {

//    @Test
    public void configTest() throws IOException {
        Config config = Config.load();
        System.out.println(config.toString());
    }
}
