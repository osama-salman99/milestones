package work.osmosis.milestones.help;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import work.osmosis.milestones.domain.Milestone;
import work.osmosis.milestones.domain.MilestoneRepository;
import work.osmosis.milestones.domain.SettingRepository;
import work.osmosis.milestones.WithSignInService;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:${random.uuid};DB_CLOSE_DELAY=-1",
        "management.server.port=0",
        "milestones.notifications.enabled=false"
})
class StartNoticesTest extends WithSignInService {

    @Autowired
    StartNotices notices;

    @Autowired
    MilestoneRepository milestones;

    @Autowired
    SettingRepository settings;

    @MockitoBean
    WebPush push;

    @MockitoBean
    Ntfy ntfy;

    static final LocalDate DAY = LocalDate.of(2026, 11, 2);

    @BeforeEach
    void empty() {
        milestones.deleteAll();
        settings.deleteAll();
    }

    private Milestone add(String title, LocalDate start) {
        Milestone m = new Milestone(title, 0);
        m.setStartOn(start);
        return milestones.save(m);
    }

    @Test
    void aMilestoneIsAnnouncedOnceOnTheDayItStarts() {
        Milestone m = add("Plan a summer trip", DAY);
        when(push.send(anyString(), anyString(), anyString(), anyString())).thenReturn(true);

        notices.runOn(DAY.minusDays(1));
        verify(push, never()).send(anyString(), anyString(), anyString(), anyString());

        notices.runOn(DAY);
        notices.runOn(DAY);
        verify(push, times(1)).send("Plan a summer trip", "Starts today.", "/", "start-" + m.getId());
        verify(ntfy, never()).send(anyString(), anyString(), anyString());
    }

    @Test
    void aDayMissedWhileDownIsNotSentLate() {
        add("Fix the garden gate", DAY);
        notices.runOn(DAY.plusDays(1));
        verify(push, never()).send(anyString(), anyString(), anyString(), anyString());
        verify(ntfy, never()).send(anyString(), anyString(), anyString());
    }

    @Test
    void reachedMilestonesStayQuiet() {
        Milestone m = add("Fix the garden gate", DAY);
        m.setReachedAt(Instant.now());
        milestones.save(m);
        notices.runOn(DAY);
        verify(push, never()).send(anyString(), anyString(), anyString(), anyString());
    }

    @Test
    void withoutAPhoneItGoesToNtfyWithoutTheTitle() {
        add("Something private", DAY);
        when(ntfy.send(anyString(), anyString(), anyString())).thenReturn(true);
        notices.runOn(DAY);
        verify(ntfy).send(eq("Milestones: one starts today"), eq("A milestone starts today. Open Milestones to see it."), any());
        notices.runOn(DAY);
        verify(ntfy, times(1)).send(anyString(), anyString(), anyString());
    }

    @Test
    void nothingWorkedMeansTryAgainNextPass() {
        add("Fix the garden gate", DAY);
        notices.runOn(DAY);
        notices.runOn(DAY);
        verify(ntfy, times(2)).send(anyString(), anyString(), anyString());
    }

    @Test
    void aDateSetToTodayByHandIsNotAnnounced() {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        Milestone m = add("Learn to sail", today);
        notices.dateSet(m);
        notices.runOn(today);
        verify(push, never()).send(anyString(), anyString(), anyString(), anyString());
        verify(ntfy, never()).send(anyString(), anyString(), anyString());
    }

    @Test
    void movingTheDateLaterAnnouncesItAgainOnTheNewDay() {
        Milestone m = add("Plan a summer trip", DAY);
        when(push.send(anyString(), anyString(), anyString(), anyString())).thenReturn(true);
        notices.runOn(DAY);
        m.setStartOn(DAY.plusDays(7));
        milestones.save(m);
        notices.runOn(DAY.plusDays(7));
        verify(push, times(2)).send(anyString(), anyString(), anyString(), anyString());
    }
}
