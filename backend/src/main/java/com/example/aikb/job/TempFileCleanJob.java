package com.example.aikb.job;

import com.example.aikb.job.service.JobMaintenanceService;
import org.apache.shardingsphere.elasticjob.api.ShardingContext;
import org.apache.shardingsphere.elasticjob.simple.job.SimpleJob;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class TempFileCleanJob implements SimpleJob {

    private static final Logger log = LoggerFactory.getLogger(TempFileCleanJob.class);

    private final JobMaintenanceService jobMaintenanceService;

    public TempFileCleanJob(JobMaintenanceService jobMaintenanceService) {
        this.jobMaintenanceService = jobMaintenanceService;
    }

    @Override
    public void execute(ShardingContext shardingContext) {
        int cleaned = jobMaintenanceService.cleanExpiredTempFiles();
        log.info("Temp file clean job finished, cleaned={}", cleaned);
    }
}
