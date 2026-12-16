package atomicbook;

public record RecoveryStats(long accepted, long duplicates, long gaps, long requests,
                            long installedSnapshots, long staleSnapshots, long invalidMessages,
                            long bufferEvictions, int buffered, int peakBuffered) {}
