import os

from signals_repository import SignalsRepository
from watches.github_trends.scout import GithubTrendsScout

SCOUTS_BY_TYPE = {
    "github_trends": lambda: GithubTrendsScout(github_token=os.environ["GITHUB_TOKEN"]),
}


def handler(event: dict, context) -> dict:
    watch_type = event["watch_type"]
    watch_config = event["watch_config"]

    scout = SCOUTS_BY_TYPE[watch_type]()
    signals = scout.scan(watch_config)

    repository = SignalsRepository(table_name=os.environ["SIGNALS_TABLE"])
    for signal in signals:
        repository.save(signal)

    return {"signals_saved": len(signals)}
