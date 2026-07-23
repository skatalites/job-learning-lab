import boto3

from core.signal import Signal


class SignalsRepository:
    def __init__(self, table_name: str, dynamodb_resource=None):
        self._table = (dynamodb_resource or boto3.resource("dynamodb")).Table(table_name)

    def save(self, signal: Signal) -> None:
        self._table.put_item(
            Item={
                "watch_id": signal.watch_id,
                "captured_at": signal.captured_at.strftime("%Y-%m-%dT%H:%M:%SZ"),
                "source": signal.source,
                "payload": signal.payload,
            }
        )
