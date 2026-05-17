package com.example.aikb.job.service;

import java.time.LocalDate;

public interface JobMaintenanceService {

    int retryFailedDocuments();

    int compensateStaleDocuments();

    int cleanExpiredTempFiles();

    int statDailyUsage(LocalDate statDate);
}
