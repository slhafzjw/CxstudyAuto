package work.slhaf.task.cxstudy.pojo.question;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
public class SingleChoiceQuestion extends Question {
    private String type = "单选题题";
    private List<String> choices;
}
