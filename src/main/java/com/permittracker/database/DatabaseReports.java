package com.permittracker.database;

import com.permittracker.domain.ApplicationStatus;
import com.permittracker.domain.ApplicationType;
import com.permittracker.domain.ClerkDecisions;
import com.permittracker.domain.Reports;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** The same reports in plain SQL. The database does the counting, so no rows are loaded. */
@Repository
@Profile("postgres")
class DatabaseReports implements Reports {

    private final JdbcClient jdbc;

    DatabaseReports(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Map<ApplicationStatus, Long> countByStatus() {
        Map<ApplicationStatus, Long> counts = new EnumMap<>(ApplicationStatus.class);
        jdbc.sql("""
                        SELECT status, count(*) AS total
                        FROM permit_applications
                        GROUP BY status
                        """)
                .query((row, number) ->
                        counts.put(ApplicationStatus.valueOf(row.getString("status")), row.getLong("total")))
                .list();
        return counts;
    }

    @Override
    public Map<ApplicationType, Long> countByType() {
        Map<ApplicationType, Long> counts = new EnumMap<>(ApplicationType.class);
        jdbc.sql("""
                        SELECT type, count(*) AS total
                        FROM permit_applications
                        GROUP BY type
                        """)
                .query((row, number) ->
                        counts.put(ApplicationType.valueOf(row.getString("type")), row.getLong("total")))
                .list();
        return counts;
    }

    /** Calls the function from V3__decisions_by_clerk.sql. */
    @Override
    public List<ClerkDecisions> decisionsByClerk() {
        return jdbc.sql("SELECT clerk, decisions, average_seconds FROM decisions_by_clerk()")
                .query((row, number) -> new ClerkDecisions(
                        row.getString("clerk"),
                        row.getLong("decisions"),
                        Duration.ofSeconds(row.getBigDecimal("average_seconds").longValue())))
                .list();
    }

    /** Calls the function from V2__average_processing_time.sql. */
    @Override
    public Optional<Duration> averageProcessingTime() {
        Optional<BigDecimal> seconds = jdbc.sql("SELECT average_processing_seconds()")
                .query((row, number) -> Optional.ofNullable(row.getBigDecimal(1)))
                .single();
        return seconds.map(value -> Duration.ofSeconds(value.longValue()));
    }
}
