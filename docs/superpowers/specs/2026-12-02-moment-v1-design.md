# Moment 1.0 Design

## Intent

Moment is a private, cross-device task and focus agent for one user. It reduces cognitive load by treating the current action, rather than the complete task list, as the primary interface.

## Product Contract

- A task requires only a title.
- Deterministic scheduling selects one current item.
- An active execution block takes precedence and is exclusive on the home screen.
- Active execution blocks may be left only through an explicit confirmation to view a temporary roaming result.
- Execution blocks cannot overlap or cross midnight in 1.0.
- Closing an execution block does not complete its task.
- Normal tasks are ordered by nearest deadline, then by oldest creation time.
- Roaming is user-triggered and draws only from pending, unscheduled roaming tasks.
- One system notification is sent when an execution block starts.
- The system is gentle: no red alarms, streak pressure, shame copy, or repeated nagging.

## Architecture

The implementation is a Vue 3 TypeScript PWA backed by a Spring Boot modular monolith and MySQL. Caddy serves the PWA, terminates HTTPS, and proxies `/api` and `/api/events` to Spring Boot. Spring Session JDBC persists login state.

The server is the source of truth. Clients refresh on SSE revisions, window focus, visibility changes, and execution-block boundaries. When offline, the PWA can display cached data and preserve a task draft, but writes require connectivity.

## Safety and Scope

Moment 1.0 is a single-owner system. It has no public registration, password recovery, collaboration, recurrence, projects, tags, subtasks, statistics, AI planning, history import, or offline write queue. Secrets are supplied through environment variables and never committed.

System notifications are best effort rather than alarm-clock precise. The application must remain correct if notification permission is denied or a push is delayed.
