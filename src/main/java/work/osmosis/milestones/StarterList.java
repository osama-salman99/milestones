package work.osmosis.milestones;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import work.osmosis.milestones.domain.Milestone;
import work.osmosis.milestones.domain.MilestoneRepository;
import work.osmosis.milestones.domain.Setting;
import work.osmosis.milestones.domain.SettingRepository;

/**
 * Fills a brand-new list with a few sample milestones.
 *
 * <p>Runs once in the life of the database: the fact that it ran is remembered, so emptying the list
 * later does not bring these back.
 */
@Component
public class StarterList implements ApplicationRunner {

    static final String DONE = "starter-list-added";

    /** Each milestone with its stepping stones, in the order they were given. */
    static final Map<String, List<String>> STARTERS = new LinkedHashMap<>();
    static {
        STARTERS.put("Learn to sail", List.of("Find a club", "Book a lesson", "Read up on knots"));
        STARTERS.put("Paint the hallway", List.of());
        STARTERS.put("Plan a summer trip", List.of());
        STARTERS.put("Choose a new sofa", List.of());
        STARTERS.put("Sort the photo albums", List.of());
        STARTERS.put("Fix the garden gate", List.of());
    }

    private final MilestoneRepository milestones;
    private final SettingRepository settings;

    public StarterList(MilestoneRepository milestones, SettingRepository settings) {
        this.milestones = milestones;
        this.settings = settings;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (settings.existsById(DONE)) {
            return;
        }
        if (milestones.count() == 0) {
            int position = 0;
            for (Map.Entry<String, List<String>> e : STARTERS.entrySet()) {
                Milestone m = new Milestone(e.getKey(), position++);
                e.getValue().forEach(m::addStep);
                milestones.save(m);
            }
        }
        settings.save(new Setting(DONE, Instant.now().toString()));
    }
}
