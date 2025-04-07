package work.slhaf.task;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.*;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import work.slhaf.config.Config;
import work.slhaf.exception.TargetClassNotFoundException;
import work.slhaf.exception.UnknownTaskPointException;
import work.slhaf.pojo.answer.MultiChoiceAnswer;
import work.slhaf.pojo.answer.SingleChoiceAnswer;
import work.slhaf.pojo.answer.TextAnswer;
import work.slhaf.pojo.question.MultiChoiceQuestion;
import work.slhaf.pojo.question.SingleChoiceQuestion;
import work.slhaf.pojo.question.TextQuestion;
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
                List<WebElement> todoLearningTasks = getTodoLearningTasks();
                handleTodoLearningTasks(todoLearningTasks);
                if (aiEnable) {
                    List<WebElement> todoTestTasks = getTodoTestTasks();
                    handleTodoTestTasks(todoTestTasks);
                }else {
                    log.info("AI答题未开启, 不处理测验任务");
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

    private void handleTodoTestTasks(List<WebElement> todoTestTasks) throws InterruptedException {
        log.info("开始处理测验任务...");
        while (!todoTestTasks.isEmpty()){
            todoTestTasks.getFirst().click();
            waitingTaskPageLoading();
            //跳转答题页面,并等待题目加载
            driver.findElement(By.xpath("//div[@class='practice-handle ZHIHUISHU_QZMD']")).click();
            while (true) {
                WebElement questionContent = wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//div[@class='questionContent']")));
                Thread.sleep(3000);
                //读取题目信息并获取答案
                String questionType = null;
                while (questionType == null) {
                    try {
                        questionType = questionContent.findElement(By.xpath(".//div[@class='questionTitle']")).getText().split(" ")[1];
                    }catch (ArrayIndexOutOfBoundsException ignored){
                        Thread.sleep(200);
                    }
                }
                String questionTitle = questionContent.findElement(By.xpath(".//div[@class='centent-pre']")).getText();
                switch (questionType) {
                    case "单选题", "判断题" -> {
                        SingleChoiceQuestion singleChoiceQuestion = new SingleChoiceQuestion();
                        singleChoiceQuestion.setTitle(questionTitle);
                        List<String> choices = new ArrayList<>();
                        List<WebElement> choiceElements = questionContent.findElements(By.xpath(".//li[@class='clearfix']"));
                        for (WebElement choiceElement : choiceElements) {
                            choices.add(choiceElement.getText());
                        }
                        singleChoiceQuestion.setChoices(choices);

                        handleSingleChoiceQuestion(singleChoiceQuestion, choiceElements);
                    }
                    case "多选题" -> {
                        MultiChoiceQuestion multiChoiceQuestion = new MultiChoiceQuestion();
                        multiChoiceQuestion.setTitle(questionTitle);
                        List<WebElement> choiceElements = questionContent.findElements(By.xpath(".//label[@class='el-checkbox']"));
                        List<String> choices = new ArrayList<>();
                        HashMap<String, WebElement> choiceElementsMap = new HashMap<>();
                        for (WebElement choiceElement : choiceElements) {
                            String choice = choiceElement.getText();
                            choices.add(choiceElement.getText());
                            choiceElementsMap.put(choice.substring(0, 1), choiceElement);
                        }
                        multiChoiceQuestion.setChoices(choices);

                        handleMultiChoiceQuestion(multiChoiceQuestion, choiceElementsMap);
                    }
                    default -> {
                        TextQuestion textQuestion = new TextQuestion();
                        textQuestion.setTitle(questionTitle);

                        handleTextQuestion(textQuestion);
                    }

                }
                //下一题或提交
                WebElement nextButton = driver.findElement(By.xpath("//span[contains(@class,'next-topic')]"));
                boolean hasNoNext = nextButton.getDomAttribute("class").contains("noNext");
                if (hasNoNext) {
                    driver.findElement(By.xpath("//span[contains(@class,'reviewDone')]")).click();
                    break;
                }else {
                    nextButton.click();
                }
            }
            //回到任务列表页面
            log.info("作答完毕");
            wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//div[@class='backup-icon']"))).click();
            wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//img[@alt='back']"))).click();
            //重新获取测验任务列表
            todoTestTasks = getTodoTestTasks();
        }
    }

    private void handleTextQuestion(TextQuestion textQuestion) throws InterruptedException {
        TextAnswer textAnswer = (TextAnswer) TaskUtil.getAnswer(textQuestion);
        String answer = textAnswer.getAnswer();
        driver.findElement(By.xpath("//input[@class='el-input__inner']")).sendKeys(answer);
    }

    private void handleMultiChoiceQuestion(MultiChoiceQuestion multiChoiceQuestion, HashMap<String,WebElement> choiceElementsMap) throws InterruptedException {
        MultiChoiceAnswer multiChoiceAnswer = (MultiChoiceAnswer) TaskUtil.getAnswer(multiChoiceQuestion);
        List<String> answers = multiChoiceAnswer.getAnswers();
        for (String answer : answers) {
            WebElement answerElement = choiceElementsMap.get(answer);
            while (answerElement.getDomAttribute("class").equals("el-checkbox")) {
                answerElement.click();
                Thread.sleep(300);
            }
        }

    }

    private void handleSingleChoiceQuestion(SingleChoiceQuestion singleChoiceQuestion, List<WebElement> choiceElements) throws InterruptedException {
        SingleChoiceAnswer singleChoiceAnswer = (SingleChoiceAnswer) TaskUtil.getAnswer(singleChoiceQuestion);
        String answer = singleChoiceAnswer.getAnswer();
        for (WebElement choiceElement : choiceElements) {
            if (choiceElement.getText().startsWith(answer)) {
                String checkedAttribute = choiceElement.findElement(By.xpath(".//i[contains(@class,'iconfont checkIcon fl')]")).getDomAttribute("class");
                while ("iconfont checkIcon fl".equals(checkedAttribute)) {
                    choiceElement.click();
                    Thread.sleep(300);
                    checkedAttribute = choiceElement.findElement(By.xpath(".//i[contains(@class,'iconfont checkIcon fl')]")).getDomAttribute("class");
                }
                break;
            }
        }
    }

    private void handleTodoLearningTasks(List<WebElement> todoLearningTasks) throws InterruptedException {
        log.info("开始处理学习任务...");
        while (!todoLearningTasks.isEmpty()) {
            todoLearningTasks.getFirst().click();
            waitingTaskPageLoading();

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
            todoLearningTasks = getTodoLearningTasks();
        }
    }

    private void waitingTaskPageLoading() {
        while (true) {
            try {
                wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//div[@class='resources-list']")));
                break;
            } catch (Exception e) {
                driver.get(driver.getCurrentUrl());
            }
        }
    }

    private List<WebElement> getTodoTestTasks() {
        log.info("获取测验任务...");
        //必须通过item-content定位元素, 但页面在默认情况下都是item-content
        wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//div[@class='item-content']")));
        List<WebElement> totalTasks = driver.findElements(By.xpath("//div[@class='item-content']"));
        List<WebElement> todoTasks = new ArrayList<>();
        for (WebElement task : totalTasks) {
            try{
                String progress = task.findElement(By.xpath(".//div[@class='el-progress__text']")).getText();
                if (progress.equals("0 %")){
                    todoTasks.add(task);
                }
            } catch (NoSuchElementException ignored) {
            }
        }
        log.info("获取到{}个测验任务", todoTasks.size());
        return todoTasks;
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

    private List<WebElement> getTodoLearningTasks() {
        log.info("获取学习任务...");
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
        log.info("获取到{}个学习任务", todoTasks.size());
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
