package work.osmosis.milestones.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** One big thing to do, with the stepping stones that lead to it. */
@Entity
public class Milestone {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    /** Optional: the date work on it starts. Before then it is waiting, not yet something to do. */
    private LocalDate startOn;

    /** Place in the list, smallest first. A default so the column can be added to a table with rows. */
    @Column(nullable = false, columnDefinition = "integer default 0")
    private int position;

    @Column(nullable = false)
    private Instant createdAt;

    /** When it was marked reached; null while it is still ahead. */
    private Instant reachedAt;

    @OneToMany(mappedBy = "milestone", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC, id ASC")
    private List<Step> steps = new ArrayList<>();

    protected Milestone() {
    }

    public Milestone(String title, int position) {
        this.title = title;
        this.position = position;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public LocalDate getStartOn() { return startOn; }
    public void setStartOn(LocalDate startOn) { this.startOn = startOn; }
    public int getPosition() { return position; }
    public void setPosition(int position) { this.position = position; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getReachedAt() { return reachedAt; }
    public void setReachedAt(Instant reachedAt) { this.reachedAt = reachedAt; }
    public List<Step> getSteps() { return steps; }

    /**
     * Puts the stepping stones in the order given, as left by dragging one in the opened card. Any not named
     * keep their place after the named ones. The list held in memory is sorted too, so the answer to this
     * change already shows the new order.
     */
    public void orderSteps(List<Long> ids) {
        steps.sort(java.util.Comparator.comparingInt(s -> {
            int at = ids.indexOf(s.getId());
            return at < 0 ? Integer.MAX_VALUE : at;
        }));
        for (int i = 0; i < steps.size(); i++) {
            steps.get(i).setPosition(i);
        }
    }

    public Step addStep(String title) {
        int next = steps.stream().mapToInt(Step::getPosition).max().orElse(-1) + 1;
        Step step = new Step(this, title, next);
        steps.add(step);
        return step;
    }
}
