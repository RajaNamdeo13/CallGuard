package com.callguard.engine;

public final class ShardRouter {
    private final int workerCount;
    public ShardRouter(int workerCount) { this.workerCount = Math.max(1, workerCount); }
    public int shardFor(String callId) { return Math.floorMod(callId.hashCode(), workerCount); }
    public int workerCount() { return workerCount; }
}
