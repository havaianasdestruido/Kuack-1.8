# Upstream Xaero's Minimap translations

The files in `upstream_lang/` are vendored verbatim from
<https://github.com/thexaero/xaero-minimap-translations> (`main` at commit
`b65f24f746c7cd14a8b2065f83fac1cc3bcb15db`), licensed under
**CC0 1.0 Universal** (public domain dedication; full text in
`UPSTREAM_TRANSLATIONS_LICENSE`).

`gen_minimap_translations.py` merges only the `gui.xaero_*` keys actually
referenced by Kuack's built-in Xaero's Minimap port into `en_US.lang` and
the shipped workspace language files. Custom `minimap.*` strings written
for this port (including Brazilian Portuguese completions) are owned by
this repository and defined in `custom_translations.py`.

Vendoring keeps `gen_minimap_translations.py` and CI `--check` runs fully
deterministic and offline. To refresh from upstream, download the latest
archive from the repository above, replace `upstream_lang/*.lang`, and
re-run `python3 scripts/minimap/gen_minimap_translations.py`.
