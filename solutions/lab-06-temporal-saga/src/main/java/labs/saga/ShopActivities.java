package labs.saga;

import io.temporal.activity.ActivityInterface;

/** The steps that touch the outside world. Each one is safe to run more than once. */
@ActivityInterface
public interface ShopActivities {
    void reserve(String orderId, String sku, int quantity);

    void release(String orderId);

    void charge(String orderId, long amountCents);

    void refund(String orderId);

    void ship(String orderId, String address);
}
