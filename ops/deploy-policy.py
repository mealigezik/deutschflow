import hashlib, json, os, shutil, subprocess, tempfile, time, urllib.request
from pathlib import Path

DOMAIN = 'deutschnivo.bilgepanter.com'
REV = '235e53b2296d05e194b8c1ebb539b1ff582f6433'
EXPECTED = {
    'privacy.html': 'e5c65fcd821ade62ece6cc76f69d49c58207bb0445e7c801dc1d774cff001bfd',
    'delete-account.html': '335da735e192b07a344dd9a6464f57970ecbb5b1cb850e7e24a3b9cf1b4e17c7',
}

def sha(data):
    return hashlib.sha256(data).hexdigest()

def fetch(url):
    req = urllib.request.Request(url, headers={'Cache-Control': 'no-cache', 'User-Agent': 'DeutschNivo-release-check/1.0'})
    with urllib.request.urlopen(req, timeout=30) as r:
        if r.status != 200 or not r.geturl().startswith('https://'):
            raise RuntimeError('HTTPS response invalid: ' + url)
        return r.read(100000)

def deploy():
    info = json.loads(subprocess.check_output(['/usr/local/cpanel/bin/uapi', '--output=json', 'DomainInfo', 'single_domain_data', 'domain=' + DOMAIN], text=True))['result']
    if info['status'] != 1:
        raise RuntimeError('Domain root could not be verified')
    root = Path(info['data']['documentroot']).resolve(strict=True)
    expected_root = (Path.home() / DOMAIN).resolve(strict=True)
    if root != expected_root or root == Path.home() or root.name != DOMAIN:
        raise RuntimeError('Unexpected document root: ' + str(root))
    target = root / 'kelime'
    if target.is_symlink() or not target.is_dir():
        raise RuntimeError('Invalid kelime directory')
    new = {}
    for name, digest in EXPECTED.items():
        dest = target / name
        if dest.is_symlink() or not dest.is_file():
            raise RuntimeError('Missing or unsafe file: ' + name)
        data = fetch('https://raw.githubusercontent.com/mealigezik/deutschflow/' + REV + '/kelime/' + name)
        if sha(data) != digest:
            raise RuntimeError('Downloaded file hash mismatch: ' + name)
        new[name] = data
    backup = Path(tempfile.mkdtemp(prefix='.deutschnivo-policy-backup-', dir=Path.home()))
    for name in EXPECTED:
        shutil.copy2(target / name, backup / name)
    print('BACKUP:', backup, flush=True)
    changed = []
    def replace(name, data, mode):
        fd, tmp = tempfile.mkstemp(prefix='.dn-policy-', dir=target)
        try:
            with os.fdopen(fd, 'wb') as out:
                out.write(data)
            os.chmod(tmp, mode & 0o777)
            os.replace(tmp, target / name)
        finally:
            if os.path.exists(tmp):
                os.unlink(tmp)
    try:
        for name, data in new.items():
            if (target / name).read_bytes() != data:
                replace(name, data, (backup / name).stat().st_mode)
                changed.append(name)
        for name, digest in EXPECTED.items():
            if sha((target / name).read_bytes()) != digest:
                raise RuntimeError('Disk verification failed: ' + name)
            live = fetch('https://' + DOMAIN + '/kelime/' + name + '?dn_check=' + str(time.time_ns()))
            if sha(live) != digest:
                raise RuntimeError('Live HTTPS verification failed: ' + name)
            print('PASS:', name, digest, flush=True)
    except BaseException:
        for name in changed:
            replace(name, (backup / name).read_bytes(), (backup / name).stat().st_mode)
        print('ROLLBACK:', backup, flush=True)
        raise
    print('DEUTSCHNIVO HOSTING: SUCCESS', flush=True)

if __name__ == '__main__':
    deploy()
