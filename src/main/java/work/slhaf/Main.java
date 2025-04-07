package work.slhaf;

import lombok.extern.slf4j.Slf4j;
import work.slhaf.config.Config;
import work.slhaf.task.CxstudyTask;
import work.slhaf.task.ZhsTask;
import work.slhaf.util.AiUtil;
import work.slhaf.util.OcrUtil;

import java.io.IOException;
import java.util.Scanner;

@Slf4j
public class Main {

    public static void main(String[] args) throws InterruptedException, IOException {
        Config config = Config.load();
        if (config.isAiEnable()) {
            AiUtil.load(config.getAiConfig());
            OcrUtil.load(config.getOcrConfig());
        }
        Scanner scanner = new Scanner(System.in);
        int target;
        String notice = """
                1. 学习通
                2. 智慧树
                """;
        System.out.println(notice);
        while (true) {
            System.out.print("选择目标平台(输入序号): ");
            target = scanner.nextInt();
            switch (target) {
                case 1:
                    CxstudyTask cxstudyTask = CxstudyTask.initialize(config);
                    cxstudyTask.run();
                    break;
                case 2:
                    ZhsTask zhsTask = ZhsTask.initialize(config);
                    zhsTask.run();
                    break;
                default:
                    log.info("输入目标平台对应的序号!");
                    continue;
            }
            break;
        }

    }

}