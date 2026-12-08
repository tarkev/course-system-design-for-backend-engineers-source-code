package labs.saga;

import io.temporal.activity.ActivityOptions;
import io.temporal.common.RetryOptions;
import io.temporal.failure.ActivityFailure;
import io.temporal.workflow.Saga;
import io.temporal.workflow.Workflow;
import java.time.Duration;

/**
 * "Version 2": a teammate moves the charge before the reservation. Deployed while version 1
 * executions are still running, it disagrees with their histories. Used in "Break it".
 */
public class ChargeFirstCheckoutWorkflowImpl implements CheckoutWorkflow {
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
            saga.addCompensation(shop::refund, order.id());
            shop.charge(order.id(), order.amountCents());

            saga.addCompensation(shop::release, order.id());
            shop.reserve(order.id(), order.sku(), order.quantity());

            Workflow.sleep(Duration.ofSeconds(order.holdSeconds()));

            shop.ship(order.id(), order.address());
            return "shipped";
        } catch (ActivityFailure e) {
            saga.compensate();
            return "compensated";
        }
    }
}
