"""Document analysis: summarization of text and PDF uploads."""

from fastapi import APIRouter, Depends, HTTPException, UploadFile

from ..providers import LLMProvider, ProviderUnavailable, get_provider
from ..schemas import SummarizeRequest, SummarizeResponse
from ..security import verify_api_key

router = APIRouter(dependencies=[Depends(verify_api_key)])

MAX_CHARS = 12_000


async def summarize_text(provider: LLMProvider, filename: str, text: str) -> str:
    try:
        return await provider.complete(
            [
                {
                    "role": "system",
                    "content": "You summarize documents concisely: key points first, then details.",
                },
                {
                    "role": "user",
                    "content": f"Summarize this document ({filename}):\n\n{text[:MAX_CHARS]}",
                },
            ]
        )
    except ProviderUnavailable as exc:
        raise HTTPException(status_code=503, detail=str(exc)) from exc


@router.post("/documents/summarize", response_model=SummarizeResponse)
async def summarize(
    request: SummarizeRequest, provider: LLMProvider = Depends(get_provider)
) -> SummarizeResponse:
    if not request.text.strip():
        raise HTTPException(status_code=400, detail="Document contains no extractable text")
    summary = await summarize_text(provider, request.filename, request.text)
    return SummarizeResponse(summary=summary)


@router.post("/documents/summarize-file", response_model=SummarizeResponse)
async def summarize_file(
    file: UploadFile, provider: LLMProvider = Depends(get_provider)
) -> SummarizeResponse:
    content = await file.read()
    filename = file.filename or "document"
    if filename.lower().endswith(".pdf"):
        text = extract_pdf_text(content)
    else:
        text = content.decode("utf-8", errors="ignore")
    if not text.strip():
        raise HTTPException(
            status_code=400,
            detail=f"No text could be extracted from {filename} (scanned PDFs and images need OCR)",
        )
    summary = await summarize_text(provider, filename, text)
    return SummarizeResponse(summary=summary)


def extract_pdf_text(content: bytes) -> str:
    try:
        from io import BytesIO

        from pypdf import PdfReader

        reader = PdfReader(BytesIO(content))
        return "\n".join(page.extract_text() or "" for page in reader.pages)
    except ImportError as exc:
        raise HTTPException(status_code=501, detail="PDF support requires the pypdf package") from exc
    except Exception as exc:
        raise HTTPException(status_code=400, detail=f"Could not read PDF: {exc}") from exc
