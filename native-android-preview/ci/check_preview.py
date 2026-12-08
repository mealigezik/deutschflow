from pathlib import Path
import json
import xml.etree.ElementTree as ET

root = Path(__file__).resolve().parents[2]
preview = root / 'native-android-preview'
catalog = [row for i in range(1,7) for row in json.loads((root / 'kelime' / f'vocabulary-{i}.json').read_text(encoding='utf-8'))]
assert catalog and len({str(x['id']) for x in catalog}) == len(catalog), 'Duplicate card IDs or empty catalog'
assert all(isinstance(x['word'], str) and x['word'].strip() and isinstance(x['meaning'], str) and x['meaning'].strip() for x in catalog)
assert (root / 'kelime' / 'icon-512.png').read_bytes().startswith(b'\x89PNG\r\n\x1a\n')
manifest = ET.parse(preview / 'app/src/main/AndroidManifest.xml').getroot()
assert not manifest.findall('uses-permission'), 'Offline preview must not request app permissions'
source = (preview / 'app/src/main/java/com/bilgepanter/deutschnivo/preview/MainActivity.java').read_text()
assert all(x not in source for x in ('android.webkit', 'CustomTabs', 'https://', 'http://', 'ACTION_VIEW', 'androidbrowserhelper'))
assert 'extends Activity' in source
assert 'nativepreview' in (preview / 'app/build.gradle').read_text()
print(f'Validated {len(catalog)} unique catalog rows, approved icon, no browser/remote URL, no manifest permissions, separate preview package.')
