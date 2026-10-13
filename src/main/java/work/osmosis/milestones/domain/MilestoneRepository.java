package work.osmosis.milestones.domain;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MilestoneRepository extends JpaRepository<Milestone, Long> {
    List<Milestone> findAllByOrderByPositionAscIdAsc();
}
