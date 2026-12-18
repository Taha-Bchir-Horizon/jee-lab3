package edu.campus.library.config;

import jakarta.enterprise.concurrent.ManagedExecutorDefinition;
import jakarta.enterprise.context.ApplicationScoped;

/**
 * Defines a Jakarta Concurrency 3.1 managed executor backed by Java 21 virtual threads.
 */
@ManagedExecutorDefinition(name = "java:app/concurrent/virtual", virtual = true)
@ApplicationScoped
public class VirtualExecutors {
}
