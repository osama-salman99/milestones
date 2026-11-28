package work.osmosis.milestones.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.time.Instant;

/** A stepping stone: one concrete, tickable step towards a milestone. */
@Entity
public class Step {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "milestone_id", nullable = false)
    private Milestone milestone;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, columnDefinition = "integer default 0")
    private int position;

    @Column(nullable = false)
    private Instant createdAt;

    /** When it was ticked off; null while open. */
    private Instant doneAt;

    protected Step() {
    }

    Step(Milestone milestone, String title, int position) {
        this.milestone = milestone;
        this.title = title;
        this.position = position;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Milestone getMilestone() { return milestone; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public int getPosition() { return position; }
    void setPosition(int position) { this.position = position; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getDoneAt() { return doneAt; }
    public void setDoneAt(Instant doneAt) { this.doneAt = doneAt; }
}
