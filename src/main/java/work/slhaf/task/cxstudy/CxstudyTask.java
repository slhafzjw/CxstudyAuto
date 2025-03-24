package work.slhaf.task.cxstudy;

import cn.hutool.json.JSONUtil;
import io.github.bonigarcia.wdm.WebDriverManager;
import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.*;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import work.slhaf.config.Config;
import work.slhaf.task.cxstudy.pojo.answer.Answer;
import work.slhaf.task.cxstudy.pojo.answer.MultiChoiceAnswer;
import work.slhaf.task.cxstudy.pojo.answer.SingleChoiceAnswer;
import work.slhaf.task.cxstudy.pojo.answer.TextAnswer;
import work.slhaf.task.cxstudy.pojo.question.MultiChoiceQuestion;
import work.slhaf.task.cxstudy.pojo.question.SingleChoiceQuestion;
import work.slhaf.task.cxstudy.pojo.question.Question;
import work.slhaf.task.cxstudy.pojo.question.TextQuestion;
import work.slhaf.util.AiUtil;
import work.slhaf.util.OcrUtil;

import java.io.File;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
public class CxstudyTask {

    static WebDriver driver;
    static Actions actions;
    static WebDriverWait wait;

    public static void run(Config config) throws InterruptedException {

        String phone = config.getCxstudyConfig().getPhone();
        String passwd = config.getCxstudyConfig().getPassword();
        String targetClassName = config.getCxstudyConfig().getTarget();

        while (true) {
            try {
                //注册driver
                initialize();

                //登录、跳转页面
                loginAndSwitch(phone, passwd, targetClassName);
                Thread.sleep(2000);

                List<WebElement> toBeFinished = getTodoTasks();
                int chapterCount = 0;
                while (!toBeFinished.isEmpty()) {
                    //记录元素对应文本
                    toBeFinished.getFirst().click();
                    chapterCount++;
                    log.info("处理第{}节", chapterCount);
//                    toBeFinished.get(14).click();
                    wait.until(ExpectedConditions.frameToBeAvailableAndSwitchToIt("iframe"));
                    int subTasksNum = driver.findElements(By.xpath(".//div[@class='ans-attach-ct']")).size();
                    for (int i = 0; i < subTasksNum; i++) {
                        //检测frame内部元素
                        //frame分为三层:
                        //  第一层：index: 6  保存所有含有内容的frame
                        //  第二层：index: i  视频层 i->prev_video_left
                        //  第三层：index: 0->newTestTitle, 2->fileBox
//                        int taskContainersNum = driver.findElements(By.xpath(".//div[@class='ans-attach-ct']")).size();
//                        log.info("发现{}个任务", taskContainersNum);
//                        for (int t = 0; t < taskContainersNum; t++) {
//                            handleVideoTask(i);
                        handleTestTask(i);
//                            handleDocTask(i);
//                        }

                    }

                    driver.get(driver.getCurrentUrl());
                    driver.switchTo().defaultContent();
                    toBeFinished = getTodoTasks();
                }

                driver.quit();
                break;
            } catch (Exception e) {
                log.error("\r\n---------------\r\n");
                log.error(e.getLocalizedMessage());
                log.error("\r\n---------------\r\n");
                driver.quit();
                log.error("Something went wrong, will retry later..");
                Thread.sleep(5000);
            }
        }
    }


    private static void handleDocTask(int i) {
        try {
            driver.switchTo().frame(i).switchTo().frame(2);
            log.info("开始处理文档浏览...");
            JavascriptExecutor js = (JavascriptExecutor) driver;
            long lastHeight = (long) js.executeScript("return document.body.scrollHeight;");
            long currentHeight = 0;
            int step = 2000;
            while (currentHeight < lastHeight) {
                js.executeScript("window.scrollBy(0, arguments[0]);", step);
                Thread.sleep(600);
                currentHeight = (long) js.executeScript("return window.scrollY + window.innerHeight;");
                lastHeight = (long) js.executeScript("return document.body.scrollHeight;");
            }
            log.info("文档浏览任务完成!");
        } catch (Exception ignored) {
        } finally {
            driver.switchTo().defaultContent();
            wait.until(ExpectedConditions.frameToBeAvailableAndSwitchToIt("iframe"));
        }

    }

