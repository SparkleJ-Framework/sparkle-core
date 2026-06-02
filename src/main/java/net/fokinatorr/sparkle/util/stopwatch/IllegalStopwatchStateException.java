package net.fokinatorr.sparkle.util.stopwatch;

/**
 * Thrown when an operation cannot be performed because of the current stopwatch state
 */
public class IllegalStopwatchStateException extends IllegalStateException {

    @java.io.Serial
    private static final long serialVersionUID = -2522016967152973998L;


    private final Stopwatch.State current;
    private final Stopwatch.State required;

    /**
     * Creates a new {@code IllegalStopwatchStateException} with no reason and no required and current state specified.
     */
    public IllegalStopwatchStateException() {
        this("", null, null);
    }

    /**
     * Creates an {@code IllegalStopwatchStateException}.
     * @param reason the reason, or {@code null} if none
     * @param current the current stopwatch state, or {@code null} if unknown
     * @param required the required stopwatch state, or {@code null} if unknown or multiple
     */
    public IllegalStopwatchStateException(String reason, Stopwatch.State current, Stopwatch.State required) {
        super(reason);
        this.current = current;
        this.required = required;
    }

    @Override
    public String getMessage() {
        StringBuilder sb = new StringBuilder();
        if (required != null) {
            sb.append("Required state: State.").append(required).append(", ");
        }
        if (current != null) {
            //noinspection SpellCheckingInspection
            sb.append(sb.isEmpty() ? 'C' : 'c')
                    .append("urrent state: State.")
                    .append(required);
        }
        String reason = super.getMessage();
        if (reason != null && !reason.isBlank()) {
            if (!sb.isEmpty()) {
                sb.append("; detail reason: ");
            }
            sb.append(reason);
        }

        return new String(sb);
    }
}
