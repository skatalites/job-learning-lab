from datetime import datetime, timedelta, timezone

import httpx

from watches.github_trends.scout import GithubTrendsScout

FAKE_REPO = {
    "full_name": "someone/some-repo",
    "stargazers_count": 1234,
    "html_url": "https://github.com/someone/some-repo",
    "description": "A repo",
    "language": "Python",
}


def scout_with_response(items: list[dict], captured_request: dict) -> GithubTrendsScout:
    def handler(request: httpx.Request) -> httpx.Response:
        captured_request["request"] = request
        return httpx.Response(200, json={"items": items})

    client = httpx.Client(transport=httpx.MockTransport(handler))
    return GithubTrendsScout(github_token="fake-token", http_client=client)


def test_scan_maps_repos_to_signals():
    captured: dict = {}
    scout = scout_with_response([FAKE_REPO], captured)

    signals = scout.scan({"watch_id": "watch-1", "language": "python", "min_stars": 100})

    assert len(signals) == 1
    signal = signals[0]
    assert signal.watch_id == "watch-1"
    assert signal.source == "github_trends"
    assert signal.payload == {
        "repo": "someone/some-repo",
        "stars": 1234,
        "url": "https://github.com/someone/some-repo",
        "description": "A repo",
        "language": "Python",
    }


def test_scan_sends_query_and_auth_header():
    captured: dict = {}
    scout = scout_with_response([], captured)

    scout.scan({"watch_id": "watch-1", "language": "python", "min_stars": 100})

    request = captured["request"]
    assert request.headers["Authorization"] == "Bearer fake-token"
    query = request.url.params
    assert query["q"].startswith("language:python stars:>=100 created:>")
    assert query["sort"] == "stars"
    assert query["order"] == "desc"

    since = query["q"].rsplit(">", 1)[-1]
    expected_since = (datetime.now(timezone.utc) - timedelta(days=7)).strftime("%Y-%m-%d")
    assert since == expected_since


def test_scan_defaults_min_stars_to_zero():
    captured: dict = {}
    scout = scout_with_response([], captured)

    scout.scan({"watch_id": "watch-1", "language": "rust"})

    query = captured["request"].url.params
    assert "stars:>=0" in query["q"]
