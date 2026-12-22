"""Apply to a clean, isolated copy of ps5-java25-homebrew/Development."""
from pathlib import Path
def replace(file, old, new):
    path=Path(file)
    data=path.read_text()
    assert data.count(old)==1, file
    path.write_text(data.replace(old,new))
for name in ['java25/patches/0142-opt-in-ps5-zgc-backing.patch','java25/probe/zgc_backing.hpp']:
    replace(name,'maximum_granules = 4096;', 'maximum_granules = 5120;')
replace('tools/test_java25_zgc_backing.py','  assert(device_maps == 2', '''  for (size_t gib : {8ULL, 9ULL, 10ULL}) {
    ps5_zgc::Backing edge;
    const size_t bytes = gib << 30;
    assert(!edge.initialize((10ULL << 30) + granule));
    assert(edge.initialize(bytes));
    assert(edge.commit(bytes, granule) == 0);
    assert(edge.commit(bytes - granule, granule) == granule);
    assert(edge.uncommit(bytes - granule, granule) == granule);
  }
  puts("PASS 8, 9 and 10 GiB final backing entry and rejection beyond 10 GiB");
  assert(device_maps == 2''')
