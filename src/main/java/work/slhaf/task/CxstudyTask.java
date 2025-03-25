package work.slhaf.task;

import cn.hutool.json.JSONUtil;
import io.github.bonigarcia.wdm.WebDriverManager;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import work.slhaf.config.Config;
import work.slhaf.exception.AiRequestException;
import work.slhaf.exception.AiResponseFormatException;
import work.slhaf.exception.OcrRequestException;
import work.slhaf.pojo.answer.Answer;
import work.slhaf.pojo.answer.MultiChoiceAnswer;
import work.slhaf.pojo.answer.SingleChoiceAnswer;
import work.slhaf.pojo.answer.TextAnswer;
import work.slhaf.pojo.question.MultiChoiceQuestion;
import work.slhaf.pojo.question.Question;
import work.slhaf.pojo.question.SingleChoiceQuestion;
import work.slhaf.pojo.question.TextQuestion;
import work.slhaf.util.AiUtil;
import work.slhaf.util.OcrUtil;

import java.io.File;
import java.io.FileNotFoundException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Getter
@Setter
public class CxstudyTask {

    private WebDriver driver;
    private Actions actions;
    private WebDriverWait wait;
    private JavascriptExecutor executor;
    private String phone;
    private String passwd;
    private String targetClassName;
    private boolean aiEnable;

    private CxstudyTask() {
    }

    public void run() throws InterruptedException {

        login();
        while (true) {
            try {
                switchPage();
                //登录、跳转页面
                Thread.sleep(2000);
                List<WebElement> toBeFinished = getTodoTasks();
                int chapterCount = 0;
                while (!toBeFinished.isEmpty()) {
                    //记录元素对应文本
                    toBeFinished.getFirst().click();
                    chapterCount++;
                    log.info("处理第{}节", chapterCount);
                    wait.until(ExpectedConditions.frameToBeAvailableAndSwitchToIt("iframe"));
                    int subTasksNum = driver.findElements(By.xpath(".//div[@class='ans-attach-ct']")).size();
                    log.info("发现{}个任务", subTasksNum);
                    for (int i = 0; i < subTasksNum; i++) {
                        //检测frame内部元素
                        //frame分为三层:
                        //  第一层：index: 6  保存所有含有内容的frame
                        //  第二层：index: i  视频层 i->prev_video_left
                        //  第三层：index: 0->newTestTitle, 2->fileBox
                        handleVideoTask(i);
                        if (aiEnable) {
                            handleTestTask(i);
                        }
                        handleDocTask(i);

                    }

                    driver.get(driver.getCurrentUrl());
                    driver.switchTo().defaultContent();
                    toBeFinished = getTodoTasks();
                }

                log.info("作答完毕!");
                driver.quit();
                break;
            }catch (AiRequestException | OcrRequestException e) {
                log.error(e.getMessage());
                driver.quit();
                break;
            }catch (WebDriverException e) {
                log.error("\r\n---------------\r\n");
                log.error(e.getLocalizedMessage());
                log.error("\r\n---------------\r\n");
                log.error("Something went wrong, will retry later..");
                driver.get("https://i.chaoxing.com/");
                Thread.sleep(5000);
                switchPage();

            }
        }
    }


    private void handleDocTask(int i) throws InterruptedException {
        try {
            driver.switchTo().frame(i).switchTo().frame(2);
            log.info("开始处理文档浏览...");
            long lastHeight = (long) executor.executeScript("return document.body.scrollHeight;");
            long currentHeight = 0;
            int step = 2000;
            while (currentHeight < lastHeight) {
                executor.executeScript("window.scrollBy(0, arguments[0]);", step);
                Thread.sleep(600);
                currentHeight = (long) executor.executeScript("return window.scrollY + window.innerHeight;");
                lastHeight = (long) executor.executeScript("return document.body.scrollHeight;");
            }
            log.info("文档浏览任务完成!");
        } catch (WebDriverException ignored) {
        } finally {
            driver.switchTo().defaultContent();
            wait.until(ExpectedConditions.frameToBeAvailableAndSwitchToIt("iframe"));
        }

    }

