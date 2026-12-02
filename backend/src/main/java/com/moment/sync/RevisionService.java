package com.moment.sync;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class RevisionService {
    private final AtomicLong revision = new AtomicLong();
    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();

    public long current() {
        return revision.get();
    }

    public SseEmitter subscribe() {
        SseEmitter emitter = new SseEmitter(0L);
        emitters.add(emitter);
        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        emitter.onError(error -> emitters.remove(emitter));
        try {
            emitter.send(SseEmitter.event().name("revision").data(current()));
        } catch (Exception exception) {
            emitters.remove(emitter);
            safeComplete(emitter);
        }
        return emitter;
    }

    public void publish() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    publishNow();
                }
            });
            return;
        }
        publishNow();
    }

    private void publishNow() {
        long next = revision.incrementAndGet();
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event().name("revision").data(next));
            } catch (Exception exception) {
                safeComplete(emitter);
                emitters.remove(emitter);
            }
        }
    }

    private void safeComplete(SseEmitter emitter) {
        try {
            emitter.complete();
        } catch (RuntimeException ignored) {
            // The connection is already gone; there is nothing else to clean up.
        }
    }
}
