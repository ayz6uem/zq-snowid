package com.zq.snowid.core;

import com.zq.snowid.dto.SnowflakeIdInfo;
import com.zq.snowid.enums.ClockBackwardPolicy;
import com.zq.snowid.exception.ClockBackwardException;
import com.zq.snowid.exception.InvalidBitsException;
import com.zq.snowid.exception.SequenceOverflowException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public class SnowflakeIdGenerator {
    
    private static final Logger log = LoggerFactory.getLogger(SnowflakeIdGenerator.class);
    
    private static final int TOTAL_DATA_BITS = 63;
    
    private final long epoch;
    private final int timestampBits;
    private final int workerIdBits;
    private final int sequenceBits;
    
    private final long maxWorkerId;
    private final long maxSequence;
    
    private final long workerIdShift;
    private final long timestampShift;
    
    private final long workerId;
    private long sequence = 0L;
    private long lastTimestamp = -1L;
    
    private final ClockBackwardPolicy clockBackwardPolicy;
    private final long maxWaitTimeMs;
    private final long maxClockBackwardThresholdMs;
    
    private final Lock lock = new ReentrantLock();
    
    private long idsGeneratedTotal = 0L;
    
    public SnowflakeIdGenerator(long epoch, int timestampBits, int workerIdBits, int sequenceBits,
                                 long workerId, ClockBackwardPolicy clockBackwardPolicy,
                                 long maxWaitTimeMs, long maxClockBackwardThresholdMs) {
        
        validateBits(timestampBits, workerIdBits, sequenceBits);
        
        this.epoch = epoch;
        this.timestampBits = timestampBits;
        this.workerIdBits = workerIdBits;
        this.sequenceBits = sequenceBits;
        
        this.maxWorkerId = ~(-1L << workerIdBits);
        this.maxSequence = ~(-1L << sequenceBits);
        
        this.workerIdShift = sequenceBits;
        this.timestampShift = sequenceBits + workerIdBits;
        
        validateWorkerId(workerId);
        this.workerId = workerId;
        
        this.clockBackwardPolicy = clockBackwardPolicy;
        this.maxWaitTimeMs = maxWaitTimeMs;
        this.maxClockBackwardThresholdMs = maxClockBackwardThresholdMs;
        
        log.info("SnowflakeIdGenerator initialized: timestampBits={}, workerIdBits={}, sequenceBits={}, " +
                "workerId={}, maxWorkerId={}, maxSequence={}",
            timestampBits, workerIdBits, sequenceBits, workerId, maxWorkerId, maxSequence);
    }
    
    private void validateBits(int timestampBits, int workerIdBits, int sequenceBits) {
        if (timestampBits + workerIdBits + sequenceBits != TOTAL_DATA_BITS) {
            throw new InvalidBitsException(
                String.format("Total bits must be %d, but got %d (timestampBits=%d + workerIdBits=%d + sequenceBits=%d)",
                    TOTAL_DATA_BITS, timestampBits + workerIdBits + sequenceBits,
                    timestampBits, workerIdBits, sequenceBits)
            );
        }
        
        if (timestampBits < 39 || timestampBits > 43) {
            throw new InvalidBitsException("timestampBits must be between 39 and 43");
        }
        
        if (workerIdBits < 5 || workerIdBits > 12) {
            throw new InvalidBitsException("workerIdBits must be between 5 and 12");
        }
        
        if (sequenceBits < 10 || sequenceBits > 15) {
            throw new InvalidBitsException("sequenceBits must be between 10 and 15");
        }
    }
    
    private void validateWorkerId(long workerId) {
        if (workerId < 0 || workerId > maxWorkerId) {
            throw new InvalidBitsException(
                String.format("workerId must be between 0 and %d, but got %d", maxWorkerId, workerId)
            );
        }
    }
    
    public long nextId() {
        lock.lock();
        try {
            long currentTimestamp = getCurrentTimestamp();
            
            if (currentTimestamp < lastTimestamp) {
                currentTimestamp = handleClockBackward(currentTimestamp, lastTimestamp);
            }
            
            if (currentTimestamp == lastTimestamp) {
                sequence = (sequence + 1) & maxSequence;
                if (sequence == 0) {
                    currentTimestamp = waitUntilNextMillis(lastTimestamp);
                }
            } else {
                sequence = 0L;
            }
            
            lastTimestamp = currentTimestamp;
            idsGeneratedTotal++;
            
            return generateId(currentTimestamp, workerId, sequence);
        } finally {
            lock.unlock();
        }
    }
    
    public List<Long> nextBatchIds(int count) {
        if (count <= 0 || count > 1000) {
            throw new IllegalArgumentException("Count must be between 1 and 1000");
        }
        
        List<Long> ids = new ArrayList<>(count);
        lock.lock();
        try {
            for (int i = 0; i < count; i++) {
                ids.add(nextIdInternal());
            }
            return ids;
        } finally {
            lock.unlock();
        }
    }
    
    private long nextIdInternal() {
        long currentTimestamp = getCurrentTimestamp();
        
        if (currentTimestamp < lastTimestamp) {
            currentTimestamp = handleClockBackward(currentTimestamp, lastTimestamp);
        }
        
        if (currentTimestamp == lastTimestamp) {
            sequence = (sequence + 1) & maxSequence;
            if (sequence == 0) {
                currentTimestamp = waitUntilNextMillis(lastTimestamp);
            }
        } else {
            sequence = 0L;
        }
        
        lastTimestamp = currentTimestamp;
        idsGeneratedTotal++;
        
        return generateId(currentTimestamp, workerId, sequence);
    }
    
    private long handleClockBackward(long currentTimestamp, long lastTimestamp) {
        long backwardMs = lastTimestamp - currentTimestamp;
        
        log.warn("Clock moved backward by {} ms. Last timestamp: {}, Current timestamp: {}",
            backwardMs, lastTimestamp, currentTimestamp);
        
        switch (clockBackwardPolicy) {
            case REJECT:
                throw new ClockBackwardException(backwardMs);
                
            case WAIT:
                if (backwardMs <= maxClockBackwardThresholdMs) {
                    log.info("Waiting for clock to catch up. Backward: {} ms, Threshold: {} ms",
                        backwardMs, maxClockBackwardThresholdMs);
                    return waitUntilClockCatchUp(lastTimestamp);
                } else {
                    throw new ClockBackwardException(
                        String.format("Clock moved backward by %d ms, exceeding threshold %d ms",
                            backwardMs, maxClockBackwardThresholdMs),
                        backwardMs
                    );
                }
                
            case ADVANCED:
                if (backwardMs <= maxClockBackwardThresholdMs) {
                    log.info("Waiting for clock to catch up (advanced mode). Backward: {} ms", backwardMs);
                    return waitUntilClockCatchUp(lastTimestamp);
                } else {
                    log.warn("Clock moved backward significantly. Consider switching workerId. Backward: {} ms", backwardMs);
                    throw new ClockBackwardException(
                        String.format("Clock moved backward by %d ms, exceeding threshold %d ms. " +
                            "Consider using a different workerId for high availability.",
                            backwardMs, maxClockBackwardThresholdMs),
                        backwardMs
                    );
                }
                
            default:
                throw new ClockBackwardException(backwardMs);
        }
    }
    
    private long waitUntilClockCatchUp(long targetTimestamp) {
        long startTime = getCurrentTimestamp();
        long waitTime = 0;
        
        while (getCurrentTimestamp() < targetTimestamp && waitTime < maxWaitTimeMs) {
            try {
                Thread.sleep(1);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new ClockBackwardException("Interrupted while waiting for clock to catch up",
                    targetTimestamp - getCurrentTimestamp());
            }
            waitTime = getCurrentTimestamp() - startTime;
        }
        
        long currentTimestamp = getCurrentTimestamp();
        if (currentTimestamp < targetTimestamp) {
            throw new ClockBackwardException(
                String.format("Timeout waiting for clock to catch up. Waited %d ms, still backward %d ms",
                    waitTime, targetTimestamp - currentTimestamp),
                targetTimestamp - currentTimestamp
            );
        }
        
        return currentTimestamp;
    }
    
    private long waitUntilNextMillis(long lastTimestamp) {
        long currentTimestamp = getCurrentTimestamp();
        while (currentTimestamp <= lastTimestamp) {
            currentTimestamp = getCurrentTimestamp();
        }
        return currentTimestamp;
    }
    
    private long generateId(long timestamp, long workerId, long sequence) {
        long timestampDiff = timestamp - epoch;
        
        long maxTimestamp = ~(-1L << timestampBits);
        if (timestampDiff > maxTimestamp) {
            throw new SequenceOverflowException(
                String.format("Timestamp %d exceeds maximum value %d for %d bits",
                    timestampDiff, maxTimestamp, timestampBits)
            );
        }
        
        return ((timestampDiff) << timestampShift)
            | (workerId << workerIdShift)
            | sequence;
    }
    
    public SnowflakeIdInfo parseId(long id) {
        long sequence = id & maxSequence;
        long workerId = (id >> workerIdShift) & maxWorkerId;
        long timestampDiff = (id >> timestampShift) & (~(-1L << timestampBits));
        long timestamp = timestampDiff + epoch;
        
        return SnowflakeIdInfo.builder()
            .snowflakeId(id)
            .timestamp(timestamp)
            .workerId(workerId)
            .sequence(sequence)
            .timestampBits(timestampBits)
            .workerIdBits(workerIdBits)
            .sequenceBits(sequenceBits)
            .epoch(epoch)
            .build();
    }
    
    protected long getCurrentTimestamp() {
        return System.currentTimeMillis();
    }
    
    public long getLastTimestamp() {
        return lastTimestamp;
    }
    
    public long getLastSequence() {
        return sequence;
    }
    
    public long getIdsGeneratedTotal() {
        return idsGeneratedTotal;
    }
    
    public int getTimestampBits() {
        return timestampBits;
    }
    
    public int getWorkerIdBits() {
        return workerIdBits;
    }
    
    public int getSequenceBits() {
        return sequenceBits;
    }
    
    public long getWorkerId() {
        return workerId;
    }
    
    public long getMaxSequence() {
        return maxSequence;
    }
    
    public long getEpoch() {
        return epoch;
    }
}
