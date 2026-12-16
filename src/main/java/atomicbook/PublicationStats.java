package atomicbook;

public record PublicationStats(long published, long delivered, long skipped,
                               long retries, long disconnects, long allocatedBytes) {
    public PublicationStats {
        if (published < 0 || delivered < 0 || skipped < 0 || retries < 0 ||
                disconnects < 0 || allocatedBytes < 0) throw new IllegalArgumentException();
    }
}
