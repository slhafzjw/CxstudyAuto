package work.slhaf;

import lombok.extern.slf4j.Slf4j;
import work.slhaf.config.Config;
import work.slhaf.task.cxstudy.CxstudyTask;
import work.slhaf.util.AiUtil;
import work.slhaf.util.OcrUtil;

import java.io.IOException;

@Slf4j
public class Main {

    public static void main(String[] args) throws InterruptedException, IOException {
        Config config = Config.load();
        AiUtil.load(config);
        OcrUtil.load(config);
        CxstudyTask.run(config);
    }

}