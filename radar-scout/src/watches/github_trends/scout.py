from datetime import datetime, timedelta, timezone

import httpx

from core.scout import Scout
from core.signal import Signal

SOURCE = "github_trends"
SEARCH_URL = "https://api.github.com/search/repositories"
TREND_WINDOW = timedelta(days=7)


class GithubTrendsScout(Scout):
    """Finds recently created repos with the most stars for a language.

    GitHub has no official "trending" endpoint; this is the standard
    Search API stand-in (repos created in the last 7 days, sorted by stars).
    """

    def __init__(self, github_token: str, http_client: httpx.Client | None = None):
        self._headers = {
            "Accept": "application/vnd.github+json",
            "Authorization": f"Bearer {github_token}",
        }
        self._client = http_client or httpx.Client(timeout=10.0)

    def scan(self, watch_config: dict) -> list[Signal]:
        language = watch_config["language"]
        min_stars = watch_config.get("min_stars", 0)
        since = (datetime.now(timezone.utc) - TREND_WINDOW).strftime("%Y-%m-%d")

        response = self._client.get(
            SEARCH_URL,
            params={
                "q": f"language:{language} stars:>={min_stars} created:>{since}",
                "sort": "stars",
                "order": "desc",
                "per_page": 20,
            },
            headers=self._headers,
        )
        response.raise_for_status()

        captured_at = datetime.now(timezone.utc)
        return [
            Signal(
                watch_id=watch_config["watch_id"],
                source=SOURCE,
                captured_at=captured_at,
                payload={
                    "repo": repo["full_name"],
                    "stars": repo["stargazers_count"],
                    "url": repo["html_url"],
                    "description": repo["description"],
                    "language": repo["language"],
                },
            )
            for repo in response.json()["items"]
        ]
