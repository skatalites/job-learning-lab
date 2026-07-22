package edu.dev.radarinsights.batch.common;

import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Convierte items crudos de DynamoDB (Map&lt;String, AttributeValue&gt;) a
 * {@link SignalRecord}. Se usa el cliente de bajo nivel en vez del Enhanced
 * Client porque el atributo {@code payload} es un Map heterogéneo (mapea 1:1
 * con el dict de Python), y el Enhanced Client no resuelve un converter para
 * tipos de valor mixtos sin un schema explícito.
 */
public final class SignalRecordMapper {

    private SignalRecordMapper() { }

    public static SignalRecord toSignalRecord(Map<String, AttributeValue> item) {
        return new SignalRecord(
                item.get("watch_id").s(),
                item.get("source").s(),
                Instant.parse(item.get("captured_at").s()),
                toMap(item.get("payload"))
        );
    }

    private static Object toValue(AttributeValue value) {
        if (value.s() != null) {
            return value.s();
        }
        if (value.n() != null) {
            return new BigDecimal(value.n());
        }
        if (value.bool() != null) {
            return value.bool();
        }
        if (value.hasM()) {
            return toMap(value);
        }
        if (value.hasL()) {
            return value.l().stream().map(SignalRecordMapper::toValue).toList();
        }
        return null;
    }

    private static Map<String, Object> toMap(AttributeValue mapValue) {
        Map<String, Object> result = new LinkedHashMap<>();
        mapValue.m().forEach((key, val) -> result.put(key, toValue(val)));
        return result;
    }
}
