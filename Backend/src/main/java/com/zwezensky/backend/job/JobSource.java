package com.zwezensky.backend.job;

public enum JobSource {
    GREENHOUSE(true),
    LEVER(true),
    HIREBASE(false),
    ASHBY(true);

    private final boolean watchlistBoard;

    JobSource(boolean watchlistBoard) {
        this.watchlistBoard = watchlistBoard;
    }

    public boolean isWatchlistBoard() {
        return watchlistBoard;
    }
}
