package com.zq.snowid.core;

import com.zq.snowid.dto.SnowflakeIdInfo;
import com.zq.snowid.enums.ClockBackwardPolicy;
import com.zq.snowid.exception.ClockBackwardException;
import com.zq.snowid.exception.InvalidBitsException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("SnowflakeIdGenerator 测试")
class SnowflakeIdGeneratorTest {
    
    private static final long EPOCH = 1577808000000L;
    private static final int TIMESTAMP_BITS = 41;
    private static final int WORKER_ID_BITS = 10;
    private static final int SEQUENCE_BITS = 12;
    private static final long WORKER_ID = 1L;
    
    private SnowflakeIdGenerator generator;
    
    @BeforeEach
    void setUp() {
        generator = new SnowflakeIdGenerator(
            EPOCH, TIMESTAMP_BITS, WORKER_ID_BITS, SEQUENCE_BITS,
            WORKER_ID, ClockBackwardPolicy.WAIT, 1000L, 100L
        );
    }
    
    @Test
    @DisplayName("测试ID生成 - 基本功能")
    void testGenerateId() {
        long id1 = generator.nextId();
        long id2 = generator.nextId();
        
        assertTrue(id1 > 0, "ID should be positive");
        assertTrue(id2 > id1, "IDs should be increasing");
    }
    
    @Test
    @DisplayName("测试ID解析 - 还原正确性")
    void testParseId() {
        long id = generator.nextId();
        SnowflakeIdInfo info = generator.parseId(id);
        
        assertEquals(id, info.getSnowflakeId());
        assertEquals(WORKER_ID, info.getWorkerId());
        assertEquals(TIMESTAMP_BITS, info.getTimestampBits());
        assertEquals(WORKER_ID_BITS, info.getWorkerIdBits());
        assertEquals(SEQUENCE_BITS, info.getSequenceBits());
        assertEquals(EPOCH, info.getEpoch());
        assertTrue(info.getTimestamp() > 0);
        assertTrue(info.getSequence() >= 0);
    }
    
    @Test
    @DisplayName("测试ID生成 - 唯一性（10000次）")
    void testIdUniqueness() {
        Set<Long> ids = new HashSet<>();
        int count = 10000;
        
        for (int i = 0; i < count; i++) {
            long id = generator.nextId();
            assertFalse(ids.contains(id), "Duplicate ID found: " + id);
            ids.add(id);
        }
        
        assertEquals(count, ids.size(), "All IDs should be unique");
    }
    
    @Test
    @DisplayName("测试ID生成 - 并发唯一性（10000次）")
    @Execution(ExecutionMode.CONCURRENT)
    void testConcurrentIdUniqueness() throws InterruptedException, ExecutionException {
        int threadCount = 100;
        int idsPerThread = 100;
        int totalIds = threadCount * idsPerThread;
        
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        Set<Long> allIds = ConcurrentHashMap.newKeySet();
        List<Future<?>> futures = new ArrayList<>();
        
        for (int i = 0; i < threadCount; i++) {
            futures.add(executor.submit(() -> {
                for (int j = 0; j < idsPerThread; j++) {
                    long id = generator.nextId();
                    allIds.add(id);
                }
            }));
        }
        
        for (Future<?> future : futures) {
            future.get();
        }
        
        executor.shutdown();
        
        assertEquals(totalIds, allIds.size(), "All concurrent IDs should be unique");
    }
    
    @Test
    @DisplayName("测试批量生成 - 连续性")
    void testBatchGenerationContinuity() {
        int batchSize = 100;
        List<Long> ids = generator.nextBatchIds(batchSize);
        
        assertEquals(batchSize, ids.size());
        
        for (int i = 1; i < ids.size(); i++) {
            assertTrue(ids.get(i) > ids.get(i - 1), 
                "ID " + ids.get(i) + " should be greater than " + ids.get(i - 1));
        }
        
        Set<Long> uniqueIds = new HashSet<>(ids);
        assertEquals(batchSize, uniqueIds.size(), "All batch IDs should be unique");
    }
    
