from pathlib import Path
page=Path('support/index.html').read_text()
assert ')MCVR"' not in page
Path('build-display/mcvr_support.inc').write_text('R"MCVR('+page+')MCVR"\n')
