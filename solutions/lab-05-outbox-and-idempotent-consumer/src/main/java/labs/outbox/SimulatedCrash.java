package labs.outbox;

/** Stands in for the process dying at the worst moment: after the commit, before the send. */
public class SimulatedCrash extends RuntimeException {
    public SimulatedCrash() {
        super("simulated crash after commit");
    }
}
