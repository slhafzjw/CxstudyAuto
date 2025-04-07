package work.slhaf.util;

import cn.hutool.json.JSONUtil;
import io.github.bonigarcia.wdm.WebDriverManager;
import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import work.slhaf.config.Config;
import work.slhaf.exception.AiResponseFormatException;
import work.slhaf.pojo.answer.Answer;
import work.slhaf.pojo.answer.MultiChoiceAnswer;
import work.slhaf.pojo.answer.SingleChoiceAnswer;
import work.slhaf.pojo.answer.TextAnswer;
import work.slhaf.pojo.question.MultiChoiceQuestion;
import work.slhaf.pojo.question.Question;
import work.slhaf.pojo.question.SingleChoiceQuestion;
import work.slhaf.pojo.question.TextQuestion;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
public class TaskUtil {
    private TaskUtil() {}

    public static WebDriver initDriver(Config config) {
        return switch (config.getBrowser()) {
            case "firefox" -> {
                WebDriverManager.firefoxdriver().clearDriverCache().setup();
                yield config.isHeadless() ? new FirefoxDriver(new FirefoxOptions().addArguments("--headless")) : new FirefoxDriver();
            }
            case "edge" -> {
                WebDriverManager.edgedriver().clearDriverCache().setup();
                yield config.isHeadless() ? new EdgeDriver(new EdgeOptions().addArguments("--headless")) : new EdgeDriver();
            }
            case "chrome" -> {
                WebDriverManager.chromedriver().clearDriverCache().setup();
                yield config.isHeadless() ? new ChromeDriver(new ChromeOptions().addArguments("--headless")) : new ChromeDriver();
            }
            default -> throw new IllegalStateException("不支持的浏览器驱动!: " + config.getBrowser());
        };
    }

    public static Answer getAnswer(Question question) throws InterruptedException {
        Answer answer = null;
        int tryTimes = 0;
        while (tryTimes < 3) {
            try {
                String questionStr = JSONUtil.toJsonPrettyStr(question);
                String responseStr = AiUtil.runChat(questionStr);
                // 使用正则表达式提取Markdown代码块中的JSON内容
                String jsonPattern = "```[\\s\\S]*?\\n([\\s\\S]*?)\\n```";
                Pattern pattern = Pattern.compile(jsonPattern);
                Matcher matcher = pattern.matcher(responseStr);
                String jsonStr = "";
                if (matcher.find()) {
                    jsonStr = matcher.group(1).trim();
                }
                if (jsonStr.isEmpty()) {
                    throw new AiResponseFormatException("AI 回答格式不匹配: " + jsonStr);
                }
                if (question instanceof SingleChoiceQuestion) {
                    answer = JSONUtil.toBean(jsonStr, SingleChoiceAnswer.class);
                } else if (question instanceof MultiChoiceQuestion) {
                    answer = JSONUtil.toBean(jsonStr, MultiChoiceAnswer.class);
                } else if (question instanceof TextQuestion) {
                    answer = JSONUtil.toBean(jsonStr, TextAnswer.class);
                }
                break;
            } catch (AiResponseFormatException e) {
                log.warn(e.getLocalizedMessage());
                log.warn("3s后重试...");
                Thread.sleep(3000);
                tryTimes++;
            }
        }

        return answer;
    }

}
