package work.osmosis.milestones.help;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import work.osmosis.milestones.domain.Milestone;
import work.osmosis.milestones.domain.MilestoneRepository;
import work.osmosis.milestones.domain.Setting;
import work.osmosis.milestones.domain.SettingRepository;

/**
 * One notification for each milestone still ahead on the day it starts. A start date begins at 00:00 UTC, so
 * that is when it goes out. Each is sent once, remembered in the settings so a restart doesn't send it twice;
 * a service that was down at midnight sends it later that same day. A start date set to today or earlier
 * counts as already announced: you know, you just typed it.
 */
@Component
public class StartNotices {


    private final MilestoneRepository milestones;
    private final SettingRepository settings;
    private final WebPush push;
    private final Ntfy ntfy;
    private final JobLock lock;
    private final boolean enabled;
    private final String site;
    private final Clock clock = Clock.systemUTC();

    public StartNotices(MilestoneRepository milestones, SettingRepository settings, WebPush push, Ntfy ntfy,
                        JobLock lock, @Value("${milestones.notifications.enabled:true}") boolean enabled,
                        SiteAddress site) {
        this.milestones = milestones;
        this.settings = settings;
        this.push = push;
        this.ntfy = ntfy;
        this.lock = lock;
        this.enabled = enabled;
        this.site = site.url() + "/";
    }

    @Scheduled(fixedDelay = 60_000, initialDelay = 5_000)
    @Transactional
    public void run() {
        if (enabled && lock.take("start-notices")) {
            runOn(LocalDate.now(clock.withZone(ZoneOffset.UTC)));
        }
    }

    /** One pass of the scheduler as if today (UTC) were {@code today}. */
    @Transactional
    public void runOn(LocalDate today) {
        for (Milestone m : milestones.findAllByOrderByPositionAscIdAsc()) {
            if (m.getReachedAt() == null && today.equals(m.getStartOn()) && !announced(m)) {
                if (send(m)) {
                    settings.save(new Setting(key(m), today.toString()));
                }
            }
        }
    }

    /** Called when a start date is set by hand: one that is already here needs no notification. */
    @Transactional
    public void dateSet(Milestone m) {
        LocalDate today = LocalDate.now(clock.withZone(ZoneOffset.UTC));
        if (m.getStartOn() != null && !m.getStartOn().isAfter(today)) {
            settings.save(new Setting(key(m), m.getStartOn().toString()));
        }
    }

    private boolean announced(Milestone m) {
        return settings.findById(key(m)).map(Setting::getValue).filter(m.getStartOn().toString()::equals).isPresent();
    }

    /**
     * Straight to the home-screen app once the phone has signed up there; through ntfy only until it has. The ntfy
     * topic can be read by anyone who guesses its name, so that one never carries the milestone's title.
     */
    private boolean send(Milestone m) {
        if (push.send(m.getTitle(), "Starts today.", "/", "start-" + m.getId())) {
            return true;
        }
        return ntfy.send("Milestones: one starts today", "A milestone starts today. Open Milestones to see it.", site);
    }

    private static String key(Milestone m) {
        return "started-" + m.getId();
    }
}
