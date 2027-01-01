package labs.slo;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

/** The endpoint the SLO covers. It calls inventory over HTTP, so a trace shows both. */
@RestController
public class CheckoutController {
    private final RestClient inventory = RestClient.create("http://localhost:8080");

    @GetMapping("/checkout")
    public Receipt checkout() {
        InventoryController.Stock stock = inventory.get().uri("/inventory/{sku}", "TICKET-1")
                .retrieve().body(InventoryController.Stock.class);
        return new Receipt("TICKET-1", stock.available() > 0 ? "confirmed" : "sold out");
    }

    public record Receipt(String sku, String status) {
    }
}