    private static void handleTestTask(int i) {
        try {
            driver.switchTo().frame(i).switchTo().frame(0);
            wait.until(ExpectedConditions.elementToBeClickable(By.xpath(".//div[@class='singleQuesId']")));
            log.info("开始处理测验...");
            //所有题目元素
            List<WebElement> questions = driver.findElements(By.xpath(".//div[@class='singleQuesId']"));
            log.info("发现{}个题目...", questions.size());
            for (WebElement question : questions) {
                log.info("处理第{}个题目...", questions.indexOf(question));
                //获取题目截图，通过OCR获取题目信息
                WebElement questionTitleElement = question.findElement(By.xpath(".//div[@class='TiMu newTiMu']"));
                File screenshot = questionTitleElement.getScreenshotAs(OutputType.FILE);

                String questionTitle = OcrUtil.getContentOfImage(screenshot);
                log.info("题目信息: {}", questionTitle);
                try {
                    //尝试获取单选选项
                    //li role='radio'
                    question.findElement(By.xpath(".//li[@role='radio']"));
                    List<WebElement> choiceElements = question.findElements(By.xpath(".//li[@role='radio']"));
                    SingleChoiceQuestion singleChoiceQuestion = new SingleChoiceQuestion();
                    singleChoiceQuestion.setTitle(questionTitle);
                    List<String> choices = getChoices(choiceElements);
                    singleChoiceQuestion.setChoices(choices);
                    Answer primaryAnswer = getAnswer(singleChoiceQuestion);
                    SingleChoiceAnswer answer = (SingleChoiceAnswer) primaryAnswer;
                    String answerContent = answer.getAnswer();
                    log.info("答案: {}", answerContent);
                    String xpath = ".//span[@data='" + answerContent + "']";
                    question.findElement(By.xpath(xpath)).findElement(By.xpath("..")).findElement(By.xpath("..")).click();
                    continue;
                } catch (Exception ignored) {
                }
                try {
                    //尝试获取复选框
                    //li role='checkbox'
                    question.findElement(By.xpath(".//li[@role='checkbox']"));
                    List<WebElement> choiceElements = question.findElements(By.xpath(".//li[@role='checkbox']"));
                    MultiChoiceQuestion multiChoiceQuestion = new MultiChoiceQuestion();
                    multiChoiceQuestion.setTitle(questionTitle);
                    List<String> choices = getChoices(choiceElements);
                    multiChoiceQuestion.setChoices(choices);

                    continue;
                } catch (Exception ignored) {
                }
                try {
                    //尝试跳转到简答题输入框
                    driver.switchTo().frame("ueditor_0");
                    driver.findElement(By.tagName("p")).sendKeys("answer");

                    driver.switchTo().parentFrame();
                } catch (Exception ignored) {
                }
            }
            log.info("答题任务完成!");
        } catch (Exception ignored) {
        } finally {
            driver.switchTo().defaultContent();
            wait.until(ExpectedConditions.frameToBeAvailableAndSwitchToIt("iframe"));
        }
    }

    private static List<String> getChoices(List<WebElement> choiceElements) {
        List<String> choices = new ArrayList<>();
        for (WebElement choiceElement : choiceElements) {
            String label = choiceElement.findElement(By.tagName("label")).getText();
            String content = choiceElement.findElement(By.tagName("a")).getText();
            choices.add(String.format("%s. %s", label, content));
        }
        return choices;
    }