    @Test
    @DisplayName("测试批量生成 - 数量限制")
    void testBatchGenerationLimit() {
        assertThrows(IllegalArgumentException.class, () -> generator.nextBatchIds(0));
        assertThrows(IllegalArgumentException.class, () -> generator.nextBatchIds(-1));
        assertThrows(IllegalArgumentException.class, () -> generator.nextBatchIds(1001));
        
        List<Long> ids = generator.nextBatchIds(1000);
        assertEquals(1000, ids.size());
    }
    
    @Test
    @DisplayName("测试位分配 - 自定义位分配")
    void testCustomBitAllocation() {
        int customTimestampBits = 42;
        int customWorkerIdBits = 8;
        int customSequenceBits = 13;
        
        SnowflakeIdGenerator customGenerator = new SnowflakeIdGenerator(
            EPOCH, customTimestampBits, customWorkerIdBits, customSequenceBits,
            5L, ClockBackwardPolicy.WAIT, 1000L, 100L
        );
        
        assertEquals(customTimestampBits, customGenerator.getTimestampBits());
        assertEquals(customWorkerIdBits, customGenerator.getWorkerIdBits());
        assertEquals(customSequenceBits, customGenerator.getSequenceBits());
        assertEquals((1L << customSequenceBits) - 1, customGenerator.getMaxSequence());
        
        long id = customGenerator.nextId();
        SnowflakeIdInfo info = customGenerator.parseId(id);
        
        assertEquals(5L, info.getWorkerId());
        assertEquals(customTimestampBits, info.getTimestampBits());
        assertEquals(customWorkerIdBits, info.getWorkerIdBits());
        assertEquals(customSequenceBits, info.getSequenceBits());
    }
    
    @Test
    @DisplayName("测试位分配 - 无效位分配")
    void testInvalidBitAllocation() {
        assertThrows(InvalidBitsException.class, () -> 
            new SnowflakeIdGenerator(EPOCH, 40, 10, 13, 1L, 
                ClockBackwardPolicy.WAIT, 1000L, 100L)
        );
        
        assertThrows(InvalidBitsException.class, () -> 
            new SnowflakeIdGenerator(EPOCH, 38, 10, 15, 1L, 
                ClockBackwardPolicy.WAIT, 1000L, 100L)
        );
        
        assertThrows(InvalidBitsException.class, () -> 
            new SnowflakeIdGenerator(EPOCH, 44, 10, 9, 1L, 
                ClockBackwardPolicy.WAIT, 1000L, 100L)
        );
        
        assertThrows(InvalidBitsException.class, () -> 
            new SnowflakeIdGenerator(EPOCH, 41, 4, 18, 1L, 
                ClockBackwardPolicy.WAIT, 1000L, 100L)
        );
        
        assertThrows(InvalidBitsException.class, () -> 
            new SnowflakeIdGenerator(EPOCH, 41, 13, 9, 1L, 
                ClockBackwardPolicy.WAIT, 1000L, 100L)
        );
    }
    
    @Test
    @DisplayName("测试workerId - 超出范围")
    void testInvalidWorkerId() {
        long maxWorkerId = (1L << WORKER_ID_BITS) - 1;
        
        assertThrows(InvalidBitsException.class, () -> 
            new SnowflakeIdGenerator(EPOCH, TIMESTAMP_BITS, WORKER_ID_BITS, SEQUENCE_BITS,
                maxWorkerId + 1, ClockBackwardPolicy.WAIT, 1000L, 100L)
        );
        
        assertThrows(InvalidBitsException.class, () -> 
            new SnowflakeIdGenerator(EPOCH, TIMESTAMP_BITS, WORKER_ID_BITS, SEQUENCE_BITS,
                -1L, ClockBackwardPolicy.WAIT, 1000L, 100L)
        );
    }
    
