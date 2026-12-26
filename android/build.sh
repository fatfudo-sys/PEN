#!/usr/bin/env bash
# 建立並簽署 APK。不需要 Android Studio 或 Gradle：
#   Ubuntu 套件：aapt apksigner zipalign dalvik-exchange android-framework-res openjdk（17 或 21） python3
#   Android 15 框架（編譯程式用，約 183 MB）由 Maven Central 下載一次；資源用套件裡的 Android 13 框架（這版 aapt 讀不懂更新的格式）
# 用法：android/build.sh <金鑰檔.jks> <金鑰密碼檔> [輸出.apk]
# 金鑰不在版本庫裡；沒有原來的金鑰就無法覆蓋安裝舊版。
set -euo pipefail
here=$(cd "$(dirname "$0")" && pwd); root=$(dirname "$here")
ks=${1:?請指定金鑰檔}; pw=${2:?請指定金鑰密碼檔}; out=${3:-$here/build/lanting.apk}
code=2; name=1.1.0; min=29; target=35
b=$here/build; rm -rf "$b/work"; mkdir -p "$b/work/gen" "$b/work/cls" "$b/work/assets"
fw=${ANDROID_JAR:-$b/android-all.jar}; ver=15-robolectric-14663667-2; sum=e4b76351ee233c6c41b00fa3bc86d78bb3b9c0ed
[ -f "$fw" ] || curl -fL -o "$fw" "https://repo1.maven.org/maven2/org/robolectric/android-all/$ver/android-all-$ver.jar"
echo "$sum  $fw" | sha1sum -c --quiet
res=/usr/share/android-framework-res/framework-res.apk
python3 "$here/brand.py" "$root/index.html" "$here/logo.svg" "$b/work/assets/index.html"
A=(aapt package -f -M "$here/AndroidManifest.xml" -S "$here/res" -I "$res" --min-sdk-version $min --target-sdk-version $target --version-code $code --version-name $name)
"${A[@]}" -m -J "$b/work/gen"
find "$here/src" "$b/work/gen" -name '*.java' > "$b/work/src.txt"
javac -nowarn -Xlint:-options -encoding UTF-8 --release 8 -cp "$fw" -d "$b/work/cls" @"$b/work/src.txt"
dalvik-exchange --dex --min-sdk-version=26 --output="$b/work/classes.dex" "$b/work/cls"
"${A[@]}" -A "$b/work/assets" -0 arsc -F "$b/work/raw.apk"
(cd "$b/work" && aapt add raw.apk classes.dex >/dev/null)
zipalign -f -p 4 "$b/work/raw.apk" "$b/work/al.apk"
apksigner sign --ks "$ks" --ks-pass "file:$pw" --v1-signing-enabled false --v2-signing-enabled true --v3-signing-enabled true --out "$out" "$b/work/al.apk"
rm -f "$out.idsig"; apksigner verify --min-sdk-version $min -v "$out" | head -5; ls -l "$out"
