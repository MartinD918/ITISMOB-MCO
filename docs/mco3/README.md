# MCO3 documents

| File | What it is |
|---|---|
| `MedVault_MCO3_Technical_Documentation.docx` (+ `.pdf`) | The technical documentation, filled into the course template: overview, user interface with screenshots, architecture + use-case diagram, codebase overview, database data dictionary |
| `MedVault_MCO3_WBS.docx` (+ `.pdf`) | Work Breakdown Structure in the course template. **Fill in the highlighted blanks on the cover** (class section, degree programs, superscripts). |
| `screenshots/` | Emulator screenshots used in the documentation (Pixel 9 Pro, sample data) |
| `diagrams/` | Architecture, use-case, database and WBS diagrams (SVG + PNG) and the scripts that draw them |
| `sample_export.pdf` | A real PDF produced by the app's Export Case Summary |

Each member: read your own screens' parts and edit the `.docx` directly if you want to change wording.

## Rebuilding

```bash
python3 docs/mco3/diagrams/make_diagrams.py   # architecture / use case / database SVGs
python3 docs/mco3/diagrams/make_wbs.py        # WBS SVGs
# render each SVG to PNG with any browser (2x scale), then:
python3 docs/mco3/build_docs.py "<MCO3 Final Project template.docx>" "<MCO3 WBS template.docx>"
```
`build_docs.py` needs `python-docx` and `Pillow`. Rebuilding overwrites manual edits in the `.docx` files.
