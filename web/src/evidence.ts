import type { Requirement } from "./api";

/**
 * Evidence offsets from the API are zero-based, end-exclusive Unicode
 * code points. JavaScript strings are UTF-16, so slicing by offset
 * directly breaks on astral characters. Convert through code points.
 */
export function codePointSlice(text: string, start: number, end: number): string {
  return Array.from(text).slice(start, end).join("");
}

export interface Segment { text: string; requirementId: string | null }

/**
 * Split source text into plain and highlighted segments for the spans
 * that verify against the text. Overlapping spans keep the earliest;
 * a span whose text does not match at its offsets is dropped rather
 * than highlighted in the wrong place.
 */
export function highlightSegments(sourceText: string, spans: Requirement[]): Segment[] {
  const chars = Array.from(sourceText);
  const usable = spans
    .filter((s) => s.startOffset >= 0 && s.endOffset <= chars.length
      && chars.slice(s.startOffset, s.endOffset).join("") === s.evidenceText)
    .sort((a, b) => a.startOffset - b.startOffset || a.endOffset - b.endOffset);
  const segments: Segment[] = [];
  let cursor = 0;
  for (const span of usable) {
    if (span.startOffset < cursor) continue; // overlap: earliest wins
    if (span.startOffset > cursor) {
      segments.push({ text: chars.slice(cursor, span.startOffset).join(""), requirementId: null });
    }
    segments.push({
      text: chars.slice(span.startOffset, span.endOffset).join(""),
      requirementId: span.id,
    });
    cursor = span.endOffset;
  }
  if (cursor < chars.length) {
    segments.push({ text: chars.slice(cursor).join(""), requirementId: null });
  }
  return segments;
}
