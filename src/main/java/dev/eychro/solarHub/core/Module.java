package dev.eychro.solarHub.core;

public interface Module {

    String getName();

    void enable();

    void disable();

    default void reload() {
        disable();
        enable();
    }
}
