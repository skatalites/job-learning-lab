package edu.dev.radarinsights.batch.watches.githubtrends;

import edu.dev.radarinsights.batch.common.SignalRecord;
import edu.dev.radarinsights.batch.common.SignalRecordMapper;
import edu.dev.radarinsights.domain.Insight;
import edu.dev.radarinsights.domain.Watch;
import edu.dev.radarinsights.repository.InsightRepository;
import edu.dev.radarinsights.repository.WatchRepository;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.infrastructure.item.ItemProcessor;
import org.springframework.batch.infrastructure.item.ItemReader;
import org.springframework.batch.infrastructure.item.data.RepositoryItemWriter;
import org.springframework.batch.infrastructure.item.support.ListItemReader;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Job del ejercicio #1 (github_trends): lee los Signals de un Watch desde
 * DynamoDB, los convierte en Insights y los persiste en Postgres.
 * <p>
 * Cada ejecución procesa un único Watch — el job parameter {@code watchId}
 * lo identifica. El disparo (scheduling) queda fuera de este tramo.
 */
@Configuration
public class GithubTrendsJobConfig {

    private static final String CATEGORY = "github_trends";

    private static String buildSummary(SignalRecord signal) {
        Object repo = signal.payload().get("repo");
        Object stars = signal.payload().get("stars");
        return "Repo en tendencia: %s (%s estrellas)".formatted(repo, stars);
    }

    @Bean
    public Job githubTrendsJob(JobRepository jobRepository, Step githubTrendsStep) {
        return new JobBuilder("githubTrendsJob", jobRepository)
                .start(githubTrendsStep)
                .build();
    }

    @Bean
    public Step githubTrendsStep(
            JobRepository jobRepository,
            PlatformTransactionManager transactionManager,
            ItemReader<SignalRecord> githubTrendsReader,
            ItemProcessor<SignalRecord, Insight> githubTrendsProcessor,
            RepositoryItemWriter<Insight> githubTrendsWriter) {
        return new StepBuilder("githubTrendsStep", jobRepository)
                .<SignalRecord, Insight>chunk(10)
                .transactionManager(transactionManager)
                .reader(githubTrendsReader)
                .processor(githubTrendsProcessor)
                .writer(githubTrendsWriter)
                .build();
    }

    @Bean
    @StepScope
    public ItemReader<SignalRecord> githubTrendsReader(
            DynamoDbClient dynamoDbClient,
            @Value("${radar.dynamodb.signals-table}") String signalsTable,
            @Value("#{jobParameters['watchId']}") String watchId) {

        QueryRequest request = QueryRequest.builder()
                .tableName(signalsTable)
                .keyConditionExpression("watch_id = :watchId")
                .expressionAttributeValues(Map.of(":watchId", AttributeValue.fromS(watchId)))
                .build();

        List<SignalRecord> signals = dynamoDbClient.queryPaginator(request).items().stream()
                .map(SignalRecordMapper::toSignalRecord)
                .toList();

        return new ListItemReader<>(signals);
    }

    @Bean
    @StepScope
    public ItemProcessor<SignalRecord, Insight> githubTrendsProcessor(
            WatchRepository watchRepository,
            @Value("#{jobParameters['watchId']}") String watchId) {

        Watch watch = watchRepository.findById(UUID.fromString(watchId))
                .orElseThrow(() -> new IllegalArgumentException("Watch no encontrado: " + watchId));

        return signal -> Insight.builder()
                .watch(watch)
                .category(CATEGORY)
                .summary(buildSummary(signal))
                .data(signal.payload())
                .build();
    }

    @Bean
    public RepositoryItemWriter<Insight> githubTrendsWriter(InsightRepository insightRepository) {
        RepositoryItemWriter<Insight> writer = new RepositoryItemWriter<>(insightRepository);
        writer.setMethodName("save");
        return writer;
    }
}