    private void handleTestTask(int i) {
        try {
            wait.until(ExpectedConditions.frameToBeAvailableAndSwitchToIt(i));
            wait.until(ExpectedConditions.frameToBeAvailableAndSwitchToIt(0));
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
                    handleSingleChoiceQuestion(question, questionTitle);
                    continue;
                } catch (WebDriverException ignored) {
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
                try {
                    //尝试获取复选框
                    //li role='checkbox'
                    question.findElement(By.xpath(".//li[@role='checkbox']"));
                    handleMultiChoiceQuestion(question, questionTitle);
                    continue;
                } catch (WebDriverException ignored) {
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
                try {
                    //尝试跳转到简答题输入框
                    driver.switchTo().frame("ueditor_0");

                    TextQuestion textQuestion = new TextQuestion();
                    textQuestion.setTitle(questionTitle);
                    Answer answer = getAnswer(textQuestion);
                    TextAnswer textAnswer = (TextAnswer) answer;
                    WebElement inputArea = driver.findElement(By.xpath(".//body[@contenteditable='true']"));
                    //输入答案，并检测是否正确输入
                    while (Objects.equals(inputArea.getText(), "")) {
                        inputArea.click();
                        inputArea.sendKeys(textAnswer.getAnswer());
                    }
                    driver.switchTo().parentFrame();
                    driver.switchTo().parentFrame();
                } catch (WebDriverException ignored) {
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
            }
            log.info("答题任务完成!");
            //点击提交按钮，等待并点击弹窗
            driver.findElement(By.xpath(".//a[@class='btnSubmit workBtnIndex']")).click();
            wait.until(ExpectedConditions.elementToBeClickable(By.xpath(".//a[@id='popok']"))).click();

        } catch (WebDriverException ignored) {
        } catch (FileNotFoundException e) {
            throw new RuntimeException(e);
        } finally {
            driver.switchTo().defaultContent();
            wait.until(ExpectedConditions.frameToBeAvailableAndSwitchToIt("iframe"));
        }
    }

    private void handleMultiChoiceQuestion(WebElement question, String questionTitle) throws InterruptedException {
        List<WebElement> choiceElements = question.findElements(By.xpath(".//li[@role='checkbox']"));
        MultiChoiceQuestion multiChoiceQuestion = new MultiChoiceQuestion();
        multiChoiceQuestion.setTitle(questionTitle);
        List<String> choices = getChoices(choiceElements);
        multiChoiceQuestion.setChoices(choices);
        Answer answer = getAnswer(multiChoiceQuestion);
        MultiChoiceAnswer multiChoiceAnswer = (MultiChoiceAnswer) answer;
        List<String> answers = multiChoiceAnswer.getAnswers();
        //输入答案，并检测是否正确输入
        String script = getCheckScript(question);
        while (Objects.equals(executor.executeScript(script), "")) {
            for (String answerContent : answers) {
                log.info("答案: {}", answerContent);
                String xpath = ".//span[@data='" + answerContent + "']";
                WebElement clickElement = question.findElement(By.xpath(xpath)).findElement(By.xpath("..")).findElement(By.xpath(".."));
                String check = clickElement.getDomAttribute("aria-checked");
//                question.findElement(By.xpath(xpath)).findElement(By.xpath("..")).findElement(By.xpath("..")).click();
                while (check == null || check.equals("false")) {
                    clickElement.click();
                    check = clickElement.getDomAttribute("aria-checked");
                }
            }
        }
    }

    private void handleSingleChoiceQuestion(WebElement question, String questionTitle) throws InterruptedException {
        List<WebElement> choiceElements = question.findElements(By.xpath(".//li[@role='radio']"));
        SingleChoiceQuestion singleChoiceQuestion = new SingleChoiceQuestion();
        singleChoiceQuestion.setTitle(questionTitle);
        List<String> choices = getChoices(choiceElements);
        singleChoiceQuestion.setChoices(choices);
        Answer primaryAnswer = getAnswer(singleChoiceQuestion);
        SingleChoiceAnswer answer = (SingleChoiceAnswer) primaryAnswer;
        String answerContent = answer.getAnswer();
        log.info("答案: {}", answerContent);
        if (choices.size() == 2) {
            answerContent = answerContent.equals("A") ? "true" : "false";
        }
        String xpath = ".//span[@data='" + answerContent + "']";
        //输入答案，并检测是否正确输入
        String script = getCheckScript(question);
        while (Objects.equals(executor.executeScript(script), "")) {
            question.findElement(By.xpath(xpath)).findElement(By.xpath("..")).findElement(By.xpath("..")).click();
        }
    }

    private String getCheckScript(WebElement question) {
        WebElement finalInputElement = question.findElement(By.xpath(".//input[@type='hidden']"));
        String id = finalInputElement.getDomAttribute("id");
        return "return document.getElementById('" + id + "').value;";
    }

    private List<String> getChoices(List<WebElement> choiceElements) {
        List<String> choices = new ArrayList<>();
        for (WebElement choiceElement : choiceElements) {
            String label = choiceElement.findElement(By.tagName("label")).getText();
            String content = choiceElement.findElement(By.tagName("a")).getText();
            choices.add(String.format("%s. %s", label, content));
        }
        return choices;
    }

    private Answer getAnswer(Question question) throws InterruptedException {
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

    private void handleVideoTask(int i) throws InterruptedException {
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

            int step = 50; // 每次移动步长

            while (true) {
                for (int j = 0; j < 20; j++) {
                    int offsetX = (int) (Math.random() * step) - step / 2;  // 随机左右移动
                    int offsetY = (int) (Math.random() * step) - step / 2;  // 随机上下移动
                    try {
                        actions.moveByOffset(offsetX, offsetY).perform();
                    }catch (Exception e) {
                        actions.moveToElement(video, startX, startY).perform();
                    }
                    Thread.sleep(200);
                }
                String currentTime = driver.findElement(By.xpath(".//span[@class='vjs-current-time-display']")).getText();
                if (currentTime.isEmpty()){
                    actions.moveToElement(video, startX, startY).perform();
                    currentTime = driver.findElement(By.xpath(".//span[@class='vjs-current-time-display']")).getText();
                }
                if (totalTime.equals("0:00") || totalTime.isEmpty()) {
                    totalTime = driver.findElement(By.xpath("//span[@class='vjs-duration-display']")).getText();
                } else if (currentTime.equals(totalTime)) {
                    break;
                }
                log.info(currentTime + "/" + totalTime);
                //恢复暂停
                try {
                    WebElement playingButton = driver.findElement(By.xpath(".//button[@class='vjs-play-control vjs-control vjs-button vjs-paused']"));
                    playingButton.click();
                } catch (WebDriverException ignored) {
                }
            }
            log.info("视频播放任务完成!");
        } catch (WebDriverException ignored) {
        } finally {
            driver.switchTo().defaultContent();
            wait.until(ExpectedConditions.frameToBeAvailableAndSwitchToIt("iframe"));
        }
    }

    private List<WebElement> getTodoTasks() {
        driver.switchTo().defaultContent();
        wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//div[@class='posCatalog_select']")));
        List<WebElement> toBeFinished = new ArrayList<>();
        for (WebElement webElement : driver.findElements(By.xpath("//div[@class='posCatalog_select']"))) {
            try {
                webElement.findElement(By.xpath(".//span[@class='orangeNew']"));
                toBeFinished.add(webElement);
            } catch (WebDriverException ignored) {
            }
        }
        log.info("获取到{}个任务", toBeFinished.size());
        return toBeFinished;
    }

    private void login() {
        log.info("登录中...");
        driver.get("https://i.chaoxing.com/");
        WebElement phoneInput = wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//input[@id='phone']")));
//        WebElement phoneInput = driver.findElement();
        phoneInput.sendKeys(phone);
        WebElement passwdInput = driver.findElement(By.xpath("//input[@id='pwd']"));
        passwdInput.sendKeys(passwd);
        WebElement submitInput = driver.findElement(By.xpath("//button[@id='loginBtn']"));
        submitInput.click();
        log.info("登录成功!");
    }

    private void switchPage() throws InterruptedException {
        log.info("跳转中...");
        System.out.println(driver.getTitle());
        Thread.sleep(5);
        try {
            wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//div[@name='课程']"))).click();
        }catch (TimeoutException e){
            driver.findElement(By.xpath("//div[@name='课程']")).click();
        }
        wait.until(ExpectedConditions.frameToBeAvailableAndSwitchToIt(0));
        String xpath = ".//span[@title='" + targetClassName + "']";
        String targetClassHref = wait.until(ExpectedConditions.elementToBeClickable(By.xpath(xpath))).findElement(By.xpath("..")).getDomAttribute("href");
        driver.get(targetClassHref);

        driver.findElement(By.xpath("//a[@title='章节']")).click();
        wait.until(ExpectedConditions.frameToBeAvailableAndSwitchToIt(0));
        wait.until(ExpectedConditions.elementToBeClickable(By.xpath(".//div[@role='link']"))).findElement(By.xpath("..")).click();
    }

    public static CxstudyTask initialize(Config config) {
        log.info("任务创建中...");

        WebDriverManager.firefoxdriver().clearDriverCache().setup();
        WebDriver driver = switch (config.getBrowser()) {
            case "firefox" -> config.isHeadless() ? new FirefoxDriver(new FirefoxOptions().addArguments("--headless")) : new FirefoxDriver();
            case "edge" ->config.isHeadless() ? new EdgeDriver(new EdgeOptions().addArguments("--headless")) : new EdgeDriver();
            case "chrome" ->config.isHeadless() ? new ChromeDriver(new ChromeOptions().addArguments("--headless")) : new ChromeDriver();
            default -> throw new IllegalStateException("不支持的浏览器驱动!: " + config.getBrowser());
        };
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(5));
        Actions actions = new Actions(driver);
        JavascriptExecutor executor = (JavascriptExecutor) driver;

        CxstudyTask cxstudyTask = getCxstudyTask(config, driver, wait, actions, executor);

        log.info("任务创建完毕!");
        return cxstudyTask;
    }

    private static CxstudyTask getCxstudyTask(Config config, WebDriver driver, WebDriverWait wait, Actions actions, JavascriptExecutor executor) {
        CxstudyTask cxstudyTask = new CxstudyTask();
        cxstudyTask.setDriver(driver);
        cxstudyTask.setWait(wait);
        cxstudyTask.setActions(actions);
        cxstudyTask.setExecutor(executor);

        cxstudyTask.setPhone(config.getCxstudyConfig().getPhone());
        cxstudyTask.setPasswd(config.getCxstudyConfig().getPassword());
        cxstudyTask.setTargetClassName(config.getCxstudyConfig().getTarget());

        cxstudyTask.setAiEnable(config.isAiEnable());
        return cxstudyTask;
    }
}
