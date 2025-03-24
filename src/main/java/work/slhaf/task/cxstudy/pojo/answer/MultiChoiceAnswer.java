package work.slhaf.task.cxstudy.pojo.answer;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
public class MultiChoiceAnswer extends Answer {
    private List<String> answers;
}
