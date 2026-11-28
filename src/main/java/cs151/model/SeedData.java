package cs151.model;

import java.time.LocalDate;

/**
 * Populates an empty database with exactly 5 goals, 3 milestones per goal, 2 tasks per milestone and
 * 2 progress entries per task. Dates are relative to today because a goal's target date must be today or later.
 */
public final class SeedData {

    private SeedData() {
    }

    /** Seeds the sample data if the database has no goals yet, so calling it on every start never duplicates. */
    public static void seedIfEmpty(GoalPlanner planner) {
        if (!planner.getAllGoals().isEmpty()) {
            return;
        }

        LocalDate today = LocalDate.now();

        // Goal 1: Master Data Structures and Algorithms
        Goal dsa = planner.createGoal(
                "Master Data Structures and Algorithms",
                "Get comfortable with core data structures and interview-style problems.",
                GoalCategory.ACADEMIC,
                today.plusDays(90),
                GoalStatus.IN_PROGRESS,
                40
        );

        Milestone arrays = planner.createMilestone(
                dsa.getId(),
                "Finish arrays and linked lists",
                today.plusDays(20),
                null
        );

        Task arraysTask1 = planner.createTask(
                arrays.getId(),
                "Review array operations and time complexity",
                today.plusDays(7),
                TaskPriority.MEDIUM,
                null
        );
        progress(planner, arraysTask1, today.minusDays(6),
                "Reviewed insertion, deletion and search costs for arrays.");
        progress(planner, arraysTask1, today.minusDays(2),
                "Wrote a summary table of Big-O for common array operations.");

        Task arraysTask2 = planner.createTask(
                arrays.getId(),
                "Complete linked-list coding exercises",
                today.plusDays(14),
                TaskPriority.HIGH,
                null
        );
        progress(planner, arraysTask2, today.minusDays(5),
                "Solved the reverse-list and detect-cycle exercises.");
        progress(planner, arraysTask2, today.minusDays(1),
                "Stuck on merging two sorted lists; will retry with a dummy node.");

        Milestone trees = planner.createMilestone(
                dsa.getId(),
                "Finish trees and graphs",
                today.plusDays(50),
                null
        );

        Task treesTask1 = planner.createTask(
                trees.getId(),
                "Implement binary-tree traversals",
                today.plusDays(30),
                TaskPriority.MEDIUM,
                null
        );
        progress(planner, treesTask1, today.minusDays(6),
                "Implemented in-order and pre-order traversals recursively.");
        progress(planner, treesTask1, today.minusDays(3),
                "Added iterative post-order traversal with a stack.");

        Task treesTask2 = planner.createTask(
                trees.getId(),
                "Practice graph-search problems using BFS and DFS",
                today.plusDays(42),
                TaskPriority.HIGH,
                null
        );
        progress(planner, treesTask2, today.minusDays(5),
                "Solved two BFS shortest-path problems on grids.");
        progress(planner, treesTask2, today.minusDays(2),
                "DFS cycle detection still unclear; plan to revisit next week.");

        Milestone practice = planner.createMilestone(
                dsa.getId(),
                "Complete 50 practice problems",
                today.plusDays(85),
                null
        );

        Task practiceTask1 = planner.createTask(
                practice.getId(),
                "Complete the first 25 practice problems",
                today.plusDays(60),
                TaskPriority.MEDIUM,
                null
        );
        progress(planner, practiceTask1, today.minusDays(6),
                "Finished 10 easy problems on arrays and strings.");
        progress(planner, practiceTask1, today.minusDays(2),
                "Reached 18 problems; two medium ones took over an hour.");

        Task practiceTask2 = planner.createTask(
                practice.getId(),
                "Complete the remaining 25 practice problems",
                today.plusDays(75),
                TaskPriority.HIGH,
                null
        );
        progress(planner, practiceTask2, today.minusDays(4),
                "Picked the next 25 problems, mostly trees and dynamic programming.");
        progress(planner, practiceTask2, today.minusDays(1),
                "Started the first dynamic programming problems.");

        // Goal 2: Land a Summer Internship
        Goal internship = planner.createGoal(
                "Land a Summer Internship",
                "Apply to software engineering internships for next summer.",
                GoalCategory.CAREER,
                today.plusDays(150),
                GoalStatus.ON_HOLD,
                60
        );

        Milestone resume = planner.createMilestone(
                internship.getId(),
                "Update resume and LinkedIn",
                today.plusDays(15),
                null
        );

        Task resumeTask1 = planner.createTask(
                resume.getId(),
                "Revise project descriptions on resume",
                today.plusDays(5),
                TaskPriority.HIGH,
                null
        );
        progress(planner, resumeTask1, today.minusDays(5),
                "Rewrote the term-project bullet points with measurable results.");
        progress(planner, resumeTask1, today.minusDays(2),
                "Asked a friend to proofread the resume.");

        Task resumeTask2 = planner.createTask(
                resume.getId(),
                "Update LinkedIn skills and experience",
                today.plusDays(10),
                TaskPriority.MEDIUM,
                null
        );
        progress(planner, resumeTask2, today.minusDays(4),
                "Added Java, JavaFX and SQLite to the skills section.");
        progress(planner, resumeTask2, today.minusDays(1),
                "Updated the headline and uploaded a new profile photo.");

        Milestone applications = planner.createMilestone(
                internship.getId(),
                "Submit 20 applications",
                today.plusDays(60),
                null
        );

        Task applicationsTask1 = planner.createTask(
                applications.getId(),
                "Research ten suitable internship opportunities",
                today.plusDays(30),
                TaskPriority.MEDIUM,
                null
        );
        progress(planner, applicationsTask1, today.minusDays(6),
                "Listed six companies with open internship postings.");
        progress(planner, applicationsTask1, today.minusDays(3),
                "Found four more roles through the career center portal.");

        Task applicationsTask2 = planner.createTask(
                applications.getId(),
                "Submit twenty tailored internship applications",
                today.plusDays(50),
                TaskPriority.HIGH,
                null
        );
        progress(planner, applicationsTask2, today.minusDays(4),
                "Submitted the first three applications with tailored cover letters.");
        progress(planner, applicationsTask2, today.minusDays(1),
                "Obstacle: some forms need a transcript; requested one from the registrar.");

        Milestone interviews = planner.createMilestone(
                internship.getId(),
                "Complete mock interviews",
                today.plusDays(120),
                null
        );

        Task interviewsTask1 = planner.createTask(
                interviews.getId(),
                "Complete a technical mock interview",
                today.plusDays(80),
                TaskPriority.HIGH,
                null
        );
        progress(planner, interviewsTask1, today.minusDays(5),
                "Booked a mock interview slot with the career center.");
        progress(planner, interviewsTask1, today.minusDays(2),
                "Practiced explaining solutions out loud for 30 minutes.");

        Task interviewsTask2 = planner.createTask(
                interviews.getId(),
                "Complete a behavioral mock interview",
                today.plusDays(105),
                TaskPriority.MEDIUM,
                null
        );
        progress(planner, interviewsTask2, today.minusDays(6),
                "Wrote STAR-format answers for five common questions.");
        progress(planner, interviewsTask2, today.minusDays(3),
                "Rehearsed the answers with a classmate.");

        // Goal 3: Run a 10K
        Goal run = planner.createGoal(
                "Run a 10K",
                "Build up running endurance to finish a 10K race.",
                GoalCategory.HEALTH,
                today.plusDays(120),
                GoalStatus.COMPLETED,
                100
        );

        Milestone three = planner.createMilestone(
                run.getId(),
                "Run 3 km without stopping",
                today.plusDays(30),
                null
        );

        Task threeTask1 = planner.createTask(
                three.getId(),
                "Complete three short training runs",
                today.plusDays(10),
                TaskPriority.MEDIUM,
                null
        );
        progress(planner, threeTask1, today.minusDays(6),
                "First 2 km run at an easy pace, took 14 minutes.");
        progress(planner, threeTask1, today.minusDays(3),
                "Ran 2.5 km with one short walking break.");

        Task threeTask2 = planner.createTask(
                three.getId(),
                "Complete a continuous 3 km practice run",
                today.plusDays(20),
                TaskPriority.HIGH,
                null
        );
        progress(planner, threeTask2, today.minusDays(4),
                "Planned the route and scheduled the run for Saturday.");
        progress(planner, threeTask2, today.minusDays(1),
                "Ran 2.8 km without stopping; almost there.");

        Milestone five = planner.createMilestone(
                run.getId(),
                "Run 5 km",
                today.plusDays(70),
                null
        );

        Task fiveTask1 = planner.createTask(
                five.getId(),
                "Complete two interval-training sessions",
                today.plusDays(40),
                TaskPriority.MEDIUM,
                null
        );
        progress(planner, fiveTask1, today.minusDays(5),
                "Researched a 1-minute run, 1-minute walk interval plan.");
        progress(planner, fiveTask1, today.minusDays(2),
                "Completed the first interval session of eight rounds.");

        Task fiveTask2 = planner.createTask(
                five.getId(),
                "Complete a continuous 5 km practice run",
                today.plusDays(60),
                TaskPriority.HIGH,
                null
        );
        progress(planner, fiveTask2, today.minusDays(6),
                "Bought new running shoes to avoid shin pain.");
        progress(planner, fiveTask2, today.minusDays(2),
                "Next step: add 500 m to the weekly long run.");

        Milestone eight = planner.createMilestone(
                run.getId(),
                "Run 8 km",
                today.plusDays(100),
                null
        );

        Task eightTask1 = planner.createTask(
                eight.getId(),
                "Complete a 6 km endurance run",
                today.plusDays(80),
                TaskPriority.MEDIUM,
                null
        );
        progress(planner, eightTask1, today.minusDays(5),
                "Mapped a flat 6 km loop near campus.");
        progress(planner, eightTask1, today.minusDays(2),
                "Obstacle: rainy week; moved the run to the weekend.");

        Task eightTask2 = planner.createTask(
                eight.getId(),
                "Complete a continuous 8 km practice run",
                today.plusDays(90),
                TaskPriority.HIGH,
                null
        );
        progress(planner, eightTask2, today.minusDays(4),
                "Set a weekly mileage target of 20 km.");
        progress(planner, eightTask2, today.minusDays(1),
                "Next steps: practice hydration and pacing on long runs.");

        // Goal 4: Learn Spanish
        Goal spanish = planner.createGoal(
                "Learn Spanish",
                "Build enough Spanish vocabulary and confidence for everyday conversations.",
                GoalCategory.PERSONAL,
                today.plusDays(180),
                GoalStatus.ABANDONED,
                25
        );
        Milestone spanishVocabulary = planner.createMilestone(
                spanish.getId(),
                "Learn essential vocabulary",
                today.plusDays(30),
                null
        );

        Task spanishVocabularyTask1 = planner.createTask(
                spanishVocabulary.getId(),
                "Study common greetings and introductions",
                today.plusDays(10),
                TaskPriority.MEDIUM,
                null
        );

        progress(planner, spanishVocabularyTask1, today.minusDays(6),
                "Memorized greetings and practiced pronunciation.");
        progress(planner, spanishVocabularyTask1, today.minusDays(2),
                "Recorded a short self-introduction using the new vocabulary.");

        Task spanishVocabularyTask2 = planner.createTask(
                spanishVocabulary.getId(),
                "Learn numbers, dates and common questions",
                today.plusDays(15),
                TaskPriority.HIGH,
                null
        );

        progress(planner, spanishVocabularyTask2, today.minusDays(5),
                "Completed flashcards for numbers one through one hundred.");
        progress(planner, spanishVocabularyTask2, today.minusDays(1),
                "Practiced asking and answering basic date questions.");
        Milestone spanishSpeaking = planner.createMilestone(
                spanish.getId(),
                "Practice listening and speaking",
                today.plusDays(90),
                null
        );

        Task spanishSpeakingTask1 = planner.createTask(
                spanishSpeaking.getId(),
                "Listen to beginner Spanish conversations",
                today.plusDays(40),
                TaskPriority.MEDIUM,
                null
        );

        progress(planner, spanishSpeakingTask1, today.minusDays(6),
                "Listened to two beginner dialogues and identified familiar words.");
        progress(planner, spanishSpeakingTask1, today.minusDays(2),
                "Wrote down five new phrases from the listening practice.");

        Task spanishSpeakingTask2 = planner.createTask(
                spanishSpeaking.getId(),
                "Complete weekly speaking practice",
                today.plusDays(60),
                TaskPriority.HIGH,
                null
        );

        progress(planner, spanishSpeakingTask2, today.minusDays(5),
                "Practiced ordering food and introducing myself aloud.");
        progress(planner, spanishSpeakingTask2, today.minusDays(1),
                "Recorded a five-minute speaking exercise for review.");
        Milestone spanishConversation = planner.createMilestone(
                spanish.getId(),
                "Hold a basic conversation",
                today.plusDays(160),
                null
        );

        Task spanishConversationTask1 = planner.createTask(
                spanishConversation.getId(),
                "Prepare conversation prompts",
                today.plusDays(110),
                TaskPriority.MEDIUM,
                null
        );

        progress(planner, spanishConversationTask1, today.minusDays(6),
                "Created prompts about family, school and hobbies.");
        progress(planner, spanishConversationTask1, today.minusDays(2),
                "Reviewed the prompts with a language-learning partner.");

        Task spanishConversationTask2 = planner.createTask(
                spanishConversation.getId(),
                "Complete a ten-minute conversation",
                today.plusDays(140),
                TaskPriority.HIGH,
                null
        );

        progress(planner, spanishConversationTask2, today.minusDays(5),
                "Scheduled a conversation practice session.");
        progress(planner, spanishConversationTask2, today.minusDays(1),
                "Paused the goal after changing study priorities.");

        // Goal 5: Save for Traveling to Europe
        Goal europeTravel = planner.createGoal(
                "Save for Traveling to Europe",
                "Save enough money to take a memorable trip across Europe.",
                GoalCategory.PERSONAL,
                today.plusDays(210),
                GoalStatus.NOT_STARTED,
                0
        );

        Milestone europeBudget = planner.createMilestone(
                europeTravel.getId(),
                "Plan the travel budget",
                today.plusDays(30),
                null
        );

        Task europeBudgetTask1 = planner.createTask(
                europeBudget.getId(),
                "Estimate transportation and lodging costs",
                today.plusDays(10),
                TaskPriority.MEDIUM,
                null
        );

        progress(planner, europeBudgetTask1, today.minusDays(6),
                "Compared estimated flight and hotel costs for possible destinations.");
        progress(planner, europeBudgetTask1, today.minusDays(2),
                "Created an initial budget for transportation and lodging.");

        Task europeBudgetTask2 = planner.createTask(
                europeBudget.getId(),
                "Choose possible European destinations",
                today.plusDays(15),
                TaskPriority.HIGH,
                null
        );

        progress(planner, europeBudgetTask2, today.minusDays(5),
                "Researched several European cities and their travel seasons.");
        progress(planner, europeBudgetTask2, today.minusDays(1),
                "Shortlisted three destinations for the future trip.");
        Milestone europeSavingsPlan = planner.createMilestone(
                europeTravel.getId(),
                "Create a travel savings plan",
                today.plusDays(90),
                null
        );

        Task europeSavingsTask1 = planner.createTask(
                europeSavingsPlan.getId(),
                "Set a monthly travel savings target",
                today.plusDays(40),
                TaskPriority.MEDIUM,
                null
        );

        progress(planner, europeSavingsTask1, today.minusDays(6),
                "Calculated a realistic monthly amount to save for the trip.");
        progress(planner, europeSavingsTask1, today.minusDays(2),
                "Added the monthly travel savings target to the budget.");

        Task europeSavingsTask2 = planner.createTask(
                europeSavingsPlan.getId(),
                "Open a separate travel savings account",
                today.plusDays(60),
                TaskPriority.HIGH,
                null
        );

        progress(planner, europeSavingsTask2, today.minusDays(5),
                "Compared savings account options for the travel fund.");
        progress(planner, europeSavingsTask2, today.minusDays(1),
                "Selected an account to use for future travel savings.");
        Milestone europeBookings = planner.createMilestone(
                europeTravel.getId(),
                "Prepare for booking the trip",
                today.plusDays(180),
                null
        );

        Task europeBookingsTask1 = planner.createTask(
                europeBookings.getId(),
                "Track flight and accommodation prices",
                today.plusDays(120),
                TaskPriority.MEDIUM,
                null
        );

        progress(planner, europeBookingsTask1, today.minusDays(6),
                "Created a list of websites for tracking travel prices.");
        progress(planner, europeBookingsTask1, today.minusDays(2),
                "Recorded current flight and hotel prices for comparison.");

        Task europeBookingsTask2 = planner.createTask(
                europeBookings.getId(),
                "Create a list of required travel documents",
                today.plusDays(150),
                TaskPriority.HIGH,
                null
        );

        progress(planner, europeBookingsTask2, today.minusDays(5),
                "Checked passport and visa requirements for the shortlisted destinations.");
        progress(planner, europeBookingsTask2, today.minusDays(1),
                "Created a checklist for travel documents and reservations.");
    }

    /** Adds a progress entry with a past entry date so the Entry Date sort order is visible. */
    private static void progress(GoalPlanner planner, Task task, LocalDate entryDate, String note) {
        planner.addProgressEntry(task.getId(), note, entryDate);
    }
}
