"""Smoke checks de configuração, não testes de eficácia do Gecko."""
from pathlib import Path
import re
import subprocess
import tempfile
root = Path(__file__).resolve().parents[1]
assets = root / 'app/src/main/assets'
yaml = (assets / 'privacy.yaml').read_text()
keys = re.findall(r'^  ([\w.]+):', yaml, re.M)
assert len(keys) == len(set(keys)), 'Preferências YAML duplicadas'
for key in ('media.peerconnection.enabled: false', 'network.lna.blocking: true', 'network.lna.enabled: true', 'network.proxy.failover_direct: false', 'dom.screenwakelock.enabled: false'):
    assert key in yaml, key
java = root / 'app/src/main/java/br/com/hsartist/privacybrowser'
config = (java / 'PrivacyConfig.java').read_text()
dynamic = set(re.findall(r'pref\(b,"([^"]+)"', config))
assert not dynamic.intersection(keys), 'Preferências estáticas e dinâmicas sobrepostas'
main = (java / 'MainActivity.java').read_text()
assert 'resetSession(this::prepareBlocker)' in main and 'StorageController.ClearFlags.ALL' in main
assert 'usePrivateMode(true)' in main and 'CookieBehavior.ACCEPT_NONE' in main
html = (assets / 'diagnostic.html').read_text()
assert "connect-src 'none'" in html and "default-src 'none'" in html
assert not re.search(r'\b(?:fetch|XMLHttpRequest|WebSocket)\s*\(', html)
with tempfile.TemporaryDirectory() as d:
    script = Path(d) / 'diagnostic.js'
    script.write_text(re.search(r'<script>(.*?)</script>', html, re.S).group(1))
    subprocess.run(['node', '--check', str(script)], check=True)
assert "versionName '0.5.0-dev'" in (root / 'app/build.gradle').read_text()
print('Configuração e sintaxe do diagnóstico: OK; eficácia requer testes reais.')

subprocess.run(['node', '--check', str(assets / 'blocker/background.js')], check=True)
subprocess.run(['node', str(root / 'tests/blocker.test.cjs')], check=True)

assert '162.0.20261204170453' in (root / 'app/build.gradle').read_text()
assert 'jsLockedOrigin.equals(originOf(request.uri))' in main
assert 'allowJavascript(javascript)' in main
assert 'newSession();if(origin!=null)navigate(url)' in main
assert 'hpb_shield' in main and 'hpb_menu' in main
