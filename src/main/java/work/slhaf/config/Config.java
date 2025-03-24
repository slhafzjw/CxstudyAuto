package work.slhaf.config;

import cn.hutool.json.JSONConfig;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FileUtils;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

@Data
@Slf4j
public class Config {
    private CxstudyConfig cxstudyConfig;
    private OcrConfig ocrConfig;
    private AiConfig aiConfig;

    private Config() {
    }

    public static Config load() throws IOException {
        File file = new File("./config.json");
        boolean configExists = checkConfigExists(file);

        if (!configExists) {
            generateConfig(file);
        }

        return loadFromFile(file);
    }

    private static void generateConfig(File file) throws IOException {
        Scanner sc = new Scanner(System.in);
        System.out.println("\r\n---------------\r\n");
        AiConfig aiConfig = new AiConfig();
        System.out.println("recording ai config:");
        System.out.print("apikey: ");
        aiConfig.setApikey(sc.nextLine());
        System.out.print("baseUrl: ");
        aiConfig.setBaseUrl(sc.nextLine());
        System.out.print("model: ");
        aiConfig.setModel(sc.nextLine());

        System.out.println("\r\n---------------\r\n");
        OcrConfig ocrConfig = new OcrConfig();
        System.out.println("recording ocr config:");
        System.out.print("accessKeyId: ");
        ocrConfig.setAccessKeyId(sc.nextLine());
        System.out.print("accessKeySecret: ");
        ocrConfig.setAccessKeySecret(sc.nextLine());

        System.out.println("\r\n---------------\r\n");
        CxstudyConfig studyConfig = new CxstudyConfig();
        System.out.println("recording study config:");
        System.out.print("phone: ");
        studyConfig.setPhone(sc.nextLine());
        System.out.print("password: ");
        studyConfig.setPassword(sc.nextLine());
        System.out.print("target: ");
        studyConfig.setTarget(sc.nextLine());

        System.out.println("\r\n---------------\r\n");
        Config config = new Config();
        config.cxstudyConfig = studyConfig;
        config.ocrConfig = ocrConfig;
        config.aiConfig = aiConfig;
        String configStr = JSONUtil.toJsonPrettyStr(config);
        System.out.println("this is your config file: \r\n" + configStr);

        System.out.println("press ENTER to generate config: ");
        sc.nextLine();

        file.createNewFile();
        FileUtils.writeStringToFile(file, configStr, StandardCharsets.UTF_8);
        System.out.println(" config generated");
    }

    private static Config loadFromFile(File file) throws IOException {
        return JSONUtil.toBean(FileUtils.readFileToString(file, StandardCharsets.UTF_8), Config.class);
    }

    private static boolean checkConfigExists(File file) {
        return file.exists();
    }
}
