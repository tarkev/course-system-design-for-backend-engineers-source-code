package labs.saga;

import io.temporal.client.WorkflowClient;
import io.temporal.serviceclient.WorkflowServiceStubs;
import io.temporal.serviceclient.WorkflowServiceStubsOptions;
import io.temporal.worker.WorkerFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Polls the "checkout" task queue and runs workflow and activity code. */
public class Worker {
    static final String TASK_QUEUE = "checkout";
    private static final Logger log = LoggerFactory.getLogger(Worker.class);

    public static void main(String[] args) {
        WorkflowServiceStubs service = WorkflowServiceStubs.newServiceStubs(WorkflowServiceStubsOptions.newBuilder()
                .setTarget(Db.env("TEMPORAL_ADDRESS", "localhost:7233")).build());
        WorkerFactory factory = WorkerFactory.newInstance(WorkflowClient.newInstance(service));
        io.temporal.worker.Worker worker = factory.newWorker(TASK_QUEUE);

        String version = Db.env("WORKFLOW_VERSION", "v1");
        worker.registerWorkflowImplementationTypes(
                version.equals("v2") ? ChargeFirstCheckoutWorkflowImpl.class : CheckoutWorkflowImpl.class);
        double failRate = Double.parseDouble(Db.env("PAYMENT_FAIL_RATE", "0"));
        worker.registerActivitiesImplementations(new ShopActivitiesImpl(Db.connect(), failRate));

        factory.start();
        log.info("worker started: workflow {}, payment fail rate {}", version, failRate);
    }
}
