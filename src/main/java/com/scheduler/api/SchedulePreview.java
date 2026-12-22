package com.scheduler.api;

import com.scheduler.api.entity.*;
import com.scheduler.api.exception.ParameterValidationException;
import org.quartz.*;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

/** Offline harness around the original trigger and validation methods. */
public final class SchedulePreview {
    public record Scheduling(ScheduleType getScheduleType, String getScheduleExpression,
                             LocalDateTime getScheduledAt, Integer getDayOfWeek, String getTimeOfDay) {}
    record Field(String getParameterName) {}
    static class DemoSchema {
        List<Field> findByTaskTypeAndRequired(TaskType type, boolean required) {
            return type == TaskType.LOG_TASK ? List.of(new Field("message"))
                    : List.of(new Field("to"), new Field("subject"));
        }
    }
    private final DemoSchema parameterSchemaRepository = new DemoSchema();

    public Trigger preview(Scheduling schedule, TaskType task, Map<String, Object> fields) {
        validateParameters(task, fields);
        return buildTrigger(schedule, "preview");
    }

    private Trigger buildTrigger(Scheduling scheduling, String jobId) {
        String triggerId = "trigger-" + jobId;

        return switch (scheduling.getScheduleType()) {
            case ONE_TIME -> {
                Date fireTime = scheduling.getScheduledAt() != null
                        ? Date.from(scheduling.getScheduledAt().atZone(ZoneId.systemDefault()).toInstant())
                        : new Date(System.currentTimeMillis() + 5000); // 5s from now as fallback
                yield TriggerBuilder.newTrigger()
                        .withIdentity(triggerId, "scheduling")
                        .startAt(fireTime)
                        .withSchedule(SimpleScheduleBuilder.simpleSchedule().withRepeatCount(0))
                        .build();
            }
            case RECURRING_MINUTES -> {
                int interval = Integer.parseInt(scheduling.getScheduleExpression());
                yield TriggerBuilder.newTrigger()
                        .withIdentity(triggerId, "scheduling")
                        .startNow()
                        .withSchedule(SimpleScheduleBuilder.simpleSchedule()
                                .withIntervalInMinutes(interval)
                                .repeatForever())
                        .build();
            }
            case RECURRING_HOURS -> {
                int interval = Integer.parseInt(scheduling.getScheduleExpression());
                yield TriggerBuilder.newTrigger()
                        .withIdentity(triggerId, "scheduling")
                        .startNow()
                        .withSchedule(SimpleScheduleBuilder.simpleSchedule()
                                .withIntervalInHours(interval)
                                .repeatForever())
                        .build();
            }
            case WEEKLY -> {
                // Build cron: "0 <min> <hour> ? * <dayOfWeek>"
                String[] timeParts = (scheduling.getTimeOfDay() != null ? scheduling.getTimeOfDay() : "09:00").split(":");
                String cron = String.format("0 %s %s ? * %d",
                        timeParts[1], timeParts[0], scheduling.getDayOfWeek() + 1); // Quartz DOW: 1=SUN
                yield TriggerBuilder.newTrigger()
                        .withIdentity(triggerId, "scheduling")
                        .withSchedule(CronScheduleBuilder.cronSchedule(cron))
                        .build();
            }
            case CRON -> TriggerBuilder.newTrigger()
                    .withIdentity(triggerId, "scheduling")
                    .withSchedule(CronScheduleBuilder.cronSchedule(scheduling.getScheduleExpression()))
                    .build();
        };
    }

    private void validateParameters(TaskType taskType, Map<String, Object> parameters) {
        List<String> requiredParams = parameterSchemaRepository
                .findByTaskTypeAndRequired(taskType, true)
                .stream()
                .map(p -> p.getParameterName())
                .collect(Collectors.toList());

        List<String> missing = requiredParams.stream()
                .filter(name -> parameters == null || !parameters.containsKey(name)
                        || parameters.get(name) == null
                        || parameters.get(name).toString().isBlank())
                .collect(Collectors.toList());

        if (!missing.isEmpty()) {
            throw new ParameterValidationException(missing);
        }
    }
}
