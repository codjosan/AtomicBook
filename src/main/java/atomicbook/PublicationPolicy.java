package atomicbook;

public enum PublicationPolicy {
    /** On overrun jump to the next retained sequence and explicitly count skipped frames. */
    CONFLATE,
    /** On overrun permanently close the session and require explicit registration. */
    DISCONNECT
}
