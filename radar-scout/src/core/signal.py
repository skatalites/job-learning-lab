from dataclasses import dataclass
from datetime import datetime


@dataclass(frozen=True)
class Signal:
    watch_id: str
    source: str
    captured_at: datetime
    payload: dict
