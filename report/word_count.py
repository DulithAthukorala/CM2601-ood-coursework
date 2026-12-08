"""
CM2601 Urban Wildlife Rescue Coordination System - Dulith Athukorala (RGU ID 2522834)
Counts the words of the report's main text as the brief defines it:
  included - headings, paragraphs and tables from "1 Introduction" up to (not including) "7 References"
  excluded - cover page, contents lists, figure/table captions, references and appendices
Usage: python report/word_count.py [report/2522834.docx]   (target: 1500-2000 words)
"""
import os
import re
import sys

from docx import Document
from docx.oxml.ns import qn


def words(text):
    return len([w for w in text.split() if re.search(r"[A-Za-z0-9]", w)])


def count_words(path, verbose=False):
    doc = Document(path)
    body = doc.element.body
    counting, total = False, 0
    per_heading, current = {}, "-"
    for el in body.iterchildren():
        if el.tag == qn("w:p"):
            style = el.find(qn("w:pPr") + "/" + qn("w:pStyle"))
            style = style.get(qn("w:val")) if style is not None else ""
            text = "".join(t.text or "" for t in el.iter(qn("w:t")))
            if style.startswith("Heading1") or style == "Heading 1":
                if text.startswith("1 Introduction"):
                    counting = True
                elif text.startswith("7 References"):
                    counting = False
            if not counting or style == "Caption":
                continue
            if style.startswith("Heading"):
                current = text
            n = words(text)
        elif el.tag == qn("w:tbl") and counting:
            n = words(" ".join(t.text or "" for t in el.iter(qn("w:t"))))
        else:
            continue
        total += n
        per_heading[current] = per_heading.get(current, 0) + n
    if verbose:
        for h, n in per_heading.items():
            print(f"  {n:5d}  {h}")
    return total


if __name__ == "__main__":
    path = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(os.path.abspath(__file__)), "2522834.docx")
    total = count_words(path, verbose=True)
    status = "OK" if 1500 <= total <= 2000 else "OUT OF RANGE (1500-2000)"
    print(f"main text: {total} words - {status}")