    private static Answer getAnswer(Question question) throws InterruptedException {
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
                    throw new Exception("AI 回答格式不匹配: " + jsonStr);
                }
                if (question instanceof SingleChoiceQuestion) {
                    answer = JSONUtil.toBean(jsonStr, SingleChoiceAnswer.class);
                } else if (question instanceof MultiChoiceQuestion) {
                    answer = JSONUtil.toBean(jsonStr, MultiChoiceAnswer.class);
                } else if (question instanceof TextQuestion) {
                    answer = JSONUtil.toBean(jsonStr, TextAnswer.class);
                }
                break;
            } catch (Exception e) {
                log.error(e.getLocalizedMessage());
                log.error("3s后重试...");
                Thread.sleep(3000);
                tryTimes++;
            }
        }

        return answer;
    }

    private static void handleVideoTask(int i) {
        try {
            driver.switchTo().frame(i);
            wait.until(ExpectedConditions.elementToBeClickable(By.xpath(".//div[@class='prev_video_left']")));
            log.info("开始处理视频播放...");
            WebElement play = wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//button[@class='vjs-big-play-button']")));
            Thread.sleep(2000);
            play.click();
            WebElement video = driver.findElement(By.id("video_html5_api"));
            //获取总时长
            String totalTime = driver.findElement(By.xpath("//span[@class='vjs-duration-display']")).getText();
            // 获取视频的位置信息
            Point location = video.getLocation();
            Dimension size = video.getSize();

            int videoX = location.getX();
            int videoY = location.getY();
            int videoWidth = size.getWidth();
            int videoHeight = size.getHeight();

            // 确定鼠标起始位置：进入视频区域
            int startX = videoX + videoWidth / 4;
            int startY = videoY + videoHeight / 4;
            actions.moveToElement(video, startX, startY).perform();
            Thread.sleep(500);

            int step = 10; // 每次移动步长

            while (true) {
                for (int j = 0; j < 20; j++) {
                    int offsetX = (int) (Math.random() * step) - step / 2;  // 随机左右移动
                    int offsetY = (int) (Math.random() * step) - step / 2;  // 随机上下移动
                    actions.moveByOffset(offsetX, offsetY).perform();
                    Thread.sleep(200);
                }
                String currentTime = driver.findElement(By.xpath(".//span[@class='vjs-current-time-display']")).getText();
                if (totalTime.equals("0:00") || totalTime.isEmpty()) {
                    totalTime = driver.findElement(By.xpath("//span[@class='vjs-duration-display']")).getText();
                } else if (currentTime.equals(totalTime)) {
                    log.info(totalTime);
                    break;
                }
                log.info(currentTime + "/" + totalTime);
                //恢复暂停
                try {
                    WebElement playingButton = driver.findElement(By.xpath(".//button[@class='vjs-play-control vjs-control vjs-button vjs-paused']"));
                    playingButton.click();
                } catch (Exception ignored) {
                }
            }
            log.info("视频播放任务完成!");
        } catch (Exception ignored) {
        } finally {
            driver.switchTo().defaultContent();
            wait.until(ExpectedConditions.frameToBeAvailableAndSwitchToIt("iframe"));
        }
    }

    private static List<WebElement> getTodoTasks() {
        driver.switchTo().defaultContent();
        wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//div[@class='posCatalog_select']")));
        List<WebElement> toBeFinished = new ArrayList<>();
        for (WebElement webElement : driver.findElements(By.xpath("//div[@class='posCatalog_select']"))) {
            try {
                webElement.findElement(By.xpath(".//span[@class='orangeNew']"));
                toBeFinished.add(webElement);
            } catch (Exception ignored) {
            }
        }
        log.info("获取到{}个任务", toBeFinished.size());
        return toBeFinished;
    }

    private static void loginAndSwitch(String phone, String passwd, String targetClassName) {
        log.info("登录中...");
        driver.get("https://i.chaoxing.com/");
        WebElement phoneInput = driver.findElement(By.xpath("//input[@id='phone']"));
        phoneInput.sendKeys(phone);
        WebElement passwdInput = driver.findElement(By.xpath("//input[@id='pwd']"));
        passwdInput.sendKeys(passwd);
        WebElement submitInput = driver.findElement(By.xpath("//button[@id='loginBtn']"));
        submitInput.click();

        wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//div[@name='课程']"))).click();
        wait.until(ExpectedConditions.frameToBeAvailableAndSwitchToIt(0));
        String xpath = ".//span[@title='" + targetClassName + "']";
        String targetClassHref = wait.until(ExpectedConditions.elementToBeClickable(By.xpath(xpath))).findElement(By.xpath("..")).getDomAttribute("href");
        driver.get(targetClassHref);

        driver.findElement(By.xpath("//a[@title='章节']")).click();
        wait.until(ExpectedConditions.frameToBeAvailableAndSwitchToIt(0));
        wait.until(ExpectedConditions.elementToBeClickable(By.xpath(".//div[@role='link']"))).findElement(By.xpath("..")).click();
        log.info("登录成功!");
    }

    private static void initialize() {
        WebDriverManager.firefoxdriver().setup();

        driver = new FirefoxDriver();
        actions = new Actions(driver);
        wait = new WebDriverWait(driver, Duration.ofSeconds(5));
        log.info("webdriver创建完毕!");
    }
}
