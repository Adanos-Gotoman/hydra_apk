"""Regression check against the three supplied tables. Run from any directory."""
import json
from pathlib import Path

root = Path(__file__).resolve().parents[2] / 'app/src/main/assets/receivers'
# Reference written by column (CH1 through CH8), independent of the row-based JSON.
tables = [
    ('A', '1120 1160 1200 1240 1280 1320 1360 1258'),
    ('ABCDE', '''3320 3310 3490 3330 3170
3345 3330 3510 3350 3190
3370 3355 3530 3370 3210
3395 3380 3550 3390 3230
3420 3405 3570 3410 3250
3445 3430 3590 3430 3270
3470 3455 3610 3450 3290
3495 3480 3630 3470 3310'''),
    ('ABEFXHLUOR', '''5865 5733 5705 5740 4990 5653 5333 5325 5474 5658
5845 5752 5685 5760 5020 5693 5373 5348 5492 5695
5825 5771 5665 5780 5050 5733 5413 5366 5510 5732
5805 5790 5645 5800 5080 5773 5453 5384 5528 5769
5785 5809 5885 5820 5110 5813 5493 5402 5546 5806
5765 5828 5905 5840 5140 5853 5533 5420 5564 5843
5745 5847 5925 5860 5170 5893 5573 5438 5582 5880
5725 5866 5945 5880 5200 5933 5613 5456 5600 5917''')
]
for i, (names, reference) in enumerate(tables, 1):
    profile = json.loads((root / f'vrx{i}.json').read_text(encoding='utf8'))
    assert set(profile) == {'id', 'label', 'bands'} and profile['id'] == i
    rows = profile['bands']
    assert [row['name'] for row in rows] == list(names)
    assert all(set(r) == {'name', 'frequencies'} and len(r['frequencies']) == 8 for r in rows)
    assert [r['frequencies'][ch] for ch in range(8) for r in rows] == list(map(int,reference.split()))
    print(f'VRX-{i}: {8*len(names)} OK')
