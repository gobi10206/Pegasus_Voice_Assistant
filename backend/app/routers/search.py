"""Keyless web search: Wikipedia API + DuckDuckGo HTML endpoint parsing."""

import re
from html import unescape

import httpx
from fastapi import APIRouter, Depends

from ..schemas import SearchRequest, SearchResponse, SearchResult
from ..security import verify_api_key

router = APIRouter(dependencies=[Depends(verify_api_key)])


def clean_html(text: str) -> str:
    """Strip tags after unescaping entities, then trim."""
    return re.sub(r"<.*?>", "", unescape(text)).strip()


def parse_wikipedia_results(payload: dict) -> list[SearchResult]:
    results = []
    for item in payload.get("query", {}).get("search", [])[:5]:
        results.append(
            SearchResult(
                title=clean_html(item.get("title", "")),
                url=f"https://en.wikipedia.org/?curid={item.get('pageid', '')}",
                snippet=clean_html(item.get("snippet", "")),
            )
        )
    return results


def unwrap_duckduckgo_url(url: str) -> str:
    """DuckDuckGo wraps outbound links in /l/?uddg=<encoded target>."""
    from urllib.parse import parse_qs, unquote, urlparse

    parsed = urlparse(url if url.startswith("http") else f"https:{url}")
    target = parse_qs(parsed.query).get("uddg")
    return unquote(target[0]) if target else url


def parse_duckduckgo_html(html: str) -> list[SearchResult]:
    """Extract result blocks from DuckDuckGo's HTML endpoint (offline-testable)."""
    results = []
    for url, title_html in re.findall(r'class="result__a"[^>]*href="([^"]+)"[^>]*>(.*?)</a>', html, re.DOTALL):
        title = clean_html(title_html)
        if not title:
            continue
        results.append(SearchResult(title=title, url=unwrap_duckduckgo_url(url), snippet=""))
    # Snippets live in separate result__snippet blocks; attach them in order.
    snippets = [
        clean_html(snippet)
        for snippet in re.findall(r'class="result__snippet"[^>]*>(.*?)</a>', html, re.DOTALL)
    ]
    for index, result in enumerate(results):
        if index < len(snippets):
            result.snippet = snippets[index]
    return results[:5]


async def wikipedia_search(query: str) -> list[SearchResult]:
    async with httpx.AsyncClient(timeout=20) as client:
        response = await client.get(
            "https://en.wikipedia.org/w/api.php",
            params={
                "action": "query",
                "list": "search",
                "srsearch": query,
                "format": "json",
                "srlimit": 5,
            },
            headers={"User-Agent": "PegasusAI/1.0"},
        )
        response.raise_for_status()
        return parse_wikipedia_results(response.json())


async def duckduckgo_search(query: str) -> list[SearchResult]:
    async with httpx.AsyncClient(timeout=20, follow_redirects=True) as client:
        response = await client.get(
            "https://html.duckduckgo.com/html/",
            params={"q": query},
            headers={"User-Agent": "Mozilla/5.0"},
        )
        response.raise_for_status()
        return parse_duckduckgo_html(response.text)


@router.post("/search", response_model=SearchResponse)
async def search(request: SearchRequest) -> SearchResponse:
    results: list[SearchResult] = []
    for source in (wikipedia_search, duckduckgo_search):
        try:
            results.extend(await source(request.query))
        except httpx.HTTPError:
            continue  # try the next source
    seen = set()
    unique = []
    for result in results:
        if result.url not in seen:
            seen.add(result.url)
            unique.append(result)
    return SearchResponse(query=request.query, results=unique[:8])
