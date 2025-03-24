package work.slhaf.task.cxstudy.pojo.answer;

import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class TextAnswer extends Answer {
    private String answer;
}
