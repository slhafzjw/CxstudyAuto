package work.slhaf.pojo.question;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
public class MultiChoiceQuestion extends Question {
    private String type = "多选题";
    private List<String> choices;
}
