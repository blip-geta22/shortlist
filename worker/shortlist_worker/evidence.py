from .contracts import Requirement


def normalize(text: str) -> str:
    """Line endings and outer whitespace only, so offsets stay predictable."""
    return text.replace("\r\n", "\n").replace("\r", "\n").strip()


def is_verified(source: str, req: Requirement) -> bool:
    """Offsets are code points, end-exclusive, into normalized source text.

    This proves the quote exists. It does NOT prove the value was read correctly.
    """
    return source[req.start:req.end] == req.evidence
