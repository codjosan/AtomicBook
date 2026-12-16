package atomicbook;

import java.util.List;

public record ProtocolReport(long finalSequence, long writerChecksum,
                             ChannelStats channel, List<Replica> replicas) {
    public record Replica(int reader, long sequence, long checksum, long auditedCommits,
                          RecoveryStats recovery, RecoveryReader.Status status) {}

    public ProtocolReport {
        replicas = List.copyOf(replicas);
    }

    public void verify(int expectedReaders) {
        if (replicas.size() != expectedReaders || !channel.reconciled())
            throw new AssertionError("protocol report conservation");
        for (Replica replica : replicas) {
            if (replica.sequence() != finalSequence || replica.checksum() != writerChecksum ||
                    replica.status() != RecoveryReader.Status.LIVE || replica.auditedCommits() == 0)
                throw new AssertionError("replica not verified: " + replica);
        }
    }
}
