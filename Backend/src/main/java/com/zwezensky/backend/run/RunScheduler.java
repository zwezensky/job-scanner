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
     * Checks on every tick of run.cron (hourly by default) and runs only if today's
     * digest hasn't gone out, so a Mac that's asleep at any one time doesn't miss the day.
     */
    @Scheduled(cron = "${run.cron}", zone = "${digest.time-zone}")
    public void runDaily() {
        runService.runIfNotDoneToday();
    }
}