    @Test
    @DisplayName("测试时钟回拨 - REJECT策略")
    void testClockBackwardRejectPolicy() {
        SnowflakeIdGenerator rejectGenerator = new TestableSnowflakeIdGenerator(
            EPOCH, TIMESTAMP_BITS, WORKER_ID_BITS, SEQUENCE_BITS,
            WORKER_ID, ClockBackwardPolicy.REJECT, 1000L, 100L
        );
        
        TestableSnowflakeIdGenerator testableGenerator = (TestableSnowflakeIdGenerator) rejectGenerator;
        
        long id1 = testableGenerator.nextId();
        assertTrue(id1 > 0);
        
        testableGenerator.setMockTimestamp(testableGenerator.getLastTimestamp() - 100);
        
        assertThrows(ClockBackwardException.class, testableGenerator::nextId);
    }
    
    @Test
    @DisplayName("测试不同bizType生成器 - 独立序列")
    void testIndependentSequences() {
        SnowflakeIdGenerator generator1 = new SnowflakeIdGenerator(
            EPOCH, TIMESTAMP_BITS, WORKER_ID_BITS, SEQUENCE_BITS,
            1L, ClockBackwardPolicy.WAIT, 1000L, 100L
        );
        
        SnowflakeIdGenerator generator2 = new SnowflakeIdGenerator(
            EPOCH, TIMESTAMP_BITS, WORKER_ID_BITS, SEQUENCE_BITS,
            2L, ClockBackwardPolicy.WAIT, 1000L, 100L
        );
        
        long id1_1 = generator1.nextId();
        long id2_1 = generator2.nextId();
        long id1_2 = generator1.nextId();
        long id2_2 = generator2.nextId();
        
        SnowflakeIdInfo info1_1 = generator1.parseId(id1_1);
        SnowflakeIdInfo info2_1 = generator2.parseId(id2_1);
        
        assertEquals(1L, info1_1.getWorkerId());
        assertEquals(2L, info2_1.getWorkerId());
        
        SnowflakeIdInfo info1_2 = generator1.parseId(id1_2);
        SnowflakeIdInfo info2_2 = generator2.parseId(id2_2);
        
        assertTrue(info1_2.getSequence() >= info1_1.getSequence() || 
            info1_2.getTimestamp() > info1_1.getTimestamp(),
            "Generator 1 sequence should be independent");
        assertTrue(info2_2.getSequence() >= info2_1.getSequence() || 
            info2_2.getTimestamp() > info2_1.getTimestamp(),
            "Generator 2 sequence should be independent");
    }
    
    @Test
    @DisplayName("测试ID生成 - 大量ID生成性能")
    void testLargeScaleGeneration() {
        int count = 10000;
        long startTime = System.currentTimeMillis();
        
        for (int i = 0; i < count; i++) {
            generator.nextId();
        }
        
        long duration = System.currentTimeMillis() - startTime;
        System.out.printf("Generated %d IDs in %d ms (%.2f IDs/ms)%n", 
            count, duration, (double) count / duration);
        
        assertTrue(duration < 5000, "Should generate 10000 IDs quickly");
    }
    
    private static class TestableSnowflakeIdGenerator extends SnowflakeIdGenerator {
        
        private Long mockTimestamp;
        
        public TestableSnowflakeIdGenerator(long epoch, int timestampBits, int workerIdBits, 
                                              int sequenceBits, long workerId, 
                                              ClockBackwardPolicy clockBackwardPolicy,
                                              long maxWaitTimeMs, long maxClockBackwardThresholdMs) {
            super(epoch, timestampBits, workerIdBits, sequenceBits, workerId, 
                clockBackwardPolicy, maxWaitTimeMs, maxClockBackwardThresholdMs);
        }
        
        @Override
        protected long getCurrentTimestamp() {
            return mockTimestamp != null ? mockTimestamp : super.getCurrentTimestamp();
        }
        
        public void setMockTimestamp(Long timestamp) {
            this.mockTimestamp = timestamp;
        }
        
        public long getLastTimestamp() {
            return super.getLastTimestamp();
        }
    }
}
