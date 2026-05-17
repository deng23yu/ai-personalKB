package com.example.aikb.job;

import com.example.aikb.job.service.JobMaintenanceService;
import org.apache.shardingsphere.elasticjob.api.ShardingContext;
import org.apache.shardingsphere.elasticjob.simple.job.SimpleJob;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class StaleDocCompensateJob implements SimpleJob {

    private static final Logger log = LoggerFactory.getLogger(StaleDocCompensateJob.class);

    private final JobMaintenanceService jobMaintenanceService;

    public StaleDocCompensateJob(JobMaintenanceService jobMaintenanceService) {
        this.jobMaintenanceService = jobMaintenanceService;
    }

    @Override
    public void execute(ShardingContext shardingContext) {
        int submitted = jobMaintenanceService.compensateStaleDocuments();
        log.info("Stale document compensate job finished, submitted={}", submitted);
    }
}
