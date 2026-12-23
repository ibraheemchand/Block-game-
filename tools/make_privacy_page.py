#!/usr/bin/env python3
"""Turns PRIVACY_POLICY.md into docs/privacy.html, ready to host. Needs: pip install markdown"""
import pathlib, re, markdown
root = pathlib.Path(__file__).resolve().parent.parent
text = (root / "PRIVACY_POLICY.md").read_text(encoding="utf-8")
text = re.sub(r"\*Draft\..*?\*\n", "", text, flags=re.S)  # the note to the owner is not for the public
text = re.sub(r"(?<![(<])(https://\S*[^\s.,])", r"<\1>", text)
text = re.sub(r"([\w.]+@[\w.]+\w)", r"<\1>", text)
if "[" in text: print("Still to fill in:", re.findall(r"\[[^\]]+\]", text))
page = """<!doctype html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>Slabwork privacy policy</title>
<style>:root{color-scheme:light dark}body{font:17px/1.6 system-ui,sans-serif;max-width:42rem;margin:0 auto;padding:2rem 1.2rem}
h1{line-height:1.2}h2{margin-top:2rem;font-size:1.25rem}a{overflow-wrap:anywhere}</style></head>
<body>
""" + markdown.markdown(text) + "\n</body></html>\n"
(root / "docs").mkdir(exist_ok=True)
(root / "docs/privacy.html").write_text(page, encoding="utf-8")
