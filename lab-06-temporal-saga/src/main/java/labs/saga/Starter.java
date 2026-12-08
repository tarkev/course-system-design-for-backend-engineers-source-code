package labs.saga;

import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowFailedException;
import io.temporal.client.WorkflowOptions;
import io.temporal.serviceclient.WorkflowServiceStubs;
import io.temporal.serviceclient.WorkflowServiceStubsOptions;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;

/** Starts ORDERS checkouts at once and waits for every result. */
public class Starter {
    public static void main(String[] args) {
        int orders = Integer.parseInt(Db.env("ORDERS", "100"));
        int undeliverableEvery = Integer.parseInt(Db.env("UNDELIVERABLE_EVERY", "0"));
        int holdSeconds = Integer.parseInt(Db.env("HOLD_SECONDS", "0"));
        WorkflowServiceStubs service = WorkflowServiceStubs.newServiceStubs(WorkflowServiceStubsOptions.newBuilder()
                .setTarget(Db.env("TEMPORAL_ADDRESS", "localhost:7233")).build());
        WorkflowClient client = WorkflowClient.newInstance(service);

        String run = Long.toString(System.currentTimeMillis(), 36);
        long start = System.nanoTime();
        List<CompletableFuture<String>> results = new ArrayList<>();
        for (int i = 1; i <= orders; i++) {
            String id = "order-" + run + "-" + i;
            String address = undeliverableEvery > 0 && i % undeliverableEvery == 0 ? "nowhere" : "1 Main St";
            CheckoutWorkflow wf = client.newWorkflowStub(CheckoutWorkflow.class, WorkflowOptions.newBuilder()
                    .setTaskQueue(Worker.TASK_QUEUE).setWorkflowId(id).build());
            results.add(WorkflowClient.execute(wf::checkout, new Order(id, "TICKET-1", 1, 2500, address, holdSeconds)));
        }
        System.out.printf("started %d checkouts (run %s)%n", orders, run);

        Map<String, Integer> outcomes = new TreeMap<>();
        for (CompletableFuture<String> r : results) {
            String outcome;
            try {
                outcome = r.join();
            } catch (Exception e) {
                outcome = e.getCause() instanceof WorkflowFailedException ? "failed" : "error";
            }
            outcomes.merge(outcome, 1, Integer::sum);
        }
        System.out.printf("results %s in %.1f s%n", outcomes, (System.nanoTime() - start) / 1e9);
        service.shutdown();
    }
}
