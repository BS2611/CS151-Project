package cs151.model;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Tests of the data behind the Dashboard and the Goal Status chart. */
class DashboardReportTest extends BackendTestBase {

    // ---------------- chart value of every status (the rule of the Goal Status window)

    @Test
    void notStartedAlwaysShowsZero() {
        assertEquals(0, GoalStatus.NOT_STARTED.chartProgress(0));
        assertEquals(0, GoalStatus.NOT_STARTED.chartProgress(40)); // even if a stored value is left over
    }

    @Test
    void inProgressShowsOneToNinetyNine() {
        assertEquals(1, GoalStatus.IN_PROGRESS.chartProgress(0));
        assertEquals(1, GoalStatus.IN_PROGRESS.chartProgress(1));
        assertEquals(55, GoalStatus.IN_PROGRESS.chartProgress(55));
        assertEquals(99, GoalStatus.IN_PROGRESS.chartProgress(99));
        assertEquals(99, GoalStatus.IN_PROGRESS.chartProgress(100));
    }

    @Test
    void onHoldShowsTheLatestProgress() {
        assertEquals(0, GoalStatus.ON_HOLD.chartProgress(0));
        assertEquals(35, GoalStatus.ON_HOLD.chartProgress(35));
        assertEquals(100, GoalStatus.ON_HOLD.chartProgress(100));
    }

    @Test
    void completedAlwaysShowsHundred() {
        assertEquals(100, GoalStatus.COMPLETED.chartProgress(100));
        assertEquals(100, GoalStatus.COMPLETED.chartProgress(60));
    }

    @Test
    void abandonedShowsTheFinalProgress() {
        assertEquals(0, GoalStatus.ABANDONED.chartProgress(0));
        assertEquals(20, GoalStatus.ABANDONED.chartProgress(20));
    }

    @Test
    void chartProgressStaysBetweenZeroAndHundred() {
        for (GoalStatus status : GoalStatus.values()) {
            for (int stored : new int[]{-10, 0, 1, 50, 99, 100, 250}) {
                int value = status.chartProgress(stored);
                assertTrue(value >= 0 && value <= 100, status + " with " + stored + " gave " + value);
            }
        }
    }

    @Test
    void everyStatusHasAChartCaption() {
        for (GoalStatus status : GoalStatus.values()) {
            assertFalse(status.chartCaption().isBlank());
        }
    }

    // ---------------- goals in the table

    @Test
    void goalsComeSortedByTargetDateAscending() {
        planner.createGoal("Later", "d", GoalCategory.CAREER, today.plusDays(90));
        planner.createGoal("Soon", "d", GoalCategory.HEALTH, today.plusDays(10));
        planner.createGoal("Middle", "d", GoalCategory.OTHER, today.plusDays(40));

        List<Goal> goals = planner.getAllGoals();

        assertEquals(List.of("Soon", "Middle", "Later"), goals.stream().map(Goal::getName).toList());
    }

    // ---------------- upcoming milestones

    @Test
    void upcomingMilestonesAreOpenDueInTheWindowAndSortedByDate() {
        Goal goal = newGoal("Goal A");
        planner.createMilestone(goal.getId(), "In 7 days", today.plusDays(7), MilestoneStatus.NOT_STARTED);
        planner.createMilestone(goal.getId(), "Today", today, MilestoneStatus.IN_PROGRESS);
        planner.createMilestone(goal.getId(), "Last day", today.plusDays(14), MilestoneStatus.NOT_STARTED);
        planner.createMilestone(goal.getId(), "Too far", today.plusDays(15), MilestoneStatus.NOT_STARTED);
        planner.createMilestone(goal.getId(), "Done", today.plusDays(3), MilestoneStatus.COMPLETED);
        planner.createMilestone(goal.getId(), "Skipped", today.plusDays(4), MilestoneStatus.SKIPPED);

        List<UpcomingMilestone> upcoming = planner.getUpcomingMilestones(14);

        assertEquals(List.of("Today", "In 7 days", "Last day"),
                upcoming.stream().map(u -> u.milestone().getMilestoneName()).toList());
        assertEquals("Goal A", upcoming.get(0).goalName());
        assertEquals("Academic", upcoming.get(0).goalCategory());
    }

