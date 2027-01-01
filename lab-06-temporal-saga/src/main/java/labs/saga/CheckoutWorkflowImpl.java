package labs.saga;

import io.temporal.activity.ActivityOptions;
import io.temporal.common.RetryOptions;
import io.temporal.workflow.Workflow;
import java.time.Duration;

/** Reserve, charge, hold, ship. Shipping is the pivot: once it succeeds there is nothing to undo. */
public class CheckoutWorkflowImpl implements CheckoutWorkflow {
    private final ShopActivities shop = Workflow.newActivityStub(ShopActivities.class,
            ActivityOptions.newBuilder()
                    .setStartToCloseTimeout(Duration.ofSeconds(5))
                    .setRetryOptions(RetryOptions.newBuilder()
                            .setInitialInterval(Duration.ofMillis(200))
                            .setBackoffCoefficient(2)
                            .setMaximumInterval(Duration.ofSeconds(2))
                            .build())
                    .build());

    @Override
    public String checkout(Order order) {
        // TODO (step 3): make this a saga. Create a Saga, register release before reserving and
        // refund before charging, and when an activity fails (ActivityFailure), compensate and
        // return "compensated". Until then a failed step fails the whole workflow and undoes nothing.
        shop.reserve(order.id(), order.sku(), order.quantity());
        shop.charge(order.id(), order.amountCents());

        Workflow.sleep(Duration.ofSeconds(order.holdSeconds()));   // fraud review: a durable timer

        shop.ship(order.id(), order.address());
        return "shipped";
    }
}
