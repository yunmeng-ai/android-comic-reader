"""Download pinned official Android SDK components into this project only."""
import hashlib
import pathlib
import urllib.request
import zipfile

ROOT = pathlib.Path(__file__).resolve().parents[1]
DEST = ROOT / '.tools'
PACKAGES = [
    ('platform-35_r02.zip', '0bb560a90a7a2cbd0dd8348224d518b638fe7949'),
    ('build-tools_r35_windows.zip', 'af059bb67cf7786f45ee0db85e2d24985df1b4b6'),
    ('platform-tools_r37.0.1-win.zip', 'e03e78b1d80b396f1c3358e31251cb31740e1110'),
]

def main():
    DEST.mkdir(parents=True, exist_ok=True)
    for name, digest in PACKAGES:
        archive = DEST / name
        if not archive.exists() or hashlib.sha1(archive.read_bytes()).hexdigest() != digest:
            print('Downloading ' + name, flush=True)
            req = urllib.request.Request('https://dl.google.com/android/repository/' + name)
            part = archive.with_suffix('.part')
            with urllib.request.urlopen(req, timeout=60) as response, part.open('wb') as output:
                while True:
                    chunk = response.read(1024 * 1024)
                    if not chunk:
                        break
                    output.write(chunk)
            if hashlib.sha1(part.read_bytes()).hexdigest() != digest:
                raise RuntimeError('Checksum mismatch: ' + name)
            part.replace(archive)
        with zipfile.ZipFile(archive) as z:
            for info in z.infolist():
                target = (DEST / info.filename).resolve()
                if not target.is_relative_to(DEST.resolve()):
                    raise RuntimeError('Unsafe SDK archive path')
            z.extractall(DEST)
        print('Ready: ' + name, flush=True)

if __name__ == '__main__':
    main()
