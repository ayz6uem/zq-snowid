package com.zq.snowid.exception;

public class ClockBackwardException extends RuntimeException {
    
    private final long backwardMs;
    
    public ClockBackwardException(long backwardMs) {
        super("Clock moved backward by " + backwardMs + " milliseconds");
        this.backwardMs = backwardMs;
    }
    
    public ClockBackwardException(String message, long backwardMs) {
        super(message);
        this.backwardMs = backwardMs;
    }
    
    public long getBackwardMs() {
        return backwardMs;
    }
}
