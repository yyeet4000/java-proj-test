package kg.tunduk.cvscan.candidate.configuration;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "app.kafka")
public record KafkaProperties(
        @NotNull @Valid Topics topics,
        @Min(1) int partitions,
        @Min(1) short replicas,
        @Min(1) int consumerConcurrency,
        @NotNull @Valid Retry retry
) {
    public record Topics(
            @NotBlank String cvParsed,
            @NotBlank String cvParsedDlt,
            @NotBlank String statusChanged
    ) {
    }

    public record Retry(
            @Min(1) int maxAttempts,
            @NotNull Duration initialInterval,
            @DecimalMin("1.0") double multiplier,
            @NotNull Duration maxInterval
    ) {
    }
}
