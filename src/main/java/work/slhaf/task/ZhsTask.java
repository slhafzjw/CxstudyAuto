package work.slhaf.task;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.*;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import work.slhaf.config.Config;
import work.slhaf.exception.TargetClassNotFoundException;
import work.slhaf.exception.UnknownTaskPointException;
import work.slhaf.util.TaskUtil;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Data
public class ZhsTask {

    private WebDriver driver;
    private Actions actions;
    private WebDriverWait wait;
    private JavascriptExecutor executor;
    private String targetClassName;
    private boolean aiEnable;


    public void run() throws InterruptedException {
        login();
        while (true) {
            try {
                switchPage();
                List<WebElement> todoTasks = getTodoTasks();
                while (!todoTasks.isEmpty()) {
                    todoTasks.getFirst().click();
                    System.out.println();
                    try {
                        wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//div[@class='resources-list']")));
                    } catch (Exception e) {
                        driver.get(driver.getCurrentUrl());
                    }
                    HashMap<WebElement, String> todoTaskPoints = getTodoTaskPoints();
                    log.info("发现{}个任务点", todoTaskPoints.size());
                    AtomicInteger count = new AtomicInteger(0);
                    for (Map.Entry<WebElement, String> entry : todoTaskPoints.entrySet()) {
                        WebElement k = entry.getKey();
                        String v = entry.getValue();
                        count.incrementAndGet();
                        log.info("处理第{}个任务点", count.get());
                        switch (v) {
                            case "icon-box video" -> handleVideoTask(k);
                            case "icon-box baidu", "icon-box bzhan" -> handleWebTask(k);
                            case "icon-box book", "icon-box other", "icon-box img" -> handleDocTask(k);
                            default -> throw new UnknownTaskPointException("未设置处理策略的任务点类型: " + v);
                        }
                    }
                    driver.findElement(By.xpath("//img[@alt='back']")).click();
                    todoTasks = getTodoTasks();
                }
                log.info("任务完成!");
                driver.quit();
                break;
            } catch (WebDriverException e) {
                log.error("\r\n---------------\r\n");
                log.error(e.getLocalizedMessage());
                log.error("\r\n---------------\r\n");
                log.error("Something went wrong, will retry later..");
                driver.get("https://onlineweb.zhihuishu.com/onlinestuh5");
                Thread.sleep(5000);
            } catch (UnknownTaskPointException e) {
                log.error(e.getLocalizedMessage());
                driver.quit();
                break;
            }
        }
    }

    private void handleWebTask(WebElement task) throws InterruptedException {
        //记录当前句柄
        String primaryHandle = driver.getWindowHandle();
        task.click();
        Thread.sleep(1000);
        Set<String> handles = driver.getWindowHandles();
        handles.forEach(s -> {
            if (!s.equals(primaryHandle)) {
                driver.switchTo().window(s);
                driver.close();
            }
        });
        driver.switchTo().window(primaryHandle);
    }

    private void handleDocTask(WebElement task) throws InterruptedException {
        task.click();
        Thread.sleep(2000);
    }

    private void handleVideoTask(WebElement videoTask) throws InterruptedException {
        videoTask.click();
        log.info("处理视频播放任务...");
        Thread.sleep(2000);
        //模拟移动鼠标使元素显现
        actions.moveToElement(driver.findElement(By.xpath("//div[@class='video-progress']"))).perform();
        actions.moveByOffset(-10, -10).perform();

        //开启倍速
        try {
            driver.findElement(By.xpath("//div[@class='speedTab speedTab15']")).click();
        } catch (Exception ignored) {
        }
        String currentTime = "00:00:00";
        String duration = "00:00:00";
        while (true) {
            Thread.sleep(1000);
            actions.moveToElement(driver.findElement(By.xpath("//div[@class='video-progress']"))).perform();
            actions.moveByOffset(-10, -10).perform();

            try {
                currentTime = driver.findElement(By.xpath(".//span[@class='currentTime']")).getText();
                duration = driver.findElement(By.xpath(".//span[@class='duration']")).getText();
                WebElement playButton = driver.findElement(By.xpath("//div[@id='playButton']"));
                if (playButton.getDomAttribute("class").equals("playButton")) {
                    playButton.click();
                }
            } catch (Exception ignored) {
            }
            if (currentTime.equals("00:00:00")) {
                continue;
            } else {
                log.info("{}/{}", currentTime, duration);
            }
            if (currentTime.equals(duration)) {
                break;
            }
        }
        log.info("视频播放任务完成");


    }

