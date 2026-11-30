"""把 tools/miuix-patches 下的补丁复制进已存在的 .local 快照。

setup-miuix.py 只在首次下载时应用补丁；快照已经存在时它直接退出。
当补丁文件（NavDisplay / GlassPopupSurface / GlassTransformPopup）被上游改动后，
本脚本负责把新内容推回快照，等价于 setup-miuix.py 里的 apply_overrides。
"""
import io
import shutil
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
COMMIT = 'bc1024d78a154f5167efff262ae5ed66264c481e'
TARGET = ROOT / '.local' / ('miuix-' + COMMIT)
OVERRIDES = ROOT / 'tools' / 'miuix-patches'

OVERRIDE_FILES = {
    'miuix-nav/src/commonMain/kotlin/top/yukonga/miuix/kmp/nav/core/NavDisplay.kt': 'NavDisplay.kt',
    'miuix-glass/src/commonMain/kotlin/top/yukonga/miuix/kmp/glass/GlassPopupSurface.kt': 'GlassPopupSurface.kt',
    'miuix-glass/src/commonMain/kotlin/top/yukonga/miuix/kmp/glass/GlassTransformPopup.kt': 'GlassTransformPopup.kt',
}

if not TARGET.is_dir():
    sys.exit(f'快照不存在，请先运行 tools/setup-miuix.py：{TARGET}')

for relative, name in OVERRIDE_FILES.items():
    source = OVERRIDES / name
    destination = TARGET / relative
    if not source.is_file():
        sys.exit(f'补丁缺失：{source}')
    if not destination.is_file():
        sys.exit(f'目标文件不存在：{destination}')
    shutil.copyfile(source, destination)
    text = io.open(destination, encoding='utf-8').read()
    print(f'{name}: {len(text)} bytes')
print('已同步补丁到快照')