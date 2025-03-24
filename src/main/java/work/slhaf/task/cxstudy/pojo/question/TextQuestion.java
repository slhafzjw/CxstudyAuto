package work.slhaf.task.cxstudy.pojo.question;

import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class TextQuestion extends Question{
    private String type = "简答题";
}