    private HashMap<WebElement, String> getTodoTaskPoints() {
        HashMap<WebElement, String> todoTaskPoints = new HashMap<>();
        WebElement taskPointList = driver.findElement(By.xpath("//div[@class='resources-list']"));
        List<WebElement> totalTaskPoints = taskPointList.findElements(By.xpath(".//div[@class='resources-item']"));
        for (WebElement taskPoint : totalTaskPoints) {
            try {
                //如果找到完成标签，则直接进行下次循环
                taskPoint.findElement(By.xpath(".//div[@class='finished-icon']"));
                continue;
            } catch (Exception ignored) {
            }
            //根据div标签属于icon-box video还是icon-box baidu来确定处理策略，先放在hashmap中
            String classAttribute = taskPoint.findElement(By.xpath(".//div[contains(@class, 'icon-box')]")).getDomAttribute("class");
            todoTaskPoints.put(taskPoint, classAttribute);
        }
        return todoTaskPoints;
    }

    private List<WebElement> getTodoTasks() {
        List<WebElement> totalTasks;
        List<WebElement> todoTasks = new ArrayList<>();
        boolean pct = false;
        try {
            wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//div[@class='item-content']")));
            totalTasks = driver.findElements(By.xpath("//div[@class='item-content']"));
        } catch (TimeoutException ignored) {
            try {
                wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//div[@class='knowledge-point']")));
            } catch (TimeoutException e) {
                throw new TimeoutException();
            }
            pct = true;
            totalTasks = driver.findElements(By.xpath("//div[@class='knowledge-point']"));
        }
        for (WebElement task : totalTasks) {
            String progress;
            if (pct) {
                progress = task.findElement(By.xpath(".//div[@class='pct-text']")).getText();
            } else {
                progress = task.findElement(By.xpath(".//span[@class='progress-num']")).getText();
            }
            if (progress.equals("100%")) {
                continue;
            }
            todoTasks.add(task);
        }
        log.info("获取到{}个任务", todoTasks.size());
        return todoTasks;
    }

    private void switchPage() {
        log.info("跳转中...");
        wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//a[@class='courseName']")));
        List<WebElement> classes = driver.findElements(By.xpath("//a[@class='courseName']"));
        boolean flag = false;
        WebElement targetClass = null;
        for (WebElement aClass : classes) {
            if (aClass.getText().equals(targetClassName)) {
                targetClass = aClass;
                flag = true;
                break;
            }
        }
        if (!flag) {
            throw new TargetClassNotFoundException("未找到课程: " + targetClassName);
        }
        targetClass.click();
        System.out.println();
    }

    private void login() {
        log.info("登录中...");
        driver.get("https://onlineweb.zhihuishu.com/onlinestuh5");
        WebElement qqlogin = wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//a[@class='wall-icon wall-qq']")));
        qqlogin.click();
        wait.until(ExpectedConditions.frameToBeAvailableAndSwitchToIt("ptlogin_iframe"));
        driver.findElement(By.xpath("//a[@class='face']")).click();
        log.info("登录成功!");
    }

    public static ZhsTask initialize(Config config) {
        log.info("任务创建中...");
        WebDriver driver = TaskUtil.initDriver(config);
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(8));
        Actions actions = new Actions(driver);
        JavascriptExecutor executor = (JavascriptExecutor) driver;

        ZhsTask zhsTask = getZhsTask(config, driver, wait, actions, executor);
        return zhsTask;
    }

    private static ZhsTask getZhsTask(Config config, WebDriver driver, WebDriverWait wait, Actions actions, JavascriptExecutor executor) {
        ZhsTask zhsTask = new ZhsTask();
        zhsTask.setDriver(driver);
        zhsTask.setWait(wait);
        zhsTask.setActions(actions);
        zhsTask.setExecutor(executor);

        zhsTask.setTargetClassName(config.getZhsConfig().getTarget());

        zhsTask.setAiEnable(config.isAiEnable());
        return zhsTask;
    }
}
