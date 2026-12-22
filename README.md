# SchedulingSystem · Quartz schedule preview

I built a scheduling service to let different task types share a scheduling API while keeping their required fields separate. This Java 17 sample exercises two decisions from the service. Are all required values present? Which Quartz trigger represents the request?

## Run

With JDK 17 or 21 and Maven 3.9, run from the project root

    mvn test

The first run downloads public Maven packages. The tests construct real Quartz triggers in memory. They never start a worker, send messages or connect to a database.

## Example

A weekly task uses day 1 for Monday and time 09:30. Quartz numbers Sunday as 1, so the resulting expression is `0 30 09 ? * 2`. The test checks the translation directly. Another test supplies a blank subject and a missing recipient, verifying that validation reports both fields before attempting to parse an invalid schedule.

## Scope

- [SchedulePreview](src/main/java/com/scheduler/api/SchedulePreview.java) wraps the original buildTrigger and validateParameters methods. A small record and in-memory field definitions stand in for persistence.
- [JUnit tests](src/test/java/com/scheduler/api/SchedulePreviewTest.java) cover one-time, minute, hourly, weekly and cron schedules, malformed cron and incomplete task parameters.
- One-time timestamps use the JVM default time zone. Required-field validation checks presence and blank values only.

This is an isolated preview of the scheduling logic. The HTTP service, UI, database configuration, connection pools and job execution are outside this sample.
