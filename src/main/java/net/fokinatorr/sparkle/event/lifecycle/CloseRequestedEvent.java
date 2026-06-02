package net.fokinatorr.sparkle.event.lifecycle;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import net.fokinatorr.sparkle.event.AbstractCancellableEvent;
import net.fokinatorr.sparkle.event.lifecycle.StageStateChangeEvent.StopEvent;
import net.fokinatorr.sparkle.graphics.render.RenderingContext;
import net.fokinatorr.sparkle.graphics.render.surface.RenderingSurface;

import static lombok.AccessLevel.NONE;

/**
 * This event is fired every when a {@link RenderingContext} has been <b>implicitly</b> requested to close
 * (e.g. with the window's 'X' button or Alt+F4). Cancelling an instance of this event results
 * in the respective context not being closed.
 * <p>This event is fired before a {@link StopEvent}.
 * @see RenderingContext#setShouldClose()
 * @see RenderingSurface#shouldClose()
 */
@Value
@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor(access = NONE)
@RequiredArgsConstructor
public class CloseRequestedEvent extends AbstractCancellableEvent {

    /**
     * The context for which a close was requested.
     */
    RenderingContext context;
}
