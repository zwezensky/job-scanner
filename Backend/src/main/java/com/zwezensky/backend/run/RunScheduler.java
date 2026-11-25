package com.zwezensky.backend.run;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class RunScheduler {

    private final RunService runService;

    public RunScheduler(RunService runService) {
        this.runService = runService;
    }

    /**
     * Checks on every tick of run.cron (every 15 minutes by default). Timers pause while
     * the Mac sleeps, so short ticks mean the first check after a wake comes soon.
     */
    @Scheduled(cron = "${run.cron}", zone = "${digest.time-zone}")
    public void runDaily() {
        runService.runIfNotDoneToday();
    }
}
