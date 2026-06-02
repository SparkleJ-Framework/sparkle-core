package net.fokinatorr.sparkle.event.input;

import lombok.NonNull;
import net.fokinatorr.sparkle.phys2d.Point2D;
import net.fokinatorr.sparkle.stage.Stage;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/**
 * Base interface for events representing a mouse/cursor user input.
 */
public sealed interface MouseEvent extends InputEvent
        permits MouseEvent.MouseButtonEvent, MouseEvent.MouseCursorMovedEvent, MouseEvent.MouseScrolledEvent {

    /**
     * Returns the stage on which the event was done.
     * @return {@inheritDoc}
     */
    @Override
    Stage stage();

    /**
     * Returns the X coordinate on the stage where this event was performed. {@code 0} is leftmost coordinate.
     * @return the X coordinate
     */
    double x();

    /**
     * Returns the Y coordinate on the stage where this event was performed. {@code 0} is topmost coordinate.
     * @return the Y coordinate
     */
    double y();

    /**
     * Returns the position on the stage where this event was performed.
     * @return the position
     */
    default Point2D position() {
        return new Point2D(x(), y());
    }

    /**
     * Base interface for events representing a mouse button state (pressed/released) change.
     */
    non-sealed interface MouseButtonEvent extends MouseEvent {
        /**
         * Returns the mouse button which this event is related to.
         * @return the mouse button
         */
        MouseButton button();

        /**
         * Determines whether the mouse button was pressed at the moment when this event was fired.
         * @return {@code true} if the button is pressed, {@code false} otherwise
         */
        boolean isPressed();
    }

    // Generic events

    /**
     * This event is fired when a mouse button was pressed on a stage.
     * @param button the mouse button that was pressed
     * @param stage the stage on which the mouse button was pressed
     * @param x the X coordinate of the cursor when the mouse button was pressed
     * @param y the Y coordinate of the cursor when the mouse button was pressed
     */
    record MousePressedEvent(@NonNull MouseButton button, @NonNull Stage stage, double x, double y) implements MouseButtonEvent {
        /**
         * {@inheritDoc}
         * @return {@inheritDoc}
         */
        @Override
        public boolean isPressed() {
            return true;
        }
    }

    /**
     * This event is fired when a mouse button was released on a stage.
     * @param button the mouse button that was released
     * @param stage the stage on which the mouse button was released
     * @param x the X coordinate of the cursor when the mouse button was released
     * @param y the Y coordinate of the cursor when the mouse button was released
     */
    record MouseReleasedEvent(@NonNull MouseButton button, @NonNull Stage stage, double x, double y) implements MouseButtonEvent {
        /**
         * {@inheritDoc}
         * @return {@inheritDoc}
         */
        @Override
        public boolean isPressed() {
            return false;
        }
    }

    /**
     * This event is fired when mouse cursor was moved on a stage.
     * @param stage the stage on which the cursor was moved
     * @param oldX the old X coordinate of the cursor
     * @param oldY the old Y coordinate of the cursor
     * @param newX the new X coordinate of the cursor
     * @param newY the new Y coordinate of the cursor
     * @param pressedButtons the buttons that were pressed when the cursor was moved (immutable)
     */
    record MouseCursorMovedEvent(
            Stage stage,
            double oldX, double oldY,
            double newX, double newY,
            Set<MouseButton> pressedButtons
    ) implements MouseEvent {

        /**
         * Constructs a new {@code MouseCursorMovedEvent}.
         * @throws NullPointerException if any argument is {@code null}, or if {@code pressedButtons} contains {@code null}s
         */
        public MouseCursorMovedEvent {
            Objects.requireNonNull(stage, "stage");
            Objects.requireNonNull(pressedButtons, "pressed buttons");
            // null elements not allowed in an EnumSet
            pressedButtons = Collections.unmodifiableSet(EnumSet.copyOf(pressedButtons));
        }

        /**
         * Constructs a new {@code MouseCursorMovedEvent}.
         * @param stage the stage on which the mouse was moved
         * @param oldX the old X coordinate of the mouse
         * @param oldY the old Y coordinate of the mouse
         * @param newX the new X coordinate of the mouse
         * @param newY the new Y coordinate of the mouse
         * @param pressedButtons the buttons that were pressed when the mouse was moved
         * @throws NullPointerException if any argument is {@code null}, or if {@code pressedButtons} contains {@code null}s
         */
        public MouseCursorMovedEvent(Stage stage, double oldX, double oldY, double newX, double newY, MouseButton... pressedButtons) {
            this(stage, oldX, oldY, newX, newY,
                    // implicit null element check
                    Objects.requireNonNull(pressedButtons, "pressed buttons").length == 0
                            ? EnumSet.noneOf(MouseButton.class)
                            : EnumSet.of(pressedButtons[0], pressedButtons)
            );
        }

        /**
         * {@inheritDoc} For this event, it's equal to the new X coordinate.
         * @return {@inheritDoc}
         */
        @Override
        public double x() {
            return newX;
        }

        /**
         * {@inheritDoc} For this event, it's equal to the new Y coordinate.
         * @return {@inheritDoc}
         */
        @Override
        public double y() {
            return newY;
        }

        /**
         * Returns the difference between the new and the old X coordinate of the mouse.
         * @return delta movement along the X axis
         */
        public double deltaX() {
            return newX - oldX;
        }

        /**
         * Returns the difference between the new and the old Y coordinate of the mouse.
         * @return delta movement along the Y axis
         */
        public double deltaY() {
            return newY - oldY;
        }

        /**
         * Returns the old position of the mouse.
         * @return the old position
         */
        public Point2D oldPosition() {
            return new Point2D(oldX, oldY);
        }

        /**
         * Returns the new position of the mouse.
         * @return the new position
         */
        public Point2D newPosition() {
            return new Point2D(newX, newY);
        }

        @Override
        public Point2D position() {
            return newPosition();
        }

        /**
         * Returns the delta movement vector from the old position to the new one.
         * @return the delta movement vector
         * @see #deltaX()
         * @see #deltaY()
         */
        public Point2D deltaMovement() {
            return new Point2D(deltaX(), deltaY());
        }
    }

    /**
     * This event a fired when one of the mouse wheels were scrolled on a stage.
     * <p>Typically older mice have only a vertical scroll wheel; some modern mice have an additional horizontal one.
     * @param stage the stage on which the mouse was scrolled
     * @param x the X coordinate of the mouse cursor
     * @param y the Y coordinate of the mouse cursor
     * @param dx the horizontal scroll delta
     * @param dy the vertical scroll delta
     */
    record MouseScrolledEvent(
            @NonNull Stage stage,
            double x, double y,
            double dx, double dy
    ) implements MouseEvent {

        /**
         * Returns a vector representing total scroll delta.
         * @return the delta scroll in each direction
         */
        public Point2D deltaScroll() {
            return new Point2D(dx, dy);
        }
    }

    // Composite events
    
    /**
     * This event is fired when a mouse button was clicked on a stage, i.e. pressed and quickly released.
     * @param button the mouse button that was clicked
     * @param stage the stage on which the mouse button was clicked
     * @param x the X coordinate on which the mouse button was clicked
     * @param y the Y coordinate on which the mouse button was clicked
     */
    record MouseClickedEvent(@NonNull MouseButton button, @NonNull Stage stage, double x, double y) implements MouseButtonEvent {
        /**
         * {@inheritDoc}
         * @return {@inheritDoc}
         */
        @Override
        public boolean isPressed() {
            return false;
        }

    }
}
