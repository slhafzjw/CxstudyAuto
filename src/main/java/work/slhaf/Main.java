package work.slhaf;

import lombok.extern.slf4j.Slf4j;
import work.slhaf.config.Config;
import work.slhaf.task.CxstudyTask;
import work.slhaf.util.AiUtil;
import work.slhaf.util.OcrUtil;

import java.io.IOException;

@Slf4j
public class Main {

    public static void main(String[] args) throws InterruptedException, IOException {
        Config config = Config.load();
        if (config.isAiEnable()){
            AiUtil.load(config.getAiConfig());
            OcrUtil.load(config.getOcrConfig());
        }

        CxstudyTask cxstudyTask = CxstudyTask.initialize(config);
        cxstudyTask.run();
    }

}