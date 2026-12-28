package org.zerozero.homerunhome.itinerary.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import org.zerozero.homerunhome.itinerary.domain.Itinerary;

@Schema(description = "모든 접속자가 공유하는 원정 기록 목록 항목")
public record ItinerarySummaryResponse(
        Long id,
        LocalDate gameDate,
        LocalTime gameStartTime,
        String stadium,
        String homeTeam,
        String awayTeam,
        String arrivalPlace,
        LocalDateTime arrivalAt,
        String arrivalStation) {

    public static ItinerarySummaryResponse from(Itinerary itinerary) {
        var game = itinerary.getGame();
        var train = itinerary.getArrivalTrain();
        return new ItinerarySummaryResponse(
                itinerary.getId(), game.getGameDate(), game.getGameStartTime(),
                game.getStadium(), game.getHomeTeam(), game.getAwayTeam(),
                itinerary.getArrivalPlace(), itinerary.getArrivalAt(),
                train == null ? null : train.getArrivalStation());
    }
}
