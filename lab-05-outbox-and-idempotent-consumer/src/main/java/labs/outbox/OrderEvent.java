package labs.outbox;

import java.util.UUID;

/** "An order was placed", as plain text: eventId,orderId,amountCents. */
public record OrderEvent(UUID eventId, long orderId, long amountCents) {

    String encode() {
        return eventId + "," + orderId + "," + amountCents;
    }

    static OrderEvent decode(String value) {
        String[] p = value.split(",");
        return new OrderEvent(UUID.fromString(p[0]), Long.parseLong(p[1]), Long.parseLong(p[2]));
    }
}
