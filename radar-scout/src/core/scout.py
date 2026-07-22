from abc import ABC, abstractmethod
from .signal import Signal


class Scout(ABC):
    @abstractmethod
    def scan(self, watch_config: dict) -> list[Signal]:
        ...
