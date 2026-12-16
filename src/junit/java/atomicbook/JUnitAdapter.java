package atomicbook;

import org.junit.jupiter.api.Test;

/** Optional adapter when JUnit 5 standalone console jar is already available offline. */
public final class JUnitAdapter {
    @Test void referencePriceTime() { ReferenceTests.priceTime(); }
    @Test void referenceRestore() { ReferenceTests.restore(); }
    @Test void deterministicTear() { ReferenceTests.deterministicTear(); }
    @Test void matchingParity() { MatchingTests.randomizedParity(); }
    @Test void publicationWrap() { PublicationTests.overrun(); }
    @Test void publicationWriterStall() { PublicationTests.writerStall(); }
    @Test void publicationReaderStall() { PublicationTests.readerStall(); }
    @Test void protocolFaults() { ProtocolTests.seededFaults(); }
    @Test void slotModel() { ModelTests.slotMutants(); }
    @Test void recoveryModel() { ModelTests.recoveryMutants(); }
    @Test void omissionCorrection() { ProfilerTests.correction(); }
    @Test void smallMatrix() { ProfilerTests.smallMatrix(); }
}
