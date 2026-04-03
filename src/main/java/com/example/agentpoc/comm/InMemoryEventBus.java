package com.example.agentpoc.comm;

import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

@Component
public class InMemoryEventBus {

    private final Map<Class<?>, List<Consumer<Object>>> subscribers = new ConcurrentHashMap<>();
    private final ExecutorService executor = Executors.newCachedThreadPool();

    public <T> void subscribe(Class<T> eventType, Consumer<T> listener) {
        @SuppressWarnings("unchecked")
        Consumer<Object> adaptedListener = (Consumer<Object>) listener;
        subscribers
            .computeIfAbsent(eventType, key -> new CopyOnWriteArrayList<>())
            .add(adaptedListener);
    }

    public void publish(Object event) {
        var listeners = subscribers.get(event.getClass());
        if (listeners == null || listeners.isEmpty()) {
            return;
        }
        for (Consumer<Object> listener : listeners) {
            executor.submit(() -> listener.accept(event));
        }
    }

    @PreDestroy
    public void shutdown() {
        executor.shutdownNow();
    }
}
