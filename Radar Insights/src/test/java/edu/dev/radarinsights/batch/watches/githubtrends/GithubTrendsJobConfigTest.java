package edu.dev.radarinsights.batch.watches.githubtrends;

import edu.dev.radarinsights.batch.common.SignalRecord;
import edu.dev.radarinsights.domain.Insight;
import edu.dev.radarinsights.domain.Watch;
import edu.dev.radarinsights.repository.InsightRepository;
import edu.dev.radarinsights.repository.WatchRepository;
import org.junit.jupiter.api.Test;
import org.springframework.batch.infrastructure.item.Chunk;
import org.springframework.batch.infrastructure.item.ItemProcessor;
import org.springframework.batch.infrastructure.item.ItemReader;
import org.springframework.batch.infrastructure.item.data.RepositoryItemWriter;
import software.amazon.awssdk.core.pagination.sync.SdkIterable;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.paginators.QueryIterable;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GithubTrendsJobConfigTest {

    private final GithubTrendsJobConfig config = new GithubTrendsJobConfig();

    @Test
    void readerMapsDynamoDbItemsToSignalRecords() throws Exception {
        DynamoDbClient dynamoDbClient = mock(DynamoDbClient.class);
        QueryIterable queryIterable = mock(QueryIterable.class);
        when(dynamoDbClient.queryPaginator(any(QueryRequest.class))).thenReturn(queryIterable);

        Map<String, AttributeValue> item = Map.of(
                "watch_id", AttributeValue.fromS("watch-1"),
                "source", AttributeValue.fromS("github_trends"),
                "captured_at", AttributeValue.fromS("2026-07-22T00:00:00Z"),
                "payload", AttributeValue.fromM(Map.of(
                        "repo", AttributeValue.fromS("someone/repo"),
                        "stars", AttributeValue.fromN("100")
                ))
        );
        SdkIterable<Map<String, AttributeValue>> items = List.of(item)::iterator;
        when(queryIterable.items()).thenReturn(items);

        ItemReader<SignalRecord> reader = config.githubTrendsReader(dynamoDbClient, "signals", "watch-1");

        SignalRecord signal = reader.read();
        assertThat(signal.watchId()).isEqualTo("watch-1");
        assertThat(signal.source()).isEqualTo("github_trends");
        assertThat(signal.capturedAt()).isEqualTo(Instant.parse("2026-07-22T00:00:00Z"));
        assertThat(signal.payload()).containsEntry("repo", "someone/repo");

        assertThat(reader.read()).isNull();
    }

    @Test
    void processorBuildsInsightFromSignalAndWatch() throws Exception {
        UUID watchId = UUID.randomUUID();
        Watch watch = Watch.builder().id(watchId).build();
        WatchRepository watchRepository = mock(WatchRepository.class);
        when(watchRepository.findById(watchId)).thenReturn(Optional.of(watch));

        ItemProcessor<SignalRecord, Insight> processor =
                config.githubTrendsProcessor(watchRepository, watchId.toString());

        SignalRecord signal = new SignalRecord(
                watchId.toString(),
                "github_trends",
                Instant.parse("2026-07-22T00:00:00Z"),
                Map.of("repo", "someone/repo", "stars", 100)
        );

        Insight insight = processor.process(signal);

        assertThat(insight.getWatch()).isSameAs(watch);
        assertThat(insight.getCategory()).isEqualTo("github_trends");
        assertThat(insight.getSummary()).isEqualTo("Repo en tendencia: someone/repo (100 estrellas)");
        assertThat(insight.getData()).isEqualTo(signal.payload());
    }

    @Test
    void processorFailsFastWhenWatchIsMissing() {
        UUID watchId = UUID.randomUUID();
        WatchRepository watchRepository = mock(WatchRepository.class);
        when(watchRepository.findById(watchId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> config.githubTrendsProcessor(watchRepository, watchId.toString()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(watchId.toString());
    }

    @Test
    void writerSavesEachInsightThroughTheRepository() throws Exception {
        InsightRepository insightRepository = mock(InsightRepository.class);
        RepositoryItemWriter<Insight> writer = config.githubTrendsWriter(insightRepository);
        writer.afterPropertiesSet();

        Insight insight = Insight.builder().category("github_trends").build();
        writer.write(Chunk.of(insight));

        verify(insightRepository).save(insight);
    }
}
