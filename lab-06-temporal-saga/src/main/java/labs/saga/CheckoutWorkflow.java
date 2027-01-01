package labs.saga;

import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;

@WorkflowInterface
public interface CheckoutWorkflow {
    /** Returns "shipped" or "compensated". */
    @WorkflowMethod
    String checkout(Order order);
}
