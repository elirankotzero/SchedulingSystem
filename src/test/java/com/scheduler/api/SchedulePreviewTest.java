package com.scheduler.api;

import com.scheduler.api.SchedulePreview.Scheduling;
import com.scheduler.api.entity.*;
import com.scheduler.api.exception.ParameterValidationException;
import org.junit.jupiter.api.Test;
import org.quartz.*;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class SchedulePreviewTest {
    private final SchedulePreview service = new SchedulePreview();

    private Trigger plan(ScheduleType type, String expression) {
        return service.preview(new Scheduling(type, expression, null, 1, "09:30"),
                TaskType.LOG_TASK, Map.of("message", "demo"));
    }

    @Test void oneTimeUsesLocalZone() {
        var time = LocalDateTime.of(2035, 2, 1, 12, 0);
        var trigger = (SimpleTrigger) service.preview(new Scheduling(ScheduleType.ONE_TIME,
                null, time, null, null), TaskType.LOG_TASK, Map.of("message", "demo"));
        assertEquals(time.atZone(ZoneId.systemDefault()).toInstant(), trigger.getStartTime().toInstant());
        assertEquals(0, trigger.getRepeatCount());
    }

    @Test void minuteInterval() {
        assertEquals(900000, ((SimpleTrigger)plan(ScheduleType.RECURRING_MINUTES, "15")).getRepeatInterval());
    }

    @Test void hourlyInterval() {
        assertEquals(7200000, ((SimpleTrigger)plan(ScheduleType.RECURRING_HOURS, "2")).getRepeatInterval());
    }

    @Test void mondayMapsToQuartzDayTwo() {
        var trigger = (CronTrigger)plan(ScheduleType.WEEKLY, null);
        assertEquals("0 30 09 ? * 2", trigger.getCronExpression());
    }

    @Test void cronUsesProvidedExpression() {
        String expr = "0 0 12 * * ?";
        assertEquals(expr, ((CronTrigger)plan(ScheduleType.CRON, expr)).getCronExpression());
    }

    @Test void invalidCronFails() {
        assertThrows(RuntimeException.class, () -> plan(ScheduleType.CRON, "invalid"));
    }

    @Test void reportsAllMissingFieldsBeforeTriggerCreation() {
        var ex = assertThrows(ParameterValidationException.class, () ->
                service.preview(new Scheduling(ScheduleType.CRON, "invalid", null, null, null),
                        TaskType.EMAIL_TASK, Map.of("subject", " ")));
        assertEquals(List.of("to", "subject"), ex.getMissingParameters());
    }
}
