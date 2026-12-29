"""Inspect the built artifact without installing it on a device."""
import argparse
import os
import subprocess
from pathlib import Path
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
DEFAULT_APK = ROOT / 'app/build/outputs/apk/debug/app-debug.apk'


def main():
    parser = argparse.ArgumentParser(description='检查离线阅读器的调试 APK')
    parser.add_argument('apk', nargs='?', type=Path, default=DEFAULT_APK)
    parser.add_argument('--sdk', default=os.getenv('ANDROID_HOME') or os.getenv('ANDROID_SDK_ROOT'))
    args = parser.parse_args()
    if not args.sdk:
        parser.error('请指定 --sdk 或设置 ANDROID_HOME')
    aapt = Path(args.sdk) / 'build-tools' / '35.0.0' / ('aapt.exe' if os.name == 'nt' else 'aapt')
    with ZipFile(args.apk) as archive:
        if archive.testzip() or not {'AndroidManifest.xml', 'classes.dex'} <= set(archive.namelist()):
            raise SystemExit('APK 文件不完整')
        if any(name.lower().endswith(('.cbz', '.tsv', '.jks', '.keystore')) for name in archive.namelist()):
            raise SystemExit('APK 中出现了不应打包的个人文件')
    report = subprocess.check_output([str(aapt), 'dump', 'badging', str(args.apk)]).decode('utf-8', 'replace')
    required = ("package: name='com.originalpage.reader'", "sdkVersion:'26'", "targetSdkVersion:'35'",
                "launchable-activity: name='com.originalpage.reader.MainActivity'")
    for entry in required:
        if entry not in report:
            raise SystemExit(f'构建信息不匹配，缺少 {entry}')
    if 'android.permission.INTERNET' in report:
        raise SystemExit('离线版不应申请联网权限')
    print('APK 校验通过，包名、入口、API 26–35、离线权限与压缩包完整性符合预期。')


if __name__ == '__main__':
    main()
