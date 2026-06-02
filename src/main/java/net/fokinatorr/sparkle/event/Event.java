package net.fokinatorr.sparkle.event;

/**
 * Marker interface for all events, like starting or keyboard/mouse events.
 * <p>Events can also carry some useful info and are generally immutable. One
 * of the exceptions is the cancelled flag in {@link CancellableEvent}, which can be changed once.
 */
public interface Event {
}
