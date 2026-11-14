package work.osmosis.milestones;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.test.context.TestComponent;
import work.osmosis.milestones.domain.Milestone;
import work.osmosis.milestones.domain.MilestoneRepository;

/**
 * The six milestones the tests work on, added to an empty test database at start-up. Only tests
 * import it: the app itself starts on an empty list.
 */
@TestComponent
class SampleList implements ApplicationRunner {

    /** Each milestone with its stepping stones, in order. */
    static final Map<String, List<String>> SAMPLES = new LinkedHashMap<>();
    static {
        SAMPLES.put("Learn to sail", List.of("Find a club", "Book a lesson", "Read up on knots"));
        SAMPLES.put("Paint the hallway", List.of());
        SAMPLES.put("Plan a summer trip", List.of());
        SAMPLES.put("Choose a new sofa", List.of());
        SAMPLES.put("Sort the photo albums", List.of());
        SAMPLES.put("Fix the garden gate", List.of());
    }

    private final MilestoneRepository milestones;

    SampleList(MilestoneRepository milestones) {
        this.milestones = milestones;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (milestones.count() > 0) {
            return;
        }
        int position = 0;
        for (Map.Entry<String, List<String>> e : SAMPLES.entrySet()) {
            Milestone m = new Milestone(e.getKey(), position++);
            e.getValue().forEach(m::addStep);
            milestones.save(m);
        }
    }
}