    @Test
    void upcomingMilestonesOfAShorterWindowAreFewer() {
        Goal goal = newGoal("Goal A");
        planner.createMilestone(goal.getId(), "In 3 days", today.plusDays(3), MilestoneStatus.NOT_STARTED);
        planner.createMilestone(goal.getId(), "In 10 days", today.plusDays(10), MilestoneStatus.NOT_STARTED);

        assertEquals(1, planner.getUpcomingMilestones(7).size());
        assertEquals(2, planner.getUpcomingMilestones(14).size());
    }

    @Test
    void upcomingMilestonesAreEmptyWithoutGoals() {
        assertTrue(planner.getUpcomingMilestones(14).isEmpty());
    }

    // ---------------- numbers of the summary cards

    @Test
    void statusSummaryListsAllFiveStatuses() {
        planner.createGoal("A", "d", GoalCategory.ACADEMIC, today.plusDays(5), GoalStatus.IN_PROGRESS, 40);
        planner.createGoal("B", "d", GoalCategory.CAREER, today.plusDays(6), GoalStatus.COMPLETED, 100);

        Map<String, Integer> summary = planner.getStatusSummary();

        assertEquals(List.of("Not Started", "In Progress", "On Hold", "Completed", "Abandoned"),
                List.copyOf(summary.keySet()));
        assertEquals(1, summary.get("In Progress"));
        assertEquals(1, summary.get("Completed"));
        assertEquals(0, summary.get("On Hold"));
    }

    @Test
    void overallSummaryCountsActiveAndCompletedGoals() {
        planner.createGoal("A", "d", GoalCategory.ACADEMIC, today.plusDays(5), GoalStatus.IN_PROGRESS, 40);
        planner.createGoal("B", "d", GoalCategory.CAREER, today.plusDays(6), GoalStatus.COMPLETED, 100);
        planner.createGoal("C", "d", GoalCategory.HEALTH, today.plusDays(7), GoalStatus.ABANDONED, 10);
        planner.createGoal("D", "d", GoalCategory.OTHER, today.plusDays(8), GoalStatus.NOT_STARTED, 0);

        OverallSummary summary = planner.getOverallSummary();

        assertEquals(4, summary.totalGoals());
        assertEquals(1, summary.completedGoals());
        assertEquals(2, summary.activeGoals()); // In Progress and Not Started
        assertEquals(25.0, summary.completionRate(), 0.001);
    }

    @Test
    void goalsOverviewHasMilestoneAndTaskCounts() {
        Goal goal = newGoal("G");
        Milestone m1 = newMilestone(goal, "M1");
        newMilestone(goal, "M2");
        newTask(m1, "T1");

        List<GoalOverviewRow> rows = planner.getGoalsOverview();

        assertEquals(1, rows.size());
        assertEquals(2, rows.get(0).milestoneCount());
        assertEquals(1, rows.get(0).taskCount());
    }

    @Test
    void noOverdueItemsForAFutureOnlyPlan() {
        Goal goal = newGoal("G");
        newTask(newMilestone(goal, "M"), "T");

        OverdueItems overdue = planner.getOverdueItems();

        assertTrue(overdue.goals().isEmpty());
        assertTrue(overdue.milestones().isEmpty());
        assertTrue(overdue.tasks().isEmpty());
    }

    // ---------------- weekly cadence

    @Test
    void completedTasksAreCountedFromTheGivenDate() {
        Goal goal = newGoal("G");
        Milestone milestone = newMilestone(goal, "M");
        Task done = newTask(milestone, "Done task");
        newTask(milestone, "Open task");
        planner.markTaskCompleted(done.getId());

        assertEquals(1, planner.getTasksCompletedSince(today.minusDays(7)));
        assertEquals(1, planner.getTasksCompletedSince(today));
        assertEquals(0, planner.getTasksCompletedSince(today.plusDays(1)));
    }

    @Test
    void noCompletedTasksWithoutAnyWork() {
        assertEquals(0, planner.getTasksCompletedSince(today.minusDays(7)));
    }
}
