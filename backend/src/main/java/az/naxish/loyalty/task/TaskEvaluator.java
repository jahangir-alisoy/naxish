package az.naxish.loyalty.task;

import az.naxish.loyalty.domain.TaskType;

import java.math.BigDecimal;

public interface TaskEvaluator {

    TaskType type();

    int progress(TaskWindow window, UserFacts facts, BigDecimal minOrderAmount);
}
