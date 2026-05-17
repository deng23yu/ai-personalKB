package com.example.aikb.job;

import com.example.aikb.job.service.JobMaintenanceService;
import java.time.LocalDate;
import org.apache.shardingsphere.elasticjob.api.ShardingContext;
import org.apache.shardingsphere.elasticjob.simple.job.SimpleJob;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class DailyUsageStatJob implements SimpleJob {

    private static final Logger log = LoggerFactory.getLogger(DailyUsageStatJob.class);

    private final JobMaintenanceService jobMaintenanceService;

    public DailyUsageStatJob(JobMaintenanceService jobMaintenanceService) {
        this.jobMaintenanceService = jobMaintenanceService;
    }

    @Override
    public void execute(ShardingContext shardingContext) {
        LocalDate statDate = LocalDate.now().minusDays(1);
        int userCount = jobMaintenanceService.statDailyUsage(statDate);
        log.info("Daily usage stat job finished, statDate={}, userCount={}", statDate, userCount);
    }
}
