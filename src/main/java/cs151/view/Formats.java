package cs151.view;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/** Small text helpers shared by the Dashboard and the Goal Status window (date and "days left" wording). */
public final class Formats {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH);

    private Formats() {
    }

    /** "Good morning", "Good afternoon" or "Good evening", depending on the time of the day. */
    public static String greeting() {
        int hour = LocalTime.now().getHour();
        if (hour < 12) {
            return "Good morning";
        }
        return hour < 17 ? "Good afternoon" : "Good evening";
    }

    /** The greeting with the user's first name, for example "Good morning, Bhav". */
    public static String greeting(String firstName) {
        return greeting() + ", " + firstName;
    }

    /** "1 task" or "3 tasks". */
    public static String plural(long count, String noun) {
        return count + " " + noun + (count == 1 ? "" : "s");
    }

    /** The second line of the weekly cadence banner: the next milestone, or a note that none is due. */
    public static String cadenceDetail(cs151.model.UpcomingMilestone next) {
        if (next == null) {
            return "No open milestone is due in the next 7 days.";
        }
        return "Next: " + next.milestone().getMilestoneName() + " (" + next.goalName() + "), "
                + shortDate(next.milestone().getTargetDate()) + ".";
    }

    /** For example "Dec 15, 2025". */
    public static String date(LocalDate date) {
        return date == null ? "" : date.format(DATE);
    }

    /** For example "Dec 15". */
    public static String shortDate(LocalDate date) {
        return date == null ? "" : date.format(SHORT_DATE);
    }

    /** Whole days from today to the date: negative when the date has passed. */
    public static long daysFromToday(LocalDate date) {
        return ChronoUnit.DAYS.between(LocalDate.now(), date);
    }

    /** "Due today", "Due tomorrow", "Due in 5 days" or "3 days overdue". */
    public static String dueText(LocalDate date) {
        long days = daysFromToday(date);
        if (days == 0) return "Due today";
        if (days == 1) return "Due tomorrow";
        if (days > 1) return "Due in " + days + " days";
        return overdueText(date);
    }

    /** "1 day overdue" or "n days overdue" (for a date in the past). */
    public static String overdueText(LocalDate date) {
        long days = Math.abs(daysFromToday(date));
        return days + (days == 1 ? " day overdue" : " days overdue");
    }
}
