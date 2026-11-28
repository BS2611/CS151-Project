package cs151.model;

/**
 * The status of a {@link Goal}. The label is the text shown to the user and the text stored in the database / data file.
 */
public enum GoalStatus {
    NOT_STARTED("Not Started"),
    IN_PROGRESS("In Progress"),
    ON_HOLD("On Hold"),
    COMPLETED("Completed"),
    ABANDONED("Abandoned");

    private final String label;

    GoalStatus(String label) {
        this.label = label;
    }

    /** The text shown to the user (for example "In Progress"). */
    public String label() {
        return label;
    }

    /** Shows the label, so a ComboBox or a table cell displays it directly. */
    @Override
    public String toString() {
        return label;
    }

    /**
     * The progress (0-100) that the Goal Status chart shows for a goal with this status.
     * Not Started is always 0, Completed is always 100, In Progress is kept between 1 and 99, and On Hold /
     * Abandoned show the stored (latest / final) progress.
     *
     * @precondition storedProgress is the goal's stored progress
     * @postcondition the result is between 0 and 100
     */
    public int chartProgress(int storedProgress) {
        int stored = Math.max(0, Math.min(100, storedProgress));
        return switch (this) {
            case NOT_STARTED -> 0;
            case IN_PROGRESS -> Math.max(1, Math.min(99, stored));
            case COMPLETED -> 100;
            case ON_HOLD, ABANDONED -> stored;
        };
    }

    /** One line that explains to the user where the chart value comes from. */
    public String chartCaption() {
        return switch (this) {
            case NOT_STARTED -> "Not started yet, so nothing is completed.";
            case IN_PROGRESS -> "In progress: showing the current progress.";
            case ON_HOLD -> "On hold: showing the latest progress.";
            case COMPLETED -> "Completed: the goal is 100% done.";
            case ABANDONED -> "Abandoned: showing the final progress.";
        };
    }

    /**
     * Finds the constant with this label.
     *
     * @precondition label is one of the labels of this type
     * @throws PersistenceException if no constant has this label (damaged stored data)
     */
    public static GoalStatus fromLabel(String label) {
        for (GoalStatus value : values()) {
            if (value.label.equals(label)) {
                return value;
            }
        }
        throw new PersistenceException("Unknown GoalStatus value: " + label, null);
    }
}
