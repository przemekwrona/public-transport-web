package pl.wrona.webserver.bussiness.calendar.activation;

import org.igeolab.iot.pt.server.api.model.CalendarItemBody;
import org.igeolab.iot.pt.server.api.model.GetActiveCalendarsResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.wrona.webserver.bussiness.calendar.CalendarItemQueryService;
import pl.wrona.webserver.bussiness.calendar.item.reader.CalendarItemReaderService;
import pl.wrona.webserver.config.DateTimeProvider;
import pl.wrona.webserver.core.calendar.CalendarItemEntity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CalendarItemActivationServiceTest {

    private static final String AGENCY = "NEXTSTOP";
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 24);

    @Mock
    private CalendarItemQueryService calendarItemQueryService;
    @Mock
    private CalendarItemReaderService calendarItemReaderService;
    @Mock
    private DateTimeProvider dateTimeProvider;

    @InjectMocks
    private CalendarItemActivationService calendarItemActivationService;

    @Test
    void returnsCalendarsWhoseIntervalContainsTodayAndUpcomingOnesNearestFirst() {
        CalendarItemEntity expired = item("01", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 6, 30));
        CalendarItemEntity active = item("02", LocalDate.of(2026, 9, 1), LocalDate.of(2026, 12, 31));
        CalendarItemEntity later = item("04", LocalDate.of(2027, 7, 1), LocalDate.of(2027, 12, 31));
        CalendarItemEntity nearest = item("03", LocalDate.of(2027, 1, 1), LocalDate.of(2027, 6, 30));
        when(dateTimeProvider.now()).thenReturn(TODAY.atTime(12, 0));
        when(calendarItemQueryService.findByStartDateAndEndDate(AGENCY)).thenReturn(List.of(later, expired, nearest, active));
        when(calendarItemReaderService.mapItems(eq(AGENCY), anyList())).thenAnswer(invocation -> bodies(invocation.getArgument(1)));

        GetActiveCalendarsResponse response = calendarItemActivationService.getActiveCalendars(AGENCY);

        assertThat(response.getActive()).extracting(CalendarItemBody::getCalendarName).containsExactly("02");
        assertThat(response.getNearest()).extracting(CalendarItemBody::getCalendarName).containsExactly("03", "04");
    }

    @Test
    void treatsStartAndEndDatesAsActive() {
        CalendarItemEntity item = item("01", LocalDate.of(2026, 12, 24), LocalDate.of(2026, 12, 24));

        assertThat(CalendarItemActivationService.active(item, TODAY)).isTrue();
        assertThat(CalendarItemActivationService.active(item, TODAY.minusDays(1))).isFalse();
        assertThat(CalendarItemActivationService.active(item, TODAY.plusDays(1))).isFalse();
        assertThat(CalendarItemActivationService.upcoming(item, TODAY.minusDays(1))).isTrue();
        assertThat(CalendarItemActivationService.upcoming(item, TODAY)).isFalse();
    }

    @Test
    void skipsCalendarsWithoutDates() {
        CalendarItemEntity missingDates = item("01", null, null);
        when(dateTimeProvider.now()).thenReturn(LocalDateTime.of(2026, 12, 24, 8, 0));
        when(calendarItemQueryService.findByStartDateAndEndDate(AGENCY)).thenReturn(List.of(missingDates));
        when(calendarItemReaderService.mapItems(eq(AGENCY), anyList())).thenAnswer(invocation -> bodies(invocation.getArgument(1)));

        GetActiveCalendarsResponse response = calendarItemActivationService.getActiveCalendars(AGENCY);

        assertThat(response.getActive()).isEmpty();
        assertThat(response.getNearest()).isEmpty();
    }

    private static CalendarItemEntity item(String name, LocalDate startDate, LocalDate endDate) {
        CalendarItemEntity entity = new CalendarItemEntity();
        entity.setCalendarName(name);
        entity.setStartDate(startDate);
        entity.setEndDate(endDate);
        entity.setSequenceHex(name);
        return entity;
    }

    private static List<CalendarItemBody> bodies(List<CalendarItemEntity> items) {
        return items.stream()
                .map(item -> new CalendarItemBody().calendarName(item.getCalendarName()))
                .toList();
    }
}
