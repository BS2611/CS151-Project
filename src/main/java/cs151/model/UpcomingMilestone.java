package cs151.model;

/** A milestone that is due soon, together with the name and category of the goal it belongs to. */
public record UpcomingMilestone(Milestone milestone, String goalName, String goalCategory) {
}
