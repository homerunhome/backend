package org.zerozero.homerunhome.train;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.zerozero.homerunhome.train.client.TagoTrainClient;
import org.zerozero.homerunhome.train.dto.TrainCityResponse;
import org.zerozero.homerunhome.train.dto.TrainScheduleResponse;
import org.zerozero.homerunhome.train.dto.TrainStationResponse;
import org.zerozero.homerunhome.train.service.TrainScheduleService;

class TrainScheduleServiceTest {

    private static final LocalDate DATE = LocalDate.of(2026, 9, 20);

    private TagoTrainClient tagoTrainClient;
    private TrainScheduleService service;

    @BeforeEach
    void setUp() {
        tagoTrainClient = mock(TagoTrainClient.class);
        service = new TrainScheduleService(tagoTrainClient);
        when(tagoTrainClient.findCities()).thenReturn(List.of(new TrainCityResponse("25", "대전광역시")));
        when(tagoTrainClient.findStations("25")).thenReturn(List.of(
                new TrainStationResponse("DAEJEON", "대전", "25"),
                new TrainStationResponse("SEODAEJEON", "서대전", "25")));
    }

    @Test
    void returnsAllTrainGradesAndDaejeonDestinationsInDepartureTimeOrder() {
        when(tagoTrainClient.findSchedules("SEOUL", "DAEJEON", DATE))
                .thenReturn(List.of(schedule("KTX-2", "KTX", "서울", "대전", 11, 0),
                        schedule("MUG-1", "무궁화호", "서울", "대전", 9, 0)));
        when(tagoTrainClient.findSchedules("SEOUL", "SEODAEJEON", DATE))
                .thenReturn(List.of(schedule("KTX-1", "KTX", "서울", "서대전", 10, 0)));

        List<TrainScheduleResponse> schedules = service.findSchedulesToDaejeon("SEOUL", DATE);

        assertThat(schedules).extracting(TrainScheduleResponse::trainNumber)
                .containsExactly("MUG-1", "KTX-1", "KTX-2");
        assertThat(schedules).extracting(TrainScheduleResponse::arrivalStation)
                .containsExactly("대전", "서대전", "대전");
        verify(tagoTrainClient).findSchedules("SEOUL", "DAEJEON", DATE);
        verify(tagoTrainClient).findSchedules("SEOUL", "SEODAEJEON", DATE);
    }

    @Test
    void searchesEveryDaejeonDepartureStationForTheReturnDirection() {
        when(tagoTrainClient.findSchedules("DAEJEON", "SEOUL", DATE))
                .thenReturn(List.of(schedule("KTX-1", "KTX", "대전", "서울", 18, 0)));
        when(tagoTrainClient.findSchedules("SEODAEJEON", "SEOUL", DATE))
                .thenReturn(List.of(schedule("KTX-2", "KTX", "서대전", "서울", 17, 0)));

        List<TrainScheduleResponse> schedules = service.findSchedulesFromDaejeon("SEOUL", DATE);

        assertThat(schedules).extracting(TrainScheduleResponse::trainNumber)
                .containsExactly("KTX-2", "KTX-1");
        assertThat(schedules).extracting(TrainScheduleResponse::departureStation)
                .containsExactly("서대전", "대전");
    }

    @Test
    void doesNotFanOutRequestsByTrainGrade() {
        service.findSchedulesToDaejeon("SEOUL", DATE);
        verify(tagoTrainClient, never()).findTrainGradeCodes();
    }

    @Test
    void selectedStationSkipsCatalogsAndOtherStations() {
        var later = schedule("KTX-2", "KTX", "서울", "대전", 11, 0);
        var earlier = schedule("MUG-1", "무궁화호", "서울", "대전", 9, 0);
        when(tagoTrainClient.findSchedules("SEOUL", "DAEJEON", DATE))
                .thenReturn(List.of(later, earlier, earlier));
        assertThat(service.findSchedulesToDaejeon("SEOUL", DATE, "DAEJEON"))
                .containsExactly(earlier, later);
        service.findSchedulesFromDaejeon("SEOUL", DATE, "SEODAEJEON");
        verify(tagoTrainClient).findSchedules("SEOUL", "DAEJEON", DATE);
        verify(tagoTrainClient).findSchedules("SEODAEJEON", "SEOUL", DATE);
        verifyNoMoreInteractions(tagoTrainClient);
    }

    private TrainScheduleResponse schedule(
            String trainNumber, String trainType, String departureStation, String arrivalStation, int hour, int minute) {
        LocalDateTime departureAt = DATE.atTime(hour, minute);
        return new TrainScheduleResponse(
                trainNumber,
                trainType,
                departureStation,
                departureAt,
                arrivalStation,
                departureAt.plusHours(1));
    }
}
