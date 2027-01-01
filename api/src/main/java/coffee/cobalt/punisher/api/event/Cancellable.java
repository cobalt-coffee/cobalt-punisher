package coffee.cobalt.punisher.api.event;

/**
 * An event which may be canceled by a listener.
 */
public interface Cancellable {

    /**
     * Update the events cancellation status.
     * @param cancelled whether the event should be canceled.
     */
    void setCancelled(boolean cancelled);

    /**
     * @return The cancellation status of the event.
     */
    boolean isCancelled();
}
