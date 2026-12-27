from app.routers.search import parse_duckduckgo_html, parse_wikipedia_results, unwrap_duckduckgo_url

SAMPLE_DDG_HTML = """
<a class="result__a" href="//duckduckgo.com/l/?uddg=https%3A%2F%2Fexample.com%2Farticle">Example &amp; Article</a>
<a class="result__snippet">A useful snippet &lt;b&gt;about&lt;/b&gt; things</a>
<a class="result__a" href="https://example.org/other">Other result</a>
<a class="result__snippet">Second snippet</a>
"""


def test_parse_duckduckgo_html():
    results = parse_duckduckgo_html(SAMPLE_DDG_HTML)
    assert len(results) == 2
    assert results[0].title == "Example & Article"
    assert results[0].url == "https://example.com/article"
    assert results[0].snippet == "A useful snippet about things"
    assert results[1].title == "Other result"


def test_unwrap_duckduckgo_url_plain():
    assert unwrap_duckduckgo_url("https://example.org/x") == "https://example.org/x"


def test_parse_wikipedia_results():
    payload = {
        "query": {
            "search": [
                {"title": "Pegasus", "pageid": 123, "snippet": "A <span>winged</span> horse"},
            ]
        }
    }
    results = parse_wikipedia_results(payload)
    assert results[0].title == "Pegasus"
    assert results[0].url == "https://en.wikipedia.org/?curid=123"
    assert results[0].snippet == "A winged horse"
