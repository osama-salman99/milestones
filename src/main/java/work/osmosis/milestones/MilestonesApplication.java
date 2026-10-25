package work.osmosis.milestones;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * milestones.example.test — a to-do list for the big things.
 *
 * <p>A milestone is something with a long horizon that cannot be done in a day and a night: "learn
 * to sail", "plan a summer trip". What "done" means for one is often vague, so it can be
 * broken into stepping stones — smaller, concrete steps ("find a club", "book a lesson") ticked off on the way.
 * A milestone is reached when you say so, not when its last step is ticked.
 */
@SpringBootApplication
@EnableScheduling
public class MilestonesApplication {
    public static void main(String[] args) {
        SpringApplication.run(MilestonesApplication.class, args);
    }
}
