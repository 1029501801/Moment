package com.moment.web;

import com.moment.sync.RevisionService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
public class EventController {
    private final RevisionService revisions;

    public EventController(RevisionService revisions) {
        this.revisions = revisions;
    }

    @GetMapping(path = "/api/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    SseEmitter events() {
        return revisions.subscribe();
    }
}
