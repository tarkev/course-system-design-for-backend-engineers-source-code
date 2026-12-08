package labs.saga;

import io.temporal.activity.ActivityOptions;
import io.temporal.common.RetryOptions;
import io.temporal.failure.ActivityFailure;
import io.temporal.workflow.Saga;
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
        Saga saga = new Saga(new Saga.Options.Builder().build());
        try {
            saga.addCompensation(shop::release, order.id());   // registered first: see the lesson
            shop.reserve(order.id(), order.sku(), order.quantity());

            saga.addCompensation(shop::refund, order.id());
            shop.charge(order.id(), order.amountCents());

            Workflow.sleep(Duration.ofSeconds(order.holdSeconds()));   // fraud review: a durable timer

            shop.ship(order.id(), order.address());
            return "shipped";
        } catch (ActivityFailure e) {
            saga.compensate();                                   // refund, then release: reverse order
            return "compensated";
        }
    }
}
