package atomicbook;

/** A reader never returns a partly written frame. An empty poll is not a loss. */
public record PollResult(Status status, BookImage image, long skipped, long nextSequence) {
    public enum Status { FRAME, EMPTY, RETRY, DISCONNECTED }

    public PollResult {
        if (status == null || skipped < 0 || nextSequence < 1)
            throw new IllegalArgumentException("poll result");
        if ((status == Status.FRAME) != (image != null))
            throw new IllegalArgumentException("frame identity");
        if (image != null && nextSequence != image.sequence() + 1)
            throw new IllegalArgumentException("next sequence");
        if ((status == Status.EMPTY || status == Status.RETRY) && skipped != 0)
            throw new IllegalArgumentException("uncommitted skipped count");
    }
}
