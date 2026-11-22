package com.example.bi.seed;

import static com.example.bi.Insights.PROCESS_NAME;
import static com.example.bi.Insights.PROCESS_SCHEDULE;

import com.appjars.processmanager.model.ProcessDto;
import com.appjars.processmanager.service.ProcessService;
import com.example.bi.report.WeeklySalesReportTask;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Registers the "Weekly sales report" process in Process Manager (every Monday at 08:00, enabled),
 * only when no process exists yet. Free mode allows one process, so this is the only one.
 */
@Component
@Order(30)
public class ProcessSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ProcessSeeder.class);

    private final ProcessService processService;

    public ProcessSeeder(ProcessService processService) {
        this.processService = processService;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            if (!processService.findAll().isEmpty()) {
                log.info("A process already exists, skipping '{}'", PROCESS_NAME);
                return;
            }
            ProcessDto process = new ProcessDto();
            process.setName(PROCESS_NAME);
            process.setSchedule(PROCESS_SCHEDULE);
            process.setJobQualifiedName(WeeklySalesReportTask.class.getName());
            Integer id = processService.save(process);
            // Saving with a schedule leaves the process PAUSED; resuming registers the cron trigger.
            ProcessDto saved = processService.findById(id).orElseThrow();
            processService.resumeProcess(saved);
            log.info("Registered process '{}' ({}), enabled", PROCESS_NAME, PROCESS_SCHEDULE);
        } catch (Exception e) {
            log.warn("Could not register the '{}' process", PROCESS_NAME, e);
        }
    }
}
