package com.example.bi.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * A task Process Manager can schedule. Process Manager offers every Spring bean implementing
 * {@link Runnable} in its "New process" dialog; this one only logs a line so there is something
 * to schedule right away. Replace it with real work, or add more classes like it.
 */
@Component
public class SampleProcessTask implements Runnable {

    private static final Logger log = LoggerFactory.getLogger(SampleProcessTask.class);

    @Override
    public void run() {
        log.info("SampleProcessTask ran");
    }
}
