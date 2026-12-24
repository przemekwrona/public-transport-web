package pl.wrona.webserver.bussiness.calendar.activation;

import lombok.AllArgsConstructor;
import org.igeolab.iot.pt.server.api.model.GetActiveCalendarsResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.wrona.webserver.bussiness.calendar.CalendarItemQueryService;
import pl.wrona.webserver.bussiness.calendar.item.reader.CalendarItemReaderService;
import pl.wrona.webserver.config.DateTimeProvider;
import pl.wrona.webserver.core.calendar.CalendarItemEntity;
import pl.wrona.webserver.security.PreAgencyAuthorize;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

@Service
@AllArgsConstructor
public class CalendarItemActivationService {

    private final CalendarItemQueryService calendarItemQueryService;
    private final CalendarItemReaderService calendarItemReaderService;
    private final DateTimeProvider dateTimeProvider;

    @PreAgencyAuthorize(roles = {
            PreAgencyAuthorize.Role.SUPER_USER,
            PreAgencyAuthorize.Role.AGENCY_OWNER,
            PreAgencyAuthorize.Role.PLANNER,
            PreAgencyAuthorize.Role.BRIGADIER,
            PreAgencyAuthorize.Role.DISPATCHER,
            PreAgencyAuthorize.Role.DRIVER
    })
    @Transactional(readOnly = true)
    public GetActiveCalendarsResponse getActiveCalendars(String instance) {
        LocalDate today = dateTimeProvider.now().toLocalDate();
        List<CalendarItemEntity> items = calendarItemQueryService.findByStartDateAndEndDate(instance);

        List<CalendarItemEntity> active = items.stream()
                .filter(item -> active(item, today))
                .sorted(Comparator.comparing(CalendarItemEntity::getStartDate, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();

        List<CalendarItemEntity> nearest = items.stream()
                .filter(item -> upcoming(item, today))
                .sorted(Comparator.comparing(CalendarItemEntity::getStartDate, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(CalendarItemEntity::getEndDate, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();

        return new GetActiveCalendarsResponse()
                .active(calendarItemReaderService.mapItems(instance, active))
                .nearest(calendarItemReaderService.mapItems(instance, nearest));
    }

    static boolean active(CalendarItemEntity item, LocalDate today) {
        return item.getStartDate() != null
                && item.getEndDate() != null
                && !today.isBefore(item.getStartDate())
                && !today.isAfter(item.getEndDate());
    }

    static boolean upcoming(CalendarItemEntity item, LocalDate today) {
        return item.getStartDate() != null
                && item.getStartDate().isAfter(today);
    }
}
