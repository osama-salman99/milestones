package work.osmosis.milestones.web;

import eu.osmosis.auth.core.RequiresPrivilege;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import work.osmosis.milestones.domain.Milestone;
import work.osmosis.milestones.domain.MilestoneRepository;
import work.osmosis.milestones.domain.Step;
import work.osmosis.milestones.domain.StepRepository;
import work.osmosis.milestones.help.StartNotices;

/**
 * What the page reads and changes. Every change answers with the whole list, so the page simply
 * redraws from what the server now holds and two open tabs cannot drift apart for long.
 * Changing anything needs milestones:edit; reading the list needs milestones:view.
 */
@RestController
@Transactional
@RequiresPrivilege("milestones:edit")
public class ApiController {

    static final int MAX_TITLE = 200;

    private final MilestoneRepository milestones;
    private final StepRepository steps;
    private final StartNotices notices;

    public ApiController(MilestoneRepository milestones, StepRepository steps, StartNotices notices) {
        this.milestones = milestones;
        this.steps = steps;
        this.notices = notices;
    }

    @GetMapping("/api/milestones")
    @Transactional(readOnly = true)
    @RequiresPrivilege("milestones:view")
    public Map<String, Object> list() {
        // A step added a moment ago is only cascaded at flush; flush first so it comes back with its id.
        milestones.flush();
        return Map.of("milestones", milestones.findAllByOrderByPositionAscIdAsc().stream().map(ApiController::view).toList());
    }

    @PostMapping("/api/milestones")
    public Map<String, Object> add(@RequestBody Map<String, Object> body) {
        int next = milestones.findAll().stream().mapToInt(Milestone::getPosition).max().orElse(-1) + 1;
        milestones.save(new Milestone(title(body.get("title")), next));
        return list();
    }

    /** Changes only the fields sent: title, start ("" or null clears it), reached (true/false). */
    @PatchMapping("/api/milestones/{id}")
    public Map<String, Object> change(@PathVariable long id, @RequestBody Map<String, Object> body) {
        Milestone m = milestone(id);
        if (body.containsKey("title")) {
            m.setTitle(title(body.get("title")));
        }
        if (body.containsKey("start")) {
            m.setStartOn(date(body.get("start")));
            notices.dateSet(m);
        }
        if (body.containsKey("reached")) {
            boolean reached = Boolean.TRUE.equals(body.get("reached"));
            if (reached != (m.getReachedAt() != null)) {
                m.setReachedAt(reached ? Instant.now() : null);
            }
        }
        return list();
    }

    @DeleteMapping("/api/milestones/{id}")
    public Map<String, Object> delete(@PathVariable long id) {
        milestones.delete(milestone(id));
        return list();
    }

    /**
     * Puts the milestones still ahead in the order given ({"ids": [...]}), as left by dragging one on
     * the page. Any not named keep their place after the named ones; reached ones stay below.
     */
    @PostMapping("/api/milestones/order")
    public Map<String, Object> order(@RequestBody Map<String, Object> body) {
        List<Long> ids = ids(body);
        List<Milestone> open = new ArrayList<>(milestones.findAllByOrderByPositionAscIdAsc().stream()
                .filter(x -> x.getReachedAt() == null).toList());
        // A stable sort: named ones by where they are named, the rest after them as they were.
        open.sort(Comparator.comparingInt(x -> {
            int at = ids.indexOf(x.getId());
            return at < 0 ? Integer.MAX_VALUE : at;
        }));
        for (int i = 0; i < open.size(); i++) {
            open.get(i).setPosition(i);
        }
        milestones.findAll().stream().filter(x -> x.getReachedAt() != null)
                .forEach(x -> x.setPosition(x.getPosition() + open.size()));
        return list();
    }

    @PostMapping("/api/milestones/{id}/steps")
    public Map<String, Object> addStep(@PathVariable long id, @RequestBody Map<String, Object> body) {
        milestone(id).addStep(title(body.get("title")));
        return list();
    }

    /** Puts a milestone's stepping stones in the order given ({"ids": [...]}), as left by dragging one. */
    @PostMapping("/api/milestones/{id}/steps/order")
    public Map<String, Object> orderSteps(@PathVariable long id, @RequestBody Map<String, Object> body) {
        milestone(id).orderSteps(ids(body));
        return list();
    }

    /** Changes only the fields sent: title, done (true/false). */
    @PatchMapping("/api/steps/{id}")
    public Map<String, Object> changeStep(@PathVariable long id, @RequestBody Map<String, Object> body) {
        Step s = step(id);
        if (body.containsKey("title")) {
            s.setTitle(title(body.get("title")));
        }
        if (body.containsKey("done")) {
            boolean done = Boolean.TRUE.equals(body.get("done"));
            if (done != (s.getDoneAt() != null)) {
                s.setDoneAt(done ? Instant.now() : null);
            }
        }
        return list();
    }

    @DeleteMapping("/api/steps/{id}")
    public Map<String, Object> deleteStep(@PathVariable long id) {
        Step s = step(id);
        s.getMilestone().getSteps().remove(s);
        return list();
    }

    /** The token the page needs before it may change anything, as on the fleet's other pages. */
    @GetMapping("/api/csrf")
    @RequiresPrivilege("milestones:*")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of("headerName", token.getHeaderName(), "token", token.getToken());
    }

    private Milestone milestone(long id) {
        return milestones.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private Step step(long id) {
        return steps.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    /** The numbers in {"ids": [...]}; anything else in it is left out. */
    static List<Long> ids(Map<String, Object> body) {
        return body.get("ids") instanceof List<?> raw
                ? raw.stream().filter(Number.class::isInstance).map(n -> ((Number) n).longValue()).toList()
                : List.of();
    }

    static String title(Object raw) {
        String t = raw instanceof String s ? s.strip().replaceAll("\\s+", " ") : "";
        if (t.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A title is needed.");
        }
        if (t.length() > MAX_TITLE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Keep the title under " + MAX_TITLE + " characters.");
        }
        return t;
    }

    static LocalDate date(Object raw) {
        if (!(raw instanceof String s) || s.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(s.strip());
        } catch (DateTimeParseException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Dates are written 2026-12-31.");
        }
    }

    private static Map<String, Object> view(Milestone m) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", m.getId());
        out.put("title", m.getTitle());
        out.put("start", m.getStartOn() == null ? null : m.getStartOn().toString());
        out.put("createdAt", m.getCreatedAt().toString());
        out.put("reachedAt", m.getReachedAt() == null ? null : m.getReachedAt().toString());
        out.put("steps", m.getSteps().stream().map(s -> {
            Map<String, Object> step = new LinkedHashMap<>();
            step.put("id", s.getId());
            step.put("title", s.getTitle());
            step.put("createdAt", s.getCreatedAt().toString());
            step.put("done", s.getDoneAt() != null);
            step.put("doneAt", s.getDoneAt() == null ? null : s.getDoneAt().toString());
            return step;
        }).toList());
        return out;
    }
}
