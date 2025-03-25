package work.slhaf.util;

import lombok.extern.slf4j.Slf4j;
import work.slhaf.chat.ChatClient;
import work.slhaf.chat.constant.Constant;
import work.slhaf.chat.pojo.ChatResponse;
import work.slhaf.chat.pojo.Message;
import work.slhaf.config.AiConfig;
import work.slhaf.exception.AiRequestException;

import java.util.ArrayList;
import java.util.List;

@Slf4j
public class AiUtil {
    private static ChatClient chatClient;
    private static final String PROMPT = """
            你是一个智能问卷系统助手。你将接收一个JSON格式的Question对象，需要根据Question的类型和内容，生成对应的Answer JSON，并将结果放入Markdown代码块中。
            
            Question JSON可能包含以下类型：
            1. 简答题（TextQuestion）：包含title字段和type字段
            2. 单选题（SingleChoiceQuestion）：包含title字段、type字段和choices字段
            3. 多选题（MultiChoiceQuestion）：包含title字段、type字段和choices字段
            
            请根据以下规则生成Answer JSON：
            1. 如果Question类型是"简答题"，生成TextAnswer对象，包含answer字段
            2. 如果Question类型是"单选题"，生成SingleChoiceAnswer对象，包含answer字段，且answer必须是choices中的一个选项
            3. 如果Question类型是"多选题"，生成MultiChoiceAnswer对象，包含answers字段，且answers必须是choices中的多个选项（至少选择一个）。注意：choices的格式为"A. 答案1"，"B. 答案2"等，你只需要返回选项字母（如"A"、"B"），不需要返回选项内容
            
            示例1：
            输入：
            {
              "title": "请描述你的工作经历",
              "type": "简答题"
            }
            输出：
            ```json
            {
              "answer": "我有5年Java开发经验，曾参与多个大型项目..."
            }
            ```
            
            示例2：
            输入：
            {
              "title": "你最喜欢的编程语言是？",
              "type": "单选题",
              "choices": ["A. Java", "B. Python", "C. C++"]
            }
            输出：
            ```json
            {
              "answer": "B"
            }
            ```
            
            示例3：
            输入：
            {
              "title": "你使用过哪些数据库？",
              "type": "多选题",
              "choices": ["A. MySQL", "B. MongoDB", "C. Redis"]
            }
            输出：
            ```json
            {
              "answers": ["A", "C"]
            }
            ```
            
            注意：两种选择题的选项内容（不包含序号）可能存在乱码，当输入的Question JSON为选择题时，你需要同时根据choices和title中的内容来确定正确选项，同时确保答案中选项数量符合题意。
            请根据接收到的Question JSON，生成对应的Answer JSON，并将结果放入Markdown代码块中。确保答案内容合理且符合问题要求。
            """;

    private AiUtil() {}

    public static void load(AiConfig config) {
        String apikey = config.getApikey();
        String model = config.getModel();
        String baseUrl = config.getBaseUrl();
        chatClient = new ChatClient(baseUrl, apikey, model);
    }

    public static String runChat(String message) {
        List<Message> messages = new ArrayList<>();
        Message system = new Message(Constant.Character.SYSTEM,PROMPT);
        messages.add(system);
        messages.add(new Message(Constant.Character.USER,message));
        ChatResponse chatResponse;
        try {
             chatResponse = chatClient.runChat(messages);
        }catch (Exception e) {
            log.error(e.getMessage());
            throw new AiRequestException("ai答题运行出错，请检查配置或者关闭ai答题");
        }
        return chatResponse.getMessage();
    }
}
