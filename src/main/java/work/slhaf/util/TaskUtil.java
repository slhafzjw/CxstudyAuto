package work.slhaf.util;

import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import work.slhaf.config.Config;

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
}
