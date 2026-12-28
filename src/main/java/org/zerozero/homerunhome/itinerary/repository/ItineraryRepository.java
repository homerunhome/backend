package org.zerozero.homerunhome.itinerary.repository;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.zerozero.homerunhome.itinerary.domain.Itinerary;

public interface ItineraryRepository extends JpaRepository<Itinerary, Long> {
    @EntityGraph(attributePaths = "game")
    List<Itinerary> findAllByOrderByCreatedAtDescIdDesc();
}
